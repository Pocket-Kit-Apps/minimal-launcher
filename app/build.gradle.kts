plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "io.github.pocketkitapps.minimal"
    compileSdk = 35

    defaultConfig {
        applicationId = "io.github.pocketkitapps.minimal"
        minSdk = 29
        targetSdk = 35
        versionCode = 2
        versionName = "1.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            val storePath = System.getenv("MINIMAL_KEYSTORE") ?: "minimal-release.jks"
            val store = rootProject.file(storePath)
            if (store.exists()) {
                storeFile = store
                storePassword = System.getenv("MINIMAL_KEYSTORE_PASSWORD") ?: "minimal-release"
                keyAlias = System.getenv("MINIMAL_KEY_ALIAS") ?: "minimal"
                keyPassword = System.getenv("MINIMAL_KEY_PASSWORD") ?: "minimal-release"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
        debug {
            applicationIdSuffix = ""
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
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.swiperefreshlayout:swiperefreshlayout:1.1.0")
    implementation("androidx.activity:activity-ktx:1.9.3")

    testImplementation("junit:junit:4.13.2")
}
