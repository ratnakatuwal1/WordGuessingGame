plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.otaay.wordguessinggame"
    compileSdk {
        version = release(36)
    }

    defaultConfig {
        applicationId = "com.otaay.wordguessinggame"
        minSdk = 23
        targetSdk = 36
        versionCode = 2
        versionName = "1.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)

    implementation("com.google.android.play:app-update:2.1.0")
    implementation("com.google.android.gms:play-services-ads:24.9.0")
    implementation("com.airbnb.android:lottie:6.7.1")
    implementation("androidx.lifecycle:lifecycle-process:2.8.4")
}