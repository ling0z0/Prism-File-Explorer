import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.jetbrains.kotlin.android)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.baselineprofile)
}

android {
    namespace = "com.techflyers.compose.file.explorer"

    // AGP 9 新语法：compileSdk 37.1，配合 Compose BOM 2026.11.01
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }
    // compileSdkExtension 在 AGP 9 中已移除，无需再设置
    ndkVersion = "28.2.13676358"

    defaultConfig {
        applicationId = "com.techflyers.compose.file.explorer"
        minSdk = 26
        targetSdk = 36 // 暂不升级 targetSdk，稳定优先
        versionCode = 18
        versionName = "2.6"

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
            excludes += listOf(
                "META-INF/DEPENDENCIES",
                "META-INF/LICENSE*",
                "META-INF/NOTICE*",
                "META-INF/INDEX.LIST",
                "META-INF/*.kotlin_module",
                "META-INF/versions/**/module-info.class",
                "META-INF/versions/9/OSGI-INF/MANIFEST.MF"
            )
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

    splits {
        abi {
            val abiFilter = (findProperty("abiFilter") as String?)?.trim().orEmpty()
            val useSplits = abiFilter.isEmpty() || abiFilter.equals("all", ignoreCase = true)
            isEnable = useSplits
            reset()
            include("armeabi-v7a", "arm64-v8a", "x86_64")
            isUniversalApk = true
        }
    }

    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
}

// Kotlin 2.4.21：仅设定 jvmTarget，不锁定 apiVersion（默认跟随 2.4）
kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_21)
    }
}

dependencies {
    "baselineProfile"(project(":baselineprofile"))
    implementation(libs.androidx.profileinstaller)
    coreLibraryDesugaring(libs.desugar.jdk.libs)

    compileOnly("org.eclipse.jdt:org.eclipse.jdt.annotation:2.2.600")

    implementation(project(":terminal-emulator"))
    implementation(project(":terminal-view"))
    implementation(project(":proot"))
    implementation(project(":link2symlink"))

    implementation(files("libs/APKEditor.jar"))

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose.android)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.material)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.icons.extended)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.ui.tooling.preview.android)

    implementation(libs.androidx.datastore)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.ui)
    implementation(libs.androidx.media3.ui.compose)
    implementation(libs.nextlib.media3ext)
    implementation(libs.androidx.palette.ktx)

    implementation(libs.sora.editor)
    implementation(libs.sora.editor.language.java)
    implementation(libs.sora.editor.language.textmate)

    implementation(libs.coil.compose)
    implementation(libs.coil.gif)
    implementation(libs.coil.svg)
    implementation(libs.coil.video)
    implementation(libs.zoomable.image.coil3)
    implementation(libs.okio)

    implementation(libs.accompanist.systemuicontroller)
    implementation(libs.cascade.compose)
    implementation(libs.compose.swipebox)
    implementation(libs.grid)
    implementation(libs.reorderable)
    implementation(libs.zoomable)

    implementation(libs.apksig)
    implementation(libs.commons.net)
    implementation(libs.gson)
    implementation(libs.storage)
    implementation(libs.zip4j)
    implementation(libs.commons.compress)
    implementation(libs.xz)
    implementation(libs.rtfparserkit)

    implementation("org.apache.poi:poi:6.0.0")
    implementation("org.apache.poi:poi-scratchpad:6.0.0")

    implementation(libs.markwon.core)
    implementation(libs.markwon.tables)
    implementation(libs.markwon.latex)
    implementation(libs.markwon.strikethrough)
    implementation(libs.markwon.tasklist)
    implementation(libs.markwon.image)
    implementation(libs.markwon.html)

    implementation(libs.okhttp)
    implementation(libs.onnxruntime.android)

    implementation("com.tom-roush:pdfbox-android:2.0.27.0")
    implementation("androidx.pdf:pdf-viewer-fragment:1.0.0-alpha19")
    implementation("androidx.fragment:fragment-compose:1.9.1")

    implementation(libs.sshj)
    implementation("org.bouncycastle:bcprov-jdk18on:1.87")
    implementation("org.bouncycastle:bcpkix-jdk18on:1.87")

    implementation(libs.jcifs.ng) {
        exclude(group = "org.bouncycastle", module = "bcprov-jdk18on")
        exclude(group = "org.bouncycastle", module = "bcprov-jdk15to18")
    }

    implementation("com.google.zxing:core:3.5.4")
    implementation(libs.mlkit.text.recognition)

    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")

    testImplementation("junit:junit:4.13.2")
}

configurations.all {
    exclude(group = "org.bouncycastle", module = "bcprov-jdk15to18")
    exclude(group = "org.bouncycastle", module = "bcpkix-jdk15to18")
    exclude(group = "org.bouncycastle", module = "bcutil-jdk15to18")
}
