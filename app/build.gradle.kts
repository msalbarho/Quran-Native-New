import java.security.MessageDigest
import java.util.Properties

import org.gradle.api.tasks.util.PatternFilterable

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

// Recitation engines: whisper.cpp native build (on by default).
val enableWhisperNative = (project.findProperty("whisperNative") ?: "true").toString().toBoolean()

val unifiedDbSource = rootProject.file("public/db/quran_unified.db")
val quranDbContentHash = MessageDigest.getInstance("SHA-256").let { digest ->
    unifiedDbSource.inputStream().use { input ->
        val buffer = ByteArray(1024 * 1024)
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            digest.update(buffer, 0, read)
        }
    }
    digest.digest().joinToString("") { "%02x".format(it) }
}

val keystorePropertiesFile = rootProject.file("public/keystore.properties")
val keystoreProperties = Properties()
if (keystorePropertiesFile.exists()) {
    keystorePropertiesFile.inputStream().use { keystoreProperties.load(it) }
}

android {
    namespace = "com.quransunah.app"
    compileSdk = 36
    // NDK for the vendored whisper.cpp (recitation engine #2). Override with -PwhisperNative=false to skip.
    ndkVersion = "27.0.12077973"

    defaultConfig {
        applicationId = "com.quransunah.app"
        minSdk = 24
        targetSdk = 36
        versionCode = 29
        versionName = "4.3.3"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "QURAN_DB_CONTENT_HASH", "\"$quranDbContentHash\"")
        buildConfigField("long", "QURAN_DB_CONTENT_BYTES", "${unifiedDbSource.length()}L")
        ndk {
            abiFilters += listOf("armeabi-v7a", "arm64-v8a")
        }
        buildConfigField("boolean", "WHISPER_NATIVE", enableWhisperNative.toString())
        if (enableWhisperNative) {
            externalNativeBuild { cmake { arguments += listOf("-DANDROID_STL=c++_shared", "-DCMAKE_BUILD_TYPE=Release", "-DANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES=ON") } }
        }
    }

    signingConfigs {
        create("release") {
            if (keystorePropertiesFile.exists()) {
                val storeFileName = keystoreProperties.getProperty("storeFile")
                if (!storeFileName.isNullOrBlank()) {
                    storeFile = rootProject.file("public/$storeFileName")
                    storePassword = keystoreProperties.getProperty("storePassword")
                    keyAlias = keystoreProperties.getProperty("keyAlias")
                    keyPassword = keystoreProperties.getProperty("keyPassword")
                }
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            isDebuggable = false
            isJniDebuggable = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            if (keystorePropertiesFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
    }

    compileOptions {
        isCoreLibraryDesugaringEnabled = true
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
    androidResources {
        // Keep every LanguageRegistry locale in the APK.
        // "in" is the Android resource config for registry tag id (values-in).
        // "fa-rAF" is the Android resource config for registry tag fa-AF.
        localeFilters += listOf(
            "ar", "en", "nb", "id", "in",
            "ur", "bn", "hi", "tr",
            "fa", "fa-rAF", "fr",
            "ha", "ms", "ps", "pa",
            "uz", "ru", "sw", "so",
            "ku", "zgh", "de",
        )
    }
    bundle {
        density {
            enableSplit = true
        }
        language {
            enableSplit = false
        }
        abi {
            enableSplit = true
        }
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "META-INF/DEPENDENCIES"
            excludes += "META-INF/LICENSE*"
            excludes += "META-INF/NOTICE*"
            excludes += "META-INF/*.kotlin_module"
        }
        // sherpa-onnx (onnxruntime statically linked) is large; keep native libs compressed in the APK.
        jniLibs { useLegacyPackaging = true }
    }
    if (enableWhisperNative) {
        externalNativeBuild { cmake { path = file("src/main/cpp/CMakeLists.txt"); version = "3.22.1" } }
    }
    testOptions { unitTests { isReturnDefaultValues = true } }
    sourceSets {
        getByName("androidTest").assets.srcDir("$projectDir/schemas")
    }
}

fun resolvePythonExecutable(): String? {
    val candidates = listOf(
        System.getenv("LOCALAPPDATA")?.let { "$it\\Programs\\Python\\Python314\\python.exe" },
        System.getenv("LOCALAPPDATA")?.let { "$it\\Programs\\Python\\Python313\\python.exe" },
        System.getenv("LOCALAPPDATA")?.let { "$it\\Programs\\Python\\Python312\\python.exe" },
        "C:\\Program Files\\Python314\\python.exe",
        "C:\\Program Files\\Python313\\python.exe",
        "C:\\Program Files\\Python312\\python.exe",
        "py",
        "python3",
        "python",
    ).filterNotNull()
    for (cmd in candidates) {
        val args = if (cmd == "py") listOf(cmd, "-3", "--version") else listOf(cmd, "--version")
        val proc = runCatching {
            ProcessBuilder(args)
                .redirectErrorStream(true)
                .start()
        }.getOrNull() ?: continue
        val exited = proc.waitFor()
        val out = proc.inputStream.bufferedReader().readText()
        if (exited == 0 && out.contains("Python")) return if (cmd == "py") "py" else cmd
    }
    return null
}

val pythonExecutable = resolvePythonExecutable()
val pythonCommandPrefix: List<String> = when (pythonExecutable) {
    null -> emptyList()
    "py" -> listOf("py", "-3")
    else -> listOf(pythonExecutable)
}

// Medina page fonts: the exact 604 coloured QPC V4 tajweed fonts public/fonts/qcf4/p1.ttf..p604.ttf (COLR v0 + CPAL).
val qcf4FontDir = rootProject.file("public/fonts/qcf4")
val qcf4PageFontNames = (1..604).map { "p$it.ttf" }.toSet()
val validateQpcV4PageFonts by tasks.registering {
    group = "assets"
    description = "Require the exact 604 QPC V4 page-font set in public/fonts/qcf4."
    inputs.dir(qcf4FontDir)
    doLast {
        if (!qcf4FontDir.isDirectory) {
            throw GradleException("Required QPC V4 page-font directory is missing: $qcf4FontDir")
        }
        val ttfNames = qcf4FontDir.listFiles()
            ?.filter { it.isFile && it.extension.equals("ttf", ignoreCase = true) }
            ?.map { it.name }
            ?.toSet()
            .orEmpty()
        val missing = qcf4PageFontNames - ttfNames
        val unexpected = ttfNames - qcf4PageFontNames
        val empty = qcf4PageFontNames.filter { !qcf4FontDir.resolve(it).isFile || qcf4FontDir.resolve(it).length() == 0L }
        if (missing.isNotEmpty() || unexpected.isNotEmpty() || empty.isNotEmpty()) {
            throw GradleException(
                "Invalid QPC V4 page-font set in $qcf4FontDir: " +
                    "missing=${missing.sorted().take(12)}, unexpected=${unexpected.sorted().take(12)}, empty=${empty.take(12)}",
            )
        }
        logger.lifecycle("Validated ${qcf4PageFontNames.size} QPC V4 page fonts; no extra TTFs present.")
    }
}

val optimizePackagedFonts by tasks.registering(Exec::class) {
    group = "assets"
    description = "Compact packaged TTFs without dropping QCF ligatures."
    dependsOn(validateQpcV4PageFonts)
    onlyIf { pythonCommandPrefix.isNotEmpty() }
    workingDir = rootProject.projectDir
    commandLine(pythonCommandPrefix + listOf("tools/optimize_ttf_fonts.py"))
}

val generatedPublicAssets = layout.buildDirectory.dir("generated/publicAssets")
val syncPublicFontAssets by tasks.registering(Copy::class) {
    dependsOn(optimizePackagedFonts)
    doFirst {
        layout.projectDirectory.file("src/main/assets/fonts/qbsml.ttf").asFile.delete()
        val generatedFonts = generatedPublicAssets.get().asFile.resolve("fonts")
        generatedFonts.resolve("qcf4").listFiles()
            ?.filter { it.isFile && it.extension.equals("ttf", ignoreCase = true) && it.name !in qcf4PageFontNames }
            ?.forEach { it.delete() }
        generatedFonts.resolve("hafsq1.ttf").delete()
        generatedFonts.resolve("hafsq2.ttf").delete()
        generatedFonts.resolve("ksax.ttf").delete()
    }
    from(rootProject.file("public/fonts")) {
        include(
            "hafs.ttf",
            "ksa.ttf",
            "qbsml.ttf",
            "juz.ttf",
            "Amiri-Regular.ttf",
            "Amiri-Bold.ttf",
            "NotoNaskhArabic-Regular.ttf",
            "NotoNaskhArabic-Bold.ttf",
            "qcf4/p*.ttf",
        )
        exclude("*.woff", "*.woff2", "hafsq1.ttf", "hafsq2.ttf", "ksax.ttf")
    }
    into(generatedPublicAssets.map { it.asFile.resolve("fonts") })
    doLast {
        val packagedPageFonts = generatedPublicAssets.get().asFile.resolve("fonts/qcf4")
            .listFiles()
            ?.filter { it.isFile && it.extension.equals("ttf", ignoreCase = true) }
            ?.map { it.name }
            ?.toSet()
            .orEmpty()
        if (packagedPageFonts != qcf4PageFontNames) {
            throw GradleException("Generated QPC V4 assets differ from p1.ttf..p604.ttf: found ${packagedPageFonts.size} page-font files")
        }
    }
}

val packagedDbDir = layout.projectDirectory.dir("src/main/assets/databases")

val purgeLegacyAssetDb by tasks.registering {
    group = "assets"
    description = "Remove legacy assets/db copies and SQLite sidecar files so they never ship."
    doLast {
        val legacyDb = layout.projectDirectory.dir("src/main/assets/db").asFile
        if (legacyDb.exists()) {
            legacyDb.deleteRecursively()
        }
        packagedDbDir.asFile.listFiles()
            ?.filter { it.name.endsWith(".db-wal") || it.name.endsWith(".db-shm") }
            ?.forEach { it.delete() }
    }
}

val syncPackagedDatabases by tasks.registering(Copy::class) {
    group = "assets"
    description = "Copy the verified immutable Quran database into assets/databases."
    dependsOn(purgeLegacyAssetDb)
    onlyIf { unifiedDbSource.isFile }
    doFirst {
        listOf("quran_final.db", "quran_tafsir.db", "quran-markers.sqlite")
            .map { packagedDbDir.asFile.resolve(it) }
            .filter { it.exists() }
            .forEach { it.delete() }
    }
    from(unifiedDbSource) {
        rename { "quran_unified.db" }
    }
    into(packagedDbDir)
    doLast {
        packagedDbDir.asFile.listFiles()
            ?.filter { it.name.endsWith(".db-wal") || it.name.endsWith(".db-shm") }
            ?.forEach { it.delete() }
    }
}

android.sourceSets.getByName("main").assets.srcDir(generatedPublicAssets)
// Never package the legacy duplicate tree, SQLite runtime sidecars, or source fonts.
(android.sourceSets.getByName("main").assets as PatternFilterable).exclude(
    "**/db/**/*",
    "**/*.db-wal",
    "**/*.db-shm",
    "**/*.woff",
    "**/*.woff2",
)

tasks.configureEach {
    if (name.contains("merge", ignoreCase = true) && name.contains("Assets")) {
        dependsOn(syncPublicFontAssets)
        dependsOn(syncPackagedDatabases)
        dependsOn(purgeLegacyAssetDb)
    }
    if (name == "preBuild") {
        dependsOn(syncPublicFontAssets)
        dependsOn(syncPackagedDatabases)
        dependsOn(purgeLegacyAssetDb)
    }
}

dependencies {
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.3")
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.service)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    implementation(libs.media3.exoplayer)
    implementation(libs.media3.session)
    implementation(libs.media3.transformer)
    // CarConnection broadcasts only — media Auto uses MediaLibraryService, not CarAppService.
    implementation(libs.androidx.car.app)

    implementation(libs.datastore.preferences)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation("org.json:json:20240303")
    testImplementation("org.xerial:sqlite-jdbc:3.47.2.0")
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.room.testing)
    androidTestImplementation("androidx.media:media:1.7.0")
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
    arg("room.incremental", "true")
}
