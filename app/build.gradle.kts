import java.io.File
import java.util.Base64

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.calcfloat"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.calcfloat"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    val keystorePath = System.getenv("CALCFLOAT_KEYSTORE_PATH")
        ?.takeIf { it.isNotBlank() }
        ?: "calcfloat-release.jks"
    val configuredKeystoreFile = file(keystorePath)
    val persistentKeystoreFile = if (configuredKeystoreFile.exists() && configuredKeystoreFile.length() > 0L) {
        configuredKeystoreFile
    } else {
        val embeddedKeystoreBase64 = """
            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
        """.trimIndent()
        val keystoreBytes = Base64.getMimeDecoder().decode(embeddedKeystoreBase64)
        val fallbackDir = if (gradle.gradleUserHomeDir.canWrite() || gradle.gradleUserHomeDir.mkdirs()) {
            gradle.gradleUserHomeDir
        } else {
            File(System.getProperty("java.io.tmpdir") ?: ".")
        }
        val cachedKeystore = File(fallbackDir, "calcfloat-persistent-release.jks")
        if (!cachedKeystore.exists() || !cachedKeystore.readBytes().contentEquals(keystoreBytes)) {
            cachedKeystore.parentFile?.mkdirs()
            cachedKeystore.writeBytes(keystoreBytes)
        }
        cachedKeystore
    }

    signingConfigs {
        create("persistent") {
            storeFile = persistentKeystoreFile
            storePassword = System.getenv("CALCFLOAT_STORE_PASSWORD")
                ?.takeIf { it.isNotBlank() }
                ?: "calcfloat2026"
            keyAlias = System.getenv("CALCFLOAT_KEY_ALIAS")
                ?.takeIf { it.isNotBlank() }
                ?: "calcfloat"
            keyPassword = System.getenv("CALCFLOAT_KEY_PASSWORD")
                ?.takeIf { it.isNotBlank() }
                ?: "calcfloat2026"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("persistent")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        release {
            signingConfig = signingConfigs.getByName("persistent")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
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
            excludes += "DebugProbesKt.bin"
        }
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-service:2.8.7")
    implementation("androidx.savedstate:savedstate-ktx:1.2.1")

    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    testImplementation("junit:junit:4.13.2")
}
