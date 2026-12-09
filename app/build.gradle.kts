plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.cp470_project"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.cp470_project"
        minSdk = 23
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            // Code coverage (JaCoCo) reports:
            //   gradlew :app:createDebugUnitTestCoverageReport
            //   gradlew :app:createDebugAndroidTestCoverageReport (needs a device/emulator)
            enableUnitTestCoverage = true
            enableAndroidTestCoverage = true
        }
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    testOptions {
        // Turns off device animations during instrumented tests so Espresso isn't flaky.
        animationsDisabled = true
    }
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    implementation(libs.recyclerview)
    implementation(libs.fragment)   // ReviewDialog is a DialogFragment
    // On-device ingredient recognition (bundled model, works offline)
    implementation(libs.mlkit.image.labeling)
    implementation(libs.mlkit.text.recognition) // reads package labels; model bundled, works offline
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.test.runner)
    androidTestImplementation(libs.test.rules)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.espresso.intents)   // check/stub Intents (camera, share)
    androidTestImplementation(libs.espresso.contrib)   // RecyclerView actions
}