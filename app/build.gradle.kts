plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.example.mtkrender"
    compileSdk = 35

    // На GitHub Actions берём NDK, который реально установлен на раннере (локально переменной нет — используется значение по умолчанию).
    listOf("ANDROID_NDK_LATEST_HOME", "ANDROID_NDK_HOME", "ANDROID_NDK_ROOT", "ANDROID_NDK")
        .mapNotNull { System.getenv(it) }
        .map { java.io.File(it).name }
        .firstOrNull { Regex("""\d+\.\d+\.\d+""").matches(it) }
        ?.let { ndkVersion = it }

    defaultConfig {
        applicationId = "com.example.mtkrender"
        minSdk = 31          // PerformanceHintManager (ADPF) появился в API 31
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        ndk { abiFilters += "arm64-v8a" }

        externalNativeBuild {
            cmake {
                cppFlags += listOf("-std=c++17")
                arguments += listOf("-DANDROID_STL=c++_shared", "-DANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES=ON")
            }
        }
    }

    buildTypes {
        debug { isJniDebuggable = false }
        release {
            isMinifyEnabled = false
            ndk { debugSymbolLevel = "SYMBOL_TABLE" }
            // Подпись debug-ключом, чтобы release APK сразу ставился на устройство.
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
