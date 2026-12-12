import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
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

// Same-day booking cutoff (24h "HH:mm", device local time). After this, today is not bookable.
// OpenWeather key lives in local.properties (darhub.weather.apiKey), not in source control
val weatherApiKey: String = localProps.getProperty("darhub.weather.apiKey") ?: ""

val sameDayCutoff: String = localProps.getProperty("darhub.booking.sameDayCutoff") ?: "15:00"

// Firebase Cloud Messaging (push notifications). Values come from the Firebase console -> Project settings -> Your apps
// (Android app) and live in local.properties (git-ignored); see docs/PUSH_NOTIFICATIONS.md. Left empty, the app runs
// normally and simply does not register for pushes.
val fcmProjectId: String = localProps.getProperty("darhub.fcm.projectId") ?: ""
val fcmApplicationId: String = localProps.getProperty("darhub.fcm.applicationId") ?: ""   // mobilesdk_app_id, e.g. 1:1234567890:android:abc123
val fcmApiKey: String = localProps.getProperty("darhub.fcm.apiKey") ?: ""
val fcmSenderId: String = localProps.getProperty("darhub.fcm.senderId") ?: ""             // project number

android {
    namespace = "com.darhub.darhubfarmer"

    // FIX: Updated to compile against Android 37 to support modern AndroidX libraries
    compileSdk = 37

    defaultConfig {
        applicationId = "com.darhub.darhubfarmer"
        minSdk = 24

        // FIX: Aligned targetSdk with compileSdk for consistent runtime behaviors
        targetSdk = 37

        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrl\"")
        buildConfigField("String", "SAME_DAY_BOOKING_CUTOFF", "\"$sameDayCutoff\"")
        buildConfigField("String", "WEATHER_API_KEY", "\"$weatherApiKey\"")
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

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)

    implementation("com.github.prolificinteractive:material-calendarview:2.0.1")
    implementation("com.google.android.gms:play-services-location:21.2.0")
    implementation("com.google.code.gson:gson:2.10.1")
    implementation("androidx.print:print:1.0.0")
    implementation("com.github.PhilJay:MPAndroidChart:v3.1.0")

    // Retrofit & Networking
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)

    // Push notifications (FCM)
    implementation(platform("com.google.firebase:firebase-bom:35.1.0"))
    implementation("com.google.firebase:firebase-messaging")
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
