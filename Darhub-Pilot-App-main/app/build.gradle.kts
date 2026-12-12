import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

// Backend URL is configured per developer machine in local.properties (git-ignored):
//   darhub.api.baseUrl=http://<YOUR_LAPTOP_IP>:5678/
// Falls back to the Android emulator's alias for the host machine.
val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
val apiBaseUrl: String = (localProps.getProperty("darhub.api.baseUrl") ?: "http://10.0.2.2:5678/")
    .trim()
    .let { if (it.endsWith("/")) it else "$it/" }

// Firebase Cloud Messaging (push notifications). Values come from the Firebase console -> Project settings -> Your apps
// (Android app) and live in local.properties (git-ignored); see docs/PUSH_NOTIFICATIONS.md. Left empty, the app runs
// normally and simply does not register for pushes.
val fcmProjectId: String = localProps.getProperty("darhub.fcm.projectId") ?: ""
val fcmApplicationId: String = localProps.getProperty("darhub.fcm.applicationId") ?: ""   // mobilesdk_app_id, e.g. 1:1234567890:android:abc123
val fcmApiKey: String = localProps.getProperty("darhub.fcm.apiKey") ?: ""
val fcmSenderId: String = localProps.getProperty("darhub.fcm.senderId") ?: ""             // project number

android {
    namespace = "com.darhub.darhubpilot"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.darhub.darhubpilot"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrl\"")
        buildConfigField("String", "FCM_PROJECT_ID", "\"$fcmProjectId\"")
        buildConfigField("String", "FCM_APPLICATION_ID", "\"$fcmApplicationId\"")
        buildConfigField("String", "FCM_API_KEY", "\"$fcmApiKey\"")
        buildConfigField("String", "FCM_SENDER_ID", "\"$fcmSenderId\"")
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
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
}

// A release build must never talk to the backend over plain HTTP (or silently use the emulator fallback).
tasks.configureEach {
    if (name.startsWith("compile") && name.endsWith("ReleaseKotlin")) {
        doFirst {
            check(apiBaseUrl.startsWith("https://")) {
                "Release builds need an HTTPS backend: set darhub.api.baseUrl=https://... in local.properties (current: $apiBaseUrl)"
            }
        }
    }
}

dependencies {

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.legacy.support.v4)
    implementation(libs.androidx.recyclerview)
    implementation(libs.material)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.constraintlayout)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)

    // Coroutines & Lifecycle
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.8.1")
    implementation("androidx.activity:activity-ktx:1.8.0")

    // UI Components (CalendarView)
    implementation("com.github.prolificinteractive:material-calendarview:2.0.1")

    // Networking (To connect the Pilot APIs later)
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")

    // Location 
    implementation("com.google.android.gms:play-services-location:21.0.1")

    // MPAndroidChart for the Dashboard Graph
    implementation("com.github.PhilJay:MPAndroidChart:v3.1.0")

    // Retrofit & Gson (For API calls and JSON parsing)
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")

    // OkHttp Logging (Crucial to see API errors in your Logcat)
    implementation("com.squareup.okhttp3:logging-interceptor:4.11.0")

    implementation("com.github.PhilJay:MPAndroidChart:v3.1.0")

    // Push notifications (FCM)
    implementation(platform("com.google.firebase:firebase-bom:35.1.0"))
    implementation("com.google.firebase:firebase-messaging")
}