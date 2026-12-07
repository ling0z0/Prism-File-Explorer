import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.jetbrains.kotlin.android)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.baselineprofile)
}

android {
    namespace = "com.techflyers.compose.file.explorer"
    compileSdk = 36
    compileSdkExtension = 19
    ndkVersion = "28.2.13676358"

    defaultConfig {
        applicationId = "com.techflyers.compose.file.explorer"
        minSdk = 26
        targetSdk = 36
        versionCode = 18
        versionName = "2.6"

        // [CI] 通过 -PabiFilter=<abi[,abi...]> 或 -PabiFilter=all 控制 ABI。
        //  - 传具体 ABI：只产出该架构 APK（关闭 splits，用 ndk.abiFilters 过滤）
        //  - 不传 / 传 all：交给下方 splits 处理（4 个单架构 + universal 混合包）
        val abiFilter = (findProperty("abiFilter") as String?)?.trim().orEmpty()
        if (abiFilter.isNotEmpty() && !abiFilter.equals("all", ignoreCase = true)) {
            ndk {
                abiFilters += abiFilter.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            }
        }
    }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    buildFeatures {
        viewBinding = true
    }

    signingConfigs {
        create("release") {
            val localProperties = Properties()
            val localPropertiesFile = rootProject.file("local.properties")
            if (localPropertiesFile.exists()) {
                localPropertiesFile.inputStream().use { localProperties.load(it) }
            }
            val storeFilePath = localProperties.getProperty("signing.storeFilePath")
            if (!storeFilePath.isNullOrEmpty() && file(storeFilePath).exists()) {
                storeFile = file(storeFilePath)
                storePassword = localProperties.getProperty("signing.storePassword")
                keyAlias = localProperties.getProperty("signing.keyAlias")
                keyPassword = localProperties.getProperty("signing.keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            val releaseSigning = signingConfigs.getByName("release")
            if (releaseSigning.storeFile != null) {
                signingConfig = releaseSigning
            }
        }
        release {
            isMinifyEnabled = true
            val releaseSigning = signingConfigs.getByName("release")
            signingConfig = if (releaseSigning.storeFile != null) {
                releaseSigning
            } else {
                signingConfigs.getByName("debug")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    packaging {
        resources {
            excludes += "META-INF/versions/9/OSGI-INF/MANIFEST.MF"
        }
        jniLibs.useLegacyPackaging = true
    }

    compileOptions {
        isCoreLibraryDesugaringEnabled = true

        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    baselineProfile {
        dexLayoutOptimization = true
    }

    // [CI] 仅在未通过 -PabiFilter 指定具体 ABI 时启用 splits。
    // 传了具体 ABI 时由 defaultConfig 的 ndk.abiFilters 过滤，这里必须关闭，
    // 否则 Gradle 会同时按 splits 拆分并产出 universal，导致产物不符合预期。
    splits {
        abi {
            val abiFilter = (findProperty("abiFilter") as String?)?.trim().orEmpty()
            val useSplits = abiFilter.isEmpty() || abiFilter.equals("all", ignoreCase = true)
            isEnable = useSplits
            reset()
            include("armeabi-v7a", "arm64-v8a", "x86", "x86_64")
            isUniversalApk = true
        }
    }

    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
}

// ✅ 新增：替代原来的 kotlinOptions（必须放在 android { } 外层）
kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_21)
        apiVersion.set(KotlinVersion.KOTLIN_1_9)
    }
}

dependencies {
    "baselineProfile"(project(":baselineprofile"))
    implementation(libs.androidx.profileinstaller)
    coreLibraryDesugaring(libs.desugar.jdk.libs)

    // Terminal Emulator
    implementation(project(":terminal-emulator"))
    implementation(project(":terminal-view"))
    implementation(project(":proot"))
    implementation(project(":link2symlink"))

    // Local/File-based dependencies
    implementation(files("libs/APKEditor.jar"))

    // AndroidX - Core & Lifecycle
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose.android)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.material)

    // Jetpack Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.icons.extended)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.ui.tooling.preview.android)

    // Other Jetpack & Android Libraries
    implementation(libs.androidx.datastore)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.ui)
    implementation(libs.androidx.media3.ui.compose)
    implementation(libs.nextlib.media3ext)
    implementation(libs.androidx.palette.ktx)

    // Sora Code Editor
    implementation(libs.sora.editor)
    implementation(libs.sora.editor.language.java)
    implementation(libs.sora.editor.language.textmate)

    // Image Loading - Coil
    implementation(libs.coil.compose)
    implementation(libs.coil.gif)
    implementation(libs.coil.svg)
    implementation(libs.coil.video)
    implementation(libs.zoomable.image.coil3)
    implementation(libs.okio)

    // Third-Party UI/Compose Utilities
    implementation(libs.accompanist.systemuicontroller)
    implementation(libs.cascade.compose)
    implementation(libs.compose.swipebox)
    implementation(libs.grid)
    implementation(libs.reorderable)
    implementation(libs.zoomable)

    // Third-Party General Utilities
    implementation(libs.apksig)
    implementation(libs.commons.net)
    implementation(libs.gson)
    implementation(libs.storage)
    implementation(libs.zip4j)
    implementation(libs.commons.compress)
    implementation(libs.xz)
    implementation(libs.rtfparserkit)

    // Apache POI for legacy .doc / .xls / .ppt fallback conversion
    implementation("org.apache.poi:poi:3.17")
    implementation("org.apache.poi:poi-scratchpad:3.17")

    // Markdown Rendering
    implementation(libs.markwon.core)
    implementation(libs.markwon.tables)
    implementation(libs.markwon.latex)
    implementation(libs.markwon.strikethrough)
    implementation(libs.markwon.tasklist)
    implementation(libs.markwon.image)
    implementation(libs.markwon.html)

    // Networking (Convertio API)
    implementation(libs.okhttp)

    // ONNX Runtime (FileAI Semantic Search)
    implementation(libs.onnxruntime.android)

    // PDF Text Extraction & Decryption (kept for password handling + reflow)
    implementation("com.tom-roush:pdfbox-android:2.0.27.0")

    // Jetpack PDF viewer — native text selection + native Find-in-document
    implementation("androidx.pdf:pdf-viewer-fragment:1.0.0-alpha19")
    implementation("androidx.fragment:fragment-compose:1.8.5")

    implementation(libs.sshj)
    implementation("org.bouncycastle:bcprov-jdk18on:1.78.1")
    implementation("org.bouncycastle:bcpkix-jdk18on:1.78.1")

    // SMB / CIFS support (discovery & client)
    implementation(libs.jcifs.ng) {
        exclude(group = "org.bouncycastle", module = "bcprov-jdk18on")
        exclude(group = "org.bouncycastle", module = "bcprov-jdk15to18")
    }

    // QR Code Generation (offline)
    implementation("com.google.zxing:core:3.5.3")

    // Google ML Kit — on-device OCR for images and scanned PDFs
    implementation(libs.mlkit.text.recognition)

    // Shizuku (privileged file access)
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")

    testImplementation("junit:junit:4.13.2")
}

configurations.all {
    exclude(group = "org.bouncycastle", module = "bcprov-jdk15to18")
    exclude(group = "org.bouncycastle", module = "bcpkix-jdk15to18")
    exclude(group = "org.bouncycastle", module = "bcutil-jdk15to18")
}
