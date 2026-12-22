import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// The weather screen can run before a Firebase project is configured.
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

val localProperties = Properties().apply {
    rootProject.file("local.properties").takeIf { it.isFile }?.inputStream()?.use { load(it) }
}
val appMetricaKey = localProperties.getProperty("appmetrica.apiKey", "").trim()

android {
    namespace = "com.mobilecampus.weather"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.mobilecampus.weather"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
        buildConfigField("String", "APPMETRICA_API_KEY", "\"" + appMetricaKey.replace("\\", "\\\\").replace("\"", "\\\"") + "\"")
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation(platform("com.google.firebase:firebase-bom:34.0.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("io.appmetrica.analytics:analytics:8.6.0")
}
