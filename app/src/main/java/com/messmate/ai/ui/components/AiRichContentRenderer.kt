package com.messmate.ai.ui.components

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.messmate.ai.ui.theme.LocalGlassPalette
import kotlinx.coroutines.delay
import kotlinx.serialization.json.*

sealed interface AiContentSegment {
    data class Text(val markdown: String) : AiContentSegment
    data class UiBlock(val type: String, val data: JsonObject) : AiContentSegment
}

private val blockRegex = Regex(":::ui-block\\s*(?:```(?:json)?\\s*)?([\\s\\S]*?)(?:\\s*```)?\\s*:::")
private val lenientJson = Json { ignoreUnknownKeys = true; isLenient = true }

private fun stripCodeFences(raw: String): String {
    var s = raw.trim()
    if (s.startsWith("```json", ignoreCase = true)) s = s.removePrefix(s.substring(0, 7)).trim()
    else if (s.startsWith("```")) s = s.removePrefix("```").trim()
    if (s.endsWith("```")) s = s.removeSuffix("```").trim()
    return s
}

private fun parseJsonObjectSafe(raw: String): JsonObject? {
    val cleaned = stripCodeFences(raw)
    runCatching { lenientJson.parseToJsonElement(cleaned).jsonObject }.getOrNull()?.let { return it }
    val firstBrace = cleaned.indexOf('{')
    val lastBrace = cleaned.lastIndexOf('}')
    if (firstBrace >= 0 && lastBrace > firstBrace) {
        val slice = cleaned.substring(firstBrace, lastBrace + 1)
        runCatching { lenientJson.parseToJsonElement(slice).jsonObject }.getOrNull()?.let { return it }
    }
    return null
}

private fun jsonValueToDisplay(el: JsonElement?): String {
    if (el == null || el is JsonNull) return ""
    return when (el) {
        is JsonPrimitive -> el.contentOrNull ?: el.toString().trim('"')
        is JsonArray -> el.joinToString(", ") { jsonValueToDisplay(it) }
        is JsonObject -> el.entries.joinToString(", ") { "${it.key}: ${jsonValueToDisplay(it.value)}" }
    }
}

private fun splitMarkdownAndPipeTables(text: String): List<AiContentSegment> {
    val lines = text.lines()
    val out = mutableListOf<AiContentSegment>()
    val normalBuf = mutableListOf<String>()
    var i = 0
    fun flushNormal() {
        val joined = normalBuf.joinToString("\n").trim()
        if (joined.isNotEmpty()) out.add(AiContentSegment.Text(joined))
        normalBuf.clear()
    }
    fun isSeparatorLine(s: String): Boolean {
        val t = s.trim()
        return t.contains("|") && t.contains("-") && Regex("^[|:\\s-]+$").matches(t)
    }
    fun splitPipeRow(s: String): List<String> {
        return s.trim().trim('|').split('|').map { it.trim().replace("**", "") }
    }
    while (i < lines.size) {
        val line = lines[i].trim()
        if (line.contains("|") && i + 1 < lines.size && isSeparatorLine(lines[i + 1])) {
            flushNormal()
            val headers = splitPipeRow(line)
            i += 2
            val rows = mutableListOf<List<String>>()
            while (i < lines.size && lines[i].trim().contains("|") && lines[i].trim().isNotEmpty()) {
                val r = splitPipeRow(lines[i])
                if (r.any { it.isNotBlank() }) rows.add(r)
                i++
            }
            if (headers.isNotEmpty() || rows.isNotEmpty()) {
                val obj = buildJsonObject {
                    put("type", "table")
                    put("title", "তুলনামূলক টেবিল")
                    putJsonArray("headers") { headers.forEach { add(it) } }
                    putJsonArray("rows") {
                        rows.forEach { row ->
                            addJsonArray { row.forEach { add(it) } }
                        }
                    }
                }
                out.add(AiContentSegment.UiBlock("table", obj))
            }
        } else {
            normalBuf.add(lines[i])
            i++
        }
    }
    flushNormal()
    return out
}

fun parseAiContentSegments(rawText: String): List<AiContentSegment> {
    if (!rawText.contains(":::ui-block")) {
        val pipeParsed = splitMarkdownAndPipeTables(rawText)
        return if (pipeParsed.isEmpty()) listOf(AiContentSegment.Text(rawText)) else pipeParsed
    }
    val segments = mutableListOf<AiContentSegment>()
    var lastEnd = 0
    for (match in blockRegex.findAll(rawText)) {
        if (match.range.first > lastEnd) {
            val before = rawText.substring(lastEnd, match.range.first).trim()
            if (before.isNotEmpty()) segments.addAll(splitMarkdownAndPipeTables(before))
        }
        val jsonBody = match.groupValues[1].trim()
        val parsedObj = parseJsonObjectSafe(jsonBody)
        val blockType = parsedObj?.get("type")?.jsonPrimitive?.contentOrNull?.lowercase()
        if (parsedObj != null && !blockType.isNullOrBlank()) {
            segments.add(AiContentSegment.UiBlock(blockType, parsedObj))
        } else if (jsonBody.isNotEmpty()) {
            // Try markdown pipe table fallback before dropping broken JSON noise
            val mdTables = splitMarkdownAndPipeTables(stripCodeFences(jsonBody))
            if (mdTables.any { it is AiContentSegment.UiBlock }) {
                segments.addAll(mdTables)
            }
        }
        lastEnd = match.range.last + 1
    }
    if (lastEnd < rawText.length) {
        val tail = rawText.substring(lastEnd).trim()
        if (tail.isNotEmpty()) segments.addAll(splitMarkdownAndPipeTables(tail))
    }
    return if (segments.isEmpty()) listOf(AiContentSegment.Text(rawText.replace(":::ui-block", "").replace(":::", ""))) else segments
}

@Composable
fun AiRichContentRenderer(
    messageId: String,
    rawText: String,
    animateReveal: Boolean,
    onRevealFinished: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val segments = remember(rawText) { parseAiContentSegments(rawText) }
    var visible by remember(messageId) { mutableStateOf(!animateReveal) }
    LaunchedEffect(messageId, animateReveal) {
        if (animateReveal && !visible) {
            delay(16L)
            visible = true
            delay(520L)
            onRevealFinished()
        }
    }
    val revealAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0.04f,
        animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing),
        label = "aiFadeIn"
    )
    val revealShiftY by animateFloatAsState(
        targetValue = if (visible) 0f else 30f,
        animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
        label = "aiFadeShift"
    )
    val revealScale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.98f,
        animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
        label = "aiFadeScale"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = revealAlpha
                translationY = revealShiftY
                scaleX = revealScale
                scaleY = revealScale
            },
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        segments.forEachIndexed { idx, seg ->
            when (seg) {
                is AiContentSegment.Text -> {
                    AiMarkdownText(
                        text = seg.markdown,
                        animateReveal = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                is AiContentSegment.UiBlock -> {
                    when (seg.type) {
                        "checklist" -> AiChecklistCard(messageId = messageId, blockIdx = idx, data = seg.data)
                        "table" -> AiComparisonTableCard(data = seg.data)
                        "chart" -> AiChartCard(data = seg.data)
                        "flowchart" -> AiFlowchartCard(data = seg.data)
                        "timeline" -> AiTimelineCard(data = seg.data)
                        "summary_card" -> AiSummaryCard(data = seg.data)
                        "accordion" -> AiAccordionCard(data = seg.data)
                        else -> Unit
                    }
                }
            }
        }
    }
}

@Composable
fun AiMarkdownText(
    text: String,
    animateReveal: Boolean,
    modifier: Modifier = Modifier
) {
    var revealedWordCount by remember(text, animateReveal) {
        mutableIntStateOf(if (animateReveal) 0 else Int.MAX_VALUE)
    }
    val totalWords = remember(text) {
        text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.size
    }

    LaunchedEffect(text, animateReveal) {
        if (animateReveal) {
            val stepDelay = when {
                totalWords > 120 -> 14L
                totalWords > 60 -> 20L
                else -> 28L
            }
            for (w in 1..totalWords) {
                revealedWordCount = w
                delay(stepDelay)
            }
            revealedWordCount = Int.MAX_VALUE
        } else {
            revealedWordCount = Int.MAX_VALUE
        }
    }

    val visibleText = remember(text, revealedWordCount) {
        if (revealedWordCount >= totalWords || revealedWordCount == Int.MAX_VALUE) {
            text
        } else {
            var count = 0
            var cutIdx = text.length
            var inSpace = true
            for (idx in text.indices) {
                val ch = text[idx]
                if (ch.isWhitespace()) {
                    inSpace = true
                } else if (inSpace) {
                    count++
                    inSpace = false
                    if (count > revealedWordCount) {
                        cutIdx = idx
                        break
                    }
                }
            }
            text.substring(0, cutIdx).trimEnd()
        }
    }

    val lines = remember(visibleText) { visibleText.lines() }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        lines.forEach { rawLine ->
            val line = rawLine.trimEnd()
            when {
                line.trim() == "---" || line.trim() == "***" || line.trim() == "___" -> {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.22f)
                    )
                }
                Regex("^#{4,6}\\s+").containsMatchIn(line) -> {
                    Text(
                        text = formatAiInlineBold(line.replaceFirst(Regex("^#{4,6}\\s+"), "").trim()),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 6.dp, bottom = 1.dp)
                    )
                }
                line.startsWith("### ") -> {
                    Text(
                        text = formatAiInlineBold(line.removePrefix("### ").trim()),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                line.startsWith("## ") -> {
                    Text(
                        text = formatAiInlineBold(line.removePrefix("## ").trim()),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                    )
                }
                line.startsWith("# ") -> {
                    Text(
                        text = formatAiInlineBold(line.removePrefix("# ").trim()),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                line.startsWith("- ") || line.startsWith("* ") -> {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("•", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        Text(
                            text = formatAiInlineBold(line.drop(2).trim()),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                line.isBlank() -> {
                    Spacer(modifier = Modifier.height(2.dp))
                }
                else -> {
                    Text(
                        text = formatAiInlineBold(line),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

fun formatAiInlineBold(input: String): AnnotatedString {
    val parts = input.split("**")
    return buildAnnotatedString {
        parts.forEachIndexed { i, part ->
            if (i % 2 == 1) {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(part) }
            } else {
                append(part)
            }
        }
    }
}

@Composable
private fun AiChecklistCard(messageId: String, blockIdx: Int, data: JsonObject) {
    val glass = LocalGlassPalette.current
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("messmate_ai_checklists", Context.MODE_PRIVATE) }
    val title = data["title"]?.jsonPrimitive?.contentOrNull ?: "চেকলিস্ট"
    val items = remember(data) {
        data["items"]?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull } ?: emptyList()
    }
    if (items.isEmpty()) return

    val checkedState = remember(messageId, blockIdx, items.size) {
        mutableStateListOf<Boolean>().apply {
            items.indices.forEach { i ->
                add(prefs.getBoolean("${messageId}_${blockIdx}_$i", false))
            }
        }
    }
    val completedCount = checkedState.count { it }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = glass.glassSurfaceElevated,
        border = BorderStroke(1.dp, glass.glassBorderTop),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Checklist, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                Text(
                    "$completedCount/${items.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
            LinearProgressIndicator(
                progress = { if (items.isNotEmpty()) completedCount.toFloat() / items.size else 0f },
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)),
                color = glass.positive,
                trackColor = glass.glassSurface.copy(alpha = 0.5f)
            )
            items.forEachIndexed { idx, label ->
                val isChecked = checkedState.getOrElse(idx) { false }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            val next = !isChecked
                            checkedState[idx] = next
                            prefs.edit().putBoolean("${messageId}_${blockIdx}_$idx", next).apply()
                        }
                        .padding(vertical = 4.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Checkbox(
                        checked = isChecked,
                        onCheckedChange = { next ->
                            checkedState[idx] = next
                            prefs.edit().putBoolean("${messageId}_${blockIdx}_$idx", next).apply()
                        },
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        textDecoration = if (isChecked) TextDecoration.LineThrough else TextDecoration.None,
                        color = if (isChecked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun AiComparisonTableCard(data: JsonObject) {
    val glass = LocalGlassPalette.current
    val title = data["title"]?.jsonPrimitive?.contentOrNull ?: "তুলনামূলক টেবিল"
    val headers = remember(data) {
        val rawH = (data["headers"] ?: data["columns"])
        when (rawH) {
            is JsonArray -> rawH.map { jsonValueToDisplay(it) }
            else -> emptyList()
        }
    }
    val rows = remember(data) {
        val rawR = (data["rows"] ?: data["data"] ?: data["items"])
        when (rawR) {
            is JsonArray -> rawR.mapNotNull { rowEl ->
                when (rowEl) {
                    is JsonArray -> rowEl.map { jsonValueToDisplay(it) }
                    is JsonObject -> {
                        if (headers.isNotEmpty()) headers.map { h -> jsonValueToDisplay(rowEl[h]) }
                        else rowEl.values.map { jsonValueToDisplay(it) }
                    }
                    is JsonPrimitive -> listOf(jsonValueToDisplay(rowEl))
                    else -> null
                }
            }
            else -> emptyList()
        }
    }
    if (headers.isEmpty() && rows.isEmpty()) return

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = glass.glassSurfaceElevated,
        border = BorderStroke(1.dp, glass.glassBorderTop),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.TableChart, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                Column {
                    if (headers.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                                .padding(vertical = 8.dp, horizontal = 8.dp)
                        ) {
                            headers.forEach { h ->
                                Text(
                                    text = h,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.widthIn(min = 96.dp, max = 160.dp).padding(horizontal = 6.dp)
                                )
                            }
                        }
                    }
                    rows.forEachIndexed { rIdx, row ->
                        Row(
                            modifier = Modifier
                                .background(if (rIdx % 2 == 1) glass.glassSurface.copy(alpha = 0.35f) else Color.Transparent)
                                .padding(vertical = 8.dp, horizontal = 8.dp)
                        ) {
                            row.forEach { cell ->
                                Text(
                                    text = cell,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.widthIn(min = 96.dp, max = 160.dp).padding(horizontal = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiChartCard(data: JsonObject) {
    val glass = LocalGlassPalette.current
    val title = data["title"]?.jsonPrimitive?.contentOrNull ?: "ডেটা চার্ট"
    val chartType = data["chartType"]?.jsonPrimitive?.contentOrNull?.lowercase() ?: "bar"
    val unit = data["unit"]?.jsonPrimitive?.contentOrNull ?: ""
    val labels = remember(data) {
        data["labels"]?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull } ?: emptyList()
    }
    val values = remember(data) {
        data["values"]?.jsonArray?.mapNotNull { it.jsonPrimitive.doubleOrNull?.toFloat() } ?: emptyList()
    }
    val count = minOf(labels.size, values.size)
    if (count == 0) return

    val maxVal = (values.take(count).maxOrNull() ?: 1f).coerceAtLeast(1f)
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    val animFrac by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(750, easing = FastOutSlowInEasing),
        label = "chartAnim"
    )
    val primary = MaterialTheme.colorScheme.primary
    val accent = Color(0xFF38BDF8)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = glass.glassSurfaceElevated,
        border = BorderStroke(1.dp, glass.glassBorderTop),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.BarChart, null, tint = primary, modifier = Modifier.size(18.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }

            if (chartType == "line" && count >= 2) {
                Canvas(modifier = Modifier.fillMaxWidth().height(150.dp).padding(horizontal = 8.dp, vertical = 6.dp)) {
                    val stepX = size.width / (count - 1).coerceAtLeast(1)
                    val pts = (0 until count).map { i ->
                        val frac = (values[i] / maxVal) * animFrac
                        Offset(i * stepX, size.height - (frac * (size.height - 16.dp.toPx())) - 8.dp.toPx())
                    }
                    val path = Path().apply {
                        pts.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
                    }
                    drawPath(path, color = primary, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
                    pts.forEach { p ->
                        drawCircle(color = accent, radius = 5.dp.toPx(), center = p)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    (0 until count).forEach { i ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$unit${values[i].toInt()}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = primary)
                            Text(labels[i], style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            } else {
                // Animated Bar Chart
                Row(
                    modifier = Modifier.fillMaxWidth().height(160.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    (0 until count).forEach { i ->
                        val ratio = ((values[i] / maxVal) * animFrac).coerceIn(0.04f, 1f)
                        Column(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Text(
                                text = "$unit${if (values[i] % 1f == 0f) values[i].toInt() else "%.1f".format(values[i])}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = primary,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.58f)
                                    .weight(1f, fill = false)
                                    .fillMaxHeight(ratio)
                                    .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                    .background(Brush.verticalGradient(listOf(accent, primary)))
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = labels[i],
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiFlowchartCard(data: JsonObject) {
    val glass = LocalGlassPalette.current
    val title = data["title"]?.jsonPrimitive?.contentOrNull ?: "ওয়ার্কফ্লো ডায়াগ্রাম"
    val steps = remember(data) {
        data["steps"]?.jsonArray?.mapNotNull { el ->
            val obj = el.jsonObject
            val st = obj["title"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            val dt = obj["detail"]?.jsonPrimitive?.contentOrNull.orEmpty()
            st to dt
        } ?: emptyList()
    }
    if (steps.isEmpty()) return
    val primary = MaterialTheme.colorScheme.primary

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = glass.glassSurfaceElevated,
        border = BorderStroke(1.dp, glass.glassBorderTop),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.AccountTree, null, tint = primary, modifier = Modifier.size(18.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(4.dp))
            steps.forEachIndexed { idx, (stepTitle, detail) ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = glass.glassSurface.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(26.dp).clip(CircleShape).background(primary.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("${idx + 1}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = primary)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stepTitle, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            if (detail.isNotBlank()) {
                                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                if (idx < steps.lastIndex) {
                    Box(modifier = Modifier.fillMaxWidth().height(20.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.size(width = 20.dp, height = 20.dp)) {
                            val cx = size.width / 2f
                            drawLine(primary, Offset(cx, 0f), Offset(cx, size.height - 4f), strokeWidth = 2.dp.toPx())
                            val arrow = Path().apply {
                                moveTo(cx - 5.dp.toPx(), size.height - 8.dp.toPx())
                                lineTo(cx, size.height - 1.dp.toPx())
                                lineTo(cx + 5.dp.toPx(), size.height - 8.dp.toPx())
                            }
                            drawPath(arrow, primary, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiTimelineCard(data: JsonObject) {
    val glass = LocalGlassPalette.current
    val title = data["title"]?.jsonPrimitive?.contentOrNull ?: "টাইমলাইন"
    val items = remember(data) {
        data["items"]?.jsonArray?.mapNotNull { el ->
            val obj = el.jsonObject
            Triple(
                obj["time"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                obj["title"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null,
                obj["detail"]?.jsonPrimitive?.contentOrNull.orEmpty()
            )
        } ?: emptyList()
    }
    if (items.isEmpty()) return
    val primary = MaterialTheme.colorScheme.primary

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = glass.glassSurfaceElevated,
        border = BorderStroke(1.dp, glass.glassBorderTop),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Timeline, null, tint = primary, modifier = Modifier.size(18.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            items.forEachIndexed { idx, (timeStr, itemTitle, detail) ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(18.dp)) {
                        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(primary))
                        if (idx < items.lastIndex) {
                            Box(modifier = Modifier.width(2.dp).height(34.dp).background(primary.copy(alpha = 0.35f)))
                        }
                    }
                    Column(modifier = Modifier.weight(1f).padding(bottom = 4.dp)) {
                        if (timeStr.isNotBlank()) {
                            Text(timeStr, style = MaterialTheme.typography.labelSmall, color = primary, fontWeight = FontWeight.Bold)
                        }
                        Text(itemTitle, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        if (detail.isNotBlank()) {
                            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiSummaryCard(data: JsonObject) {
    val glass = LocalGlassPalette.current
    val title = data["title"]?.jsonPrimitive?.contentOrNull ?: "সারসংক্ষেপ"
    val items = remember(data) {
        data["items"]?.jsonArray?.mapNotNull { el ->
            val obj = el.jsonObject
            val lbl = obj["label"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            val v = obj["value"]?.jsonPrimitive?.contentOrNull.orEmpty()
            lbl to v
        } ?: emptyList()
    }
    if (items.isEmpty()) return

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = glass.glassSurfaceElevated,
        border = BorderStroke(1.dp, glass.glassBorderTop),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Analytics, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            items.chunked(2).forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { (lbl, valStr) ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = glass.glassSurface.copy(alpha = 0.55f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(lbl, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(valStr, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun AiAccordionCard(data: JsonObject) {
    val glass = LocalGlassPalette.current
    val title = data["title"]?.jsonPrimitive?.contentOrNull ?: "বিস্তারিত"
    val sections = remember(data) {
        data["sections"]?.jsonArray?.mapNotNull { el ->
            val obj = el.jsonObject
            val st = obj["title"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            val ct = obj["content"]?.jsonPrimitive?.contentOrNull.orEmpty()
            st to ct
        } ?: emptyList()
    }
    if (sections.isEmpty()) return

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = glass.glassSurfaceElevated,
        border = BorderStroke(1.dp, glass.glassBorderTop),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp).animateContentSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            sections.forEach { (secTitle, secBody) ->
                var expanded by remember { mutableStateOf(false) }
                Surface(
                    onClick = { expanded = !expanded },
                    shape = RoundedCornerShape(12.dp),
                    color = glass.glassSurface.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(secTitle, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Icon(
                                if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        AnimatedVisibility(visible = expanded) {
                            Text(
                                secBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
