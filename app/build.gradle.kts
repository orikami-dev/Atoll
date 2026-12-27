import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    // Aperçus de l'écran rendus sur la machine de compilation (tests seulement, rien dans l'APK).
    id("app.cash.paparazzi")
}

val signingProps = Properties().apply {
    val f = rootProject.file("signing.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "dev.orikami.atoll"
    compileSdk = 35

    defaultConfig {
        applicationId = "dev.orikami.atoll"
        minSdk = 23
        targetSdk = 35
        versionCode = 161
        versionName = "1.6.1"
        resourceConfigurations += listOf("fr", "en")
    }

    signingConfigs {
        create("release") {
            if (signingProps.containsKey("storeFile")) {
                storeFile = rootProject.file(signingProps.getProperty("storeFile"))
                storePassword = signingProps.getProperty("storePassword")
                keyAlias = signingProps.getProperty("keyAlias")
                keyPassword = signingProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            if (signingProps.containsKey("storeFile")) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }
    // Les descriptions de Kotlin pour la réflexion (kotlin-reflect), que l'app n'utilise pas : 11 Ko de l'APK.
    packaging {
        resources.excludes += setOf("**/*.kotlin_builtins", "META-INF/*.version", "META-INF/*.kotlin_module", "kotlin-tooling-metadata.json")
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    // Le vrai org.json pour tester la lecture des réponses météo hors appareil (tests seulement).
    testImplementation("org.json:json:20240303")
}
