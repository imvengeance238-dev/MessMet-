package com.messmate.ai.data.stt

import android.content.Context
import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.OnlineModelConfig
import com.k2fsa.sherpa.onnx.OnlineRecognizer
import com.k2fsa.sherpa.onnx.OnlineRecognizerConfig
import com.k2fsa.sherpa.onnx.OnlineTransducerModelConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

sealed interface OfflineSttModelState {
    data object NotDownloaded : OfflineSttModelState
    data class Downloading(val progress: Float, val downloadedMb: Float, val totalMb: Float) : OfflineSttModelState
    data object Extracting : OfflineSttModelState
    data class Ready(val sizeMb: Float) : OfflineSttModelState
    data class Error(val message: String) : OfflineSttModelState
}

object OfflineBanglaSttManager {
    private const val MODEL_ARCHIVE_URL =
        "https://www.google.com/search?q=https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/sherpa-onnx-streaming-zipformer-bn-vosk-2026-02-09.tar.bz2"
    private const val MODEL_FOLDER_NAME = "bn_zipformer_v1"
    private const val APPROX_SIZE_MB = 83f

    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(180, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val mutex = Mutex()
    @Volatile
    private var recognizer: OnlineRecognizer? = null

    private val _state = MutableStateFlow<OfflineSttModelState>(OfflineSttModelState.NotDownloaded)
    val state: StateFlow<OfflineSttModelState> = _state.asStateFlow()

    private fun modelRootDir(context: Context): File =
        File(context.filesDir, "offline_stt/$MODEL_FOLDER_NAME")

    private fun findModelFiles(root: File): ModelFiles? {
        if (!root.exists()) return null
        val all = root.walkTopDown().filter { it.isFile }.toList()
        val tokens = all.firstOrNull { it.name == "tokens.txt" } ?: return null
        val encoder = all.firstOrNull {
            it.name.startsWith("encoder") && it.name.endsWith(".onnx")
        } ?: return null
        val decoder = all.firstOrNull {
            it.name.startsWith("decoder") && it.name.endsWith(".onnx")
        } ?: return null
        val joiner = all.firstOrNull {
            it.name.startsWith("joiner") && it.name.endsWith(".onnx")
        } ?: return null
        return ModelFiles(
            encoder = encoder.absolutePath,
            decoder = decoder.absolutePath,
            joiner = joiner.absolutePath,
            tokens = tokens.absolutePath
        )
    }

    private data class ModelFiles(
        val encoder: String,
        val decoder: String,
        val joiner: String,
        val tokens: String
    )

    fun refreshState(context: Context): Boolean {
        val root = modelRootDir(context)
        val files = findModelFiles(root)
        return if (files != null) {
            val totalBytes = root.walkTopDown().filter { it.isFile }.sumOf { it.length() }
            val mb = (totalBytes / (1024f * 1024f)).coerceAtLeast(1f)
            _state.value = OfflineSttModelState.Ready(mb)
            true
        } else {
            if (_state.value is OfflineSttModelState.Ready) {
                _state.value = OfflineSttModelState.NotDownloaded
            }
            false
        }
    }

    fun isModelReady(context: Context): Boolean = findModelFiles(modelRootDir(context)) != null

    suspend fun downloadAndInstall(context: Context): Result<Unit> = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (isModelReady(context)) {
                refreshState(context)
                return@withContext Result.success(Unit)
            }
            val tmpArchive = File(context.cacheDir, "bn_zipformer_dl.tar.bz2.part")
            val destRoot = modelRootDir(context)
            runCatching {
                var totalBytes = (APPROX_SIZE_MB * 1024f * 1024f).toLong()
                var lastErr: Throwable? = null
                var succeeded = false

                for (attempt in 1..4) {
                    val existing = if (tmpArchive.exists()) tmpArchive.length() else 0L
                    try {
                        val reqBuilder = Request.Builder().url(MODEL_ARCHIVE_URL)
                        if (existing > 0L) {
                            reqBuilder.header("Range", "bytes=$existing-")
                        }
                        httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                            if (resp.code == 416) {
                                succeeded = true
                                return@use
                            }
                            if (!resp.isSuccessful && resp.code != 206) {
                                error("মডেল ডাউনলোড ব্যর্থ হয়েছে (HTTP ${resp.code})")
                            }
                            val body = resp.body ?: error("ফাঁকা রেসপন্স পাওয়া গেছে")
                            val isResume = resp.code == 206 && existing > 0L
                            val contentLen = body.contentLength()
                            if (isResume && contentLen > 0L) {
                                totalBytes = existing + contentLen
                            } else if (!isResume && contentLen > 0L) {
                                totalBytes = contentLen
                            }
                            var downloaded = if (isResume) existing else 0L
                            var lastEmit = 0L
                            body.byteStream().use { input ->
                                FileOutputStream(tmpArchive, isResume).use { out ->
                                    val buf = ByteArray(16 * 1024)
                                    while (true) {
                                        val read = input.read(buf)
                                        if (read == -1) break
                                        out.write(buf, 0, read)
                                        downloaded += read
                                        val now = System.currentTimeMillis()
                                        if (now - lastEmit > 120L || downloaded >= totalBytes) {
                                            lastEmit = now
                                            val prog = (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                                            _state.value = OfflineSttModelState.Downloading(
                                                progress = prog,
                                                downloadedMb = downloaded / (1024f * 1024f),
                                                totalMb = totalBytes / (1024f * 1024f)
                                            )
                                        }
                                    }
                                }
                            }
                            succeeded = true
                        }
                        if (succeeded) break
                    } catch (e: Throwable) {
                        lastErr = e
                        if (attempt < 4) {
                            kotlinx.coroutines.delay(1200L * attempt)
                        }
                    }
                }
                if (!succeeded) {
                    throw (lastErr ?: IllegalStateException("মডেল ডাউনলোড সম্পন্ন হয়নি। আবার চেষ্টা করুন।"))
                }

                _state.value = OfflineSttModelState.Extracting
                if (destRoot.exists()) destRoot.deleteRecursively()
                destRoot.mkdirs()

                FileInputStream(tmpArchive).use { fis ->
                    BufferedInputStream(fis).use { bis ->
                        BZip2CompressorInputStream(bis, true).use { bzis ->
                            TarArchiveInputStream(bzis).use { tis ->
                                val buf = ByteArray(16 * 1024)
                                var entry = tis.nextEntry
                                val canonicalRoot = destRoot.canonicalPath
                                while (entry != null) {
                                    val outFile = File(destRoot, entry.name)
                                    val canonicalOut = outFile.canonicalPath
                                    if (!canonicalOut.startsWith(canonicalRoot + File.separator) && canonicalOut != canonicalRoot) {
                                        entry = tis.nextEntry
                                        continue
                                    }
                                    if (entry.isDirectory) {
                                        outFile.mkdirs()
                                    } else {
                                        outFile.parentFile?.mkdirs()
                                        FileOutputStream(outFile).use { fos ->
                                            var len = tis.read(buf)
                                            while (len != -1) {
                                                fos.write(buf, 0, len)
                                                len = tis.read(buf)
                                            }
                                        }
                                    }
                                    entry = tis.nextEntry
                                }
                            }
                        }
                    }
                }

                runCatching { tmpArchive.delete() }
                check(findModelFiles(destRoot) != null) {
                    "মডেল এক্সট্রাক্ট হয়েছে কিন্তু প্রয়োজনীয় ফাইল পাওয়া যায়নি।"
                }
                refreshState(context)
                Unit
            }.onFailure { err ->
                _state.value = OfflineSttModelState.Error(
                    err.localizedMessage ?: "অফলাইন বাংলা মডেল ডাউনলোড করা যায়নি।"
                )
            }
        }
    }

    suspend fun deleteModel(context: Context) = withContext(Dispatchers.IO) {
        mutex.withLock {
            runCatching { recognizer?.release() }
            recognizer = null
            runCatching { modelRootDir(context).deleteRecursively() }
            _state.value = OfflineSttModelState.NotDownloaded
        }
    }

    private fun ensureRecognizer(context: Context): OnlineRecognizer {
        recognizer?.let { return it }
        val files = findModelFiles(modelRootDir(context))
            ?: error("অফলাইন বাংলা ভয়েস মডেল এখনো ডাউনলোড করা হয়নি।")
        val config = OnlineRecognizerConfig(
            featConfig = FeatureConfig(
                sampleRate = 16000,
                featureDim = 80
            ),
            modelConfig = OnlineModelConfig(
                transducer = OnlineTransducerModelConfig(
                    encoder = files.encoder,
                    decoder = files.decoder,
                    joiner = files.joiner
                ),
                tokens = files.tokens,
                numThreads = 2,
                debug = false,
                provider = "cpu",
                modelType = "zipformer2"
            ),
            enableEndpoint = false,
            decodingMethod = "greedy_search"
        )
        return OnlineRecognizer(assetManager = null, config = config).also {
            recognizer = it
        }
    }

    suspend fun transcribeWavOrPcm(context: Context, audioBytes: ByteArray): Result<String> =
        withContext(Dispatchers.Default) {
            mutex.withLock {
                runCatching {
                    val rec = ensureRecognizer(context)
                    // Strip standard 44-byte RIFF/WAV header if present
                    val pcmOffset = if (
                        audioBytes.size > 44 &&
                        audioBytes[0] == 'R'.code.toByte() &&
                        audioBytes[1] == 'I'.code.toByte() &&
                        audioBytes[2] == 'F'.code.toByte() &&
                        audioBytes[3] == 'F'.code.toByte()
                    ) 44 else 0

                    val sampleCount = (audioBytes.size - pcmOffset) / 2
                    require(sampleCount > 1600) { "আরেকটু স্পষ্ট করে কথা বলুন।" }

                    val samples = FloatArray(sampleCount)
                    var bi = pcmOffset
                    for (i in 0 until sampleCount) {
                        val lo = audioBytes[bi].toInt() and 0xFF
                        val hi = audioBytes[bi + 1].toInt()
                        val s = (hi shl 8) or lo
                        samples[i] = s / 32768.0f
                        bi += 2
                    }

                    val stream = rec.createStream()
                    try {
                        stream.acceptWaveform(samples, sampleRate = 16000)
                        // Add 0.6s trailing silence so the final Bangla word flushes completely
                        stream.acceptWaveform(FloatArray(9600), sampleRate = 16000)
                        stream.inputFinished()
                        while (rec.isReady(stream)) {
                            rec.decode(stream)
                        }
                        val text = rec.getResult(stream).text.trim()
                        if (text.isBlank()) {
                            error("কোনো বাংলা কথা শনাক্ত করা যায়নি, আবার বলুন।")
                        }
                        text
                    } finally {
                        runCatching { stream.release() }
                    }
                }
            }
        }
}
