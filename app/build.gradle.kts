import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

fun readEnv(name: String): String {
    val file = rootProject.file(".env")
    if (file.exists()) {
        file.readLines().forEach { raw ->
            val line = raw.trim()
            if (line.isNotEmpty() && !line.startsWith("#") && line.contains("=")) {
                val key = line.substringBefore("=").trim()
                val value = line.substringAfter("=").trim()
                    .removeSurrounding("\"")
                    .removeSurrounding("'")
                if (key == name) return value
            }
        }
    }
    return System.getenv(name) ?: ""
}

fun config(name: String, fallback: String = ""): String {
    val value = readEnv(name).ifBlank { fallback }
    return "\"${value.replace("\\", "\\\\").replace("\"", "\\\"")}\""
}

android {
    namespace = "com.camiguinmarket.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.camiguinmarket.app"
        minSdk = 29
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables { useSupportLibrary = true }

        // Public client configuration only. Secret keys must never be put in the APK.
        buildConfigField("String", "APPWRITE_ENDPOINT", config("APPWRITE_ENDPOINT", "https://sgp.cloud.appwrite.io/v1"))
        buildConfigField("String", "APPWRITE_PROJECT_ID", config("APPWRITE_PROJECT_ID", "6b0ac5eb00105ad0844a"))
        buildConfigField("String", "APPWRITE_DATABASE_ID", config("APPWRITE_DATABASE_ID", "camiguin_market_db"))
        buildConfigField("String", "CLOUDINARY_CLOUD_NAME", config("CLOUDINARY_CLOUD_NAME", "ubezsbu4"))
        buildConfigField("String", "CLOUDINARY_UPLOAD_PRESET", config("CLOUDINARY_UPLOAD_PRESET", ""))
        buildConfigField("String", "ONESIGNAL_APP_ID", config("ONESIGNAL_APP_ID", ""))
        buildConfigField("String", "R2_PUBLIC_BASE_URL", config("R2_PUBLIC_BASE_URL", ""))
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
        }
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources.excludes += setOf(
            "/META-INF/{AL2.0,LGPL2.1}",
            "META-INF/DEPENDENCIES",
            "META-INF/LICENSE*",
            "META-INF/NOTICE*"
        )
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2025.04.01")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.navigation:navigation-compose:2.8.9")
    implementation("androidx.datastore:datastore-preferences:1.1.3")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("io.coil-kt.coil3:coil-compose:3.3.0")
    implementation("io.coil-kt.coil3:coil-network-okhttp:3.3.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    implementation("io.appwrite:sdk-for-android:31.0.1")
    implementation("com.onesignal:OneSignal:5.1.12")
    implementation("org.osmdroid:osmdroid-android:6.1.20")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation(composeBom)
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
