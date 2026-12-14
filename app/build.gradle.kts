plugins {
    id("com.android.application")
}

android {
    namespace = "com.callspamblocker.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.callspamblocker.app"
        minSdk = 29
        targetSdk = 36
        versionCode = 2
        versionName = "0.1.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    val localKey = providers.environmentVariable("BLOCKER_KEYSTORE").orNull
    if (localKey != null) {
        signingConfigs {
            create("localRelease") {
                storeFile = file(localKey)
                storePassword = providers.environmentVariable("BLOCKER_STORE_PASSWORD").get()
                keyAlias = "local-app"
                keyPassword = providers.environmentVariable("BLOCKER_KEY_PASSWORD").get()
            }
        }
    }

    buildTypes {
        release {
            if (localKey != null) signingConfig = signingConfigs.getByName("localRelease")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    lint {
        abortOnError = true
        checkReleaseBuilds = true
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
}
