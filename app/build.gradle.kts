plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.hilt.android)
    alias(libs.plugins.ksp)
    alias(libs.plugins.google.services)
}

// CI sets KEYSTORE_PATH, KEYSTORE_PASSWORD, KEY_ALIAS, and KEY_PASSWORD when
// release signing secrets are configured. When absent, release signing falls back
// cleanly to the repository-owned development keystore.

android {
    namespace = "com.messmate.ai"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.messmate.ai"
        minSdk = 26
        targetSdk = 35
        versionCode = 45
        versionName = "2.0.43"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }

        buildConfigField("String", "SUPABASE_URL", "\"https://tnimyagmyzpqeocirlwp.supabase.co\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"sb_publishable_GGxylwJA8BdHAARyytOk-Q_t0fh9pXk\"")
    }

    signingConfigs {
        named("debug") {
            storeFile = rootProject.file("signing/debug.jks")
            storePassword = "android"
            keyAlias = "messmate-debug"
            keyPassword = "android"
            storeType = "JKS"
        }

        create("release") {
            val keystorePath = System.getenv("KEYSTORE_PATH")?.trim()?.takeIf { it.isNotEmpty() }
            val keystorePassword = System.getenv("KEYSTORE_PASSWORD")?.takeIf { it.isNotEmpty() }
            val releaseKeyAlias = System.getenv("KEY_ALIAS")?.trim()?.takeIf { it.isNotEmpty() }
            val releaseKeyPassword = System.getenv("KEY_PASSWORD")?.takeIf { it.isNotEmpty() }
            val keystoreType = System.getenv("KEYSTORE_TYPE")?.trim()?.takeIf { it.isNotEmpty() } ?: "JKS"

            if (
                keystorePath != null &&
                keystorePassword != null &&
                releaseKeyAlias != null &&
                releaseKeyPassword != null
            ) {
                storeFile = rootProject.file(keystorePath)
                storePassword = keystorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
                storeType = keystoreType
            } else {
                storeFile = rootProject.file("signing/debug.jks")
                storePassword = "android"
                keyAlias = "messmate-debug"
                keyPassword = "android"
                storeType = "JKS"
            }
        }
    }

    buildTypes {
        release {
            // Explicit signing only: private release key when supplied, permanent debug key otherwise.
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            signingConfig = signingConfigs.getByName("debug")
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons)
    implementation(libs.androidx.navigation.compose)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.room.paging)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.paging.runtime)
    implementation(libs.androidx.paging.compose)

    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    implementation(platform(libs.supabase.bom))
    implementation(libs.supabase.auth)
    implementation(libs.supabase.postgrest)
    implementation(libs.supabase.realtime)
    implementation(libs.supabase.storage)
    implementation(libs.ktor.client.okhttp)

    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.google.identity.googleid)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.coil.compose)
    implementation(libs.firebase.messaging)

    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(libs.truth)
    testImplementation(libs.kotlinx.coroutines.test)
}

// Temporary CI diagnostic bridge; removed before publication.
run {
    val pending = StringBuilder()
    val recent = java.util.ArrayDeque<String>()
    var reported = false
    val summaryPath = System.getenv("GITHUB_STEP_SUMMARY")
    fun report(title: String, detail: String) {
        if (reported) return
        reported = true
        val tail = synchronized(recent) { recent.toList().takeLast(180) }.joinToString("\n")
        val text = "CI_DIAGNOSTIC $title\n$detail\n\n$tail\n".take(55000)
        if (!summaryPath.isNullOrBlank()) {
            java.io.File(summaryPath).appendText("\n### CI diagnostic\n\n```text\n${text.replace("```", "` ` `")}\n```\n")
        }
        val clean = text.replace(Regex("\u001B\\[[;\\d]*m"), "")
        val candidates = clean.lines().filter {
            val line = it.trimStart()
            line.startsWith("e: ") || line.startsWith("error:") || line.contains("Unresolved reference") ||
                line.contains("Type mismatch") || line.contains("Compilation error") || line.contains("Execution failed")
        }.ifEmpty { clean.lines().filter { it.isNotBlank() }.takeLast(8) }
        candidates.take(8).forEach { line ->
            val escaped = line.replace("%", "%25").replace("\r", "%0D").replace("\n", "%0A").take(1800)
            logger.lifecycle("::error::$escaped")
        }
    }
    gradle.taskGraph.afterTask { task, state ->
        val failure = state.failure
        if (failure != null) report("task=${task.path}", failure.stackTraceToString().take(12000))
    }
    runCatching {
        val getServices = gradle.javaClass.methods.first { it.name == "getServices" && it.parameterCount == 0 }
        getServices.isAccessible = true
        val services = getServices.invoke(gradle)
        val managerClass = Class.forName("org.gradle.internal.logging.LoggingManagerInternal")
        val registryClass = Class.forName("org.gradle.internal.service.ServiceRegistry")
        val manager = registryClass.getMethod("get", Class::class.java).invoke(services, managerClass)
        val listenerClass = Class.forName("org.gradle.internal.logging.events.OutputEventListener")
        val listener = java.lang.reflect.Proxy.newProxyInstance(listenerClass.classLoader, arrayOf(listenerClass)) { _, method, args ->
            if (method.name == "onOutput" && args != null && args.isNotEmpty() && args[0] != null) {
                val event = args[0]
                val chunk = try {
                    when (event.javaClass.name) {
                        "org.gradle.internal.logging.events.StyledTextOutputEvent" -> {
                            val spans = event.javaClass.getMethod("getSpans").invoke(event) as List<*>
                            spans.joinToString("") { span -> span!!.javaClass.getMethod("getText").invoke(span).toString() }
                        }
                        "org.gradle.internal.logging.events.LogEvent" -> event.javaClass.getMethod("getMessage").invoke(event)?.toString()
                        else -> null
                    }
                } catch (_: Throwable) { null }
                if (chunk != null) synchronized(recent) {
                    pending.append(chunk)
                    var newline = pending.indexOf("\n")
                    while (newline >= 0) {
                        val line = pending.substring(0, newline).removeSuffix("\r")
                        pending.delete(0, newline + 1)
                        recent.addLast(line)
                        while (recent.size > 260) recent.removeFirst()
                        newline = pending.indexOf("\n")
                    }
                }
            }
            null
        }
        managerClass.getMethod("addOutputEventListener", listenerClass).invoke(manager, listener)
    }.onFailure { report("listener setup failed", it.stackTraceToString()) }
}

logger.lifecycle("::notice::CI reporter active for v2.0.43 diagnostics")
