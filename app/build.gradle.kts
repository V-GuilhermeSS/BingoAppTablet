plugins {
    id("com.android.application")
}

android {
    namespace = "com.vguilhermess.bingoapptablet"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.vguilhermess.bingoapptablet"
        minSdk = 19
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
        multiDexEnabled = true

        // ⚠️ API 19 exige que o desugaring esteja explicitamente habilitado
        // para uso de lambdas / APIs Java 8 em runtime
        multiDexKeepFile = file("multidex-config.txt")
        vectorDrawables.useSupportLibrary = true
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8

        // ⚠️ Necessário em API < 24 para lambdas, interfaces default, etc.
        isCoreLibraryDesugaringEnabled = true
    }

    packaging {
        resources {
            excludes += "META-INF/*"
            // Evita conflito de metadados entre androidx.core e multidex
            excludes += "META-INF/DEPENDENCIES"
            excludes += "META-INF/LICENSE"
            excludes += "META-INF/LICENSE.txt"
            excludes += "META-INF/NOTICE"
            excludes += "META-INF/NOTICE.txt"
        }
    }

    // Garante que o tema AppCompat seja compatível mesmo com libs modernas
    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
}

dependencies {
    // AppCompat 1.3.1 mantém suporte a minSdk 14 — seguro para API 19
    implementation("androidx.appcompat:appcompat:1.3.1")

    // Material 1.4.0 ainda suporta API 19
    implementation("com.google.android.material:material:1.4.0")

    implementation("androidx.constraintlayout:constraintlayout:2.0.4")
    implementation("androidx.multidex:multidex:2.0.1")

    // ⚠️ Biblioteca obrigatória para desugaring de APIs Java 8 em API 19
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:1.1.5")
}