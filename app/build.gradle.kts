plugins {
    alias(libs.plugins.android.application)
}

val localProperties = java.util.Properties()
val localPropertiesFile = rootProject.file("local.properties")
if (localPropertiesFile.exists()) {
    localProperties.load(localPropertiesFile.inputStream())
}
val geminiApiKey = localProperties.getProperty("gemini.api.key") ?: ""

android {
    namespace = "com.example.dictionaryapp"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.dictionaryapp"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        
        buildConfigField("String", "GEMINI_API_KEY", "\"$geminiApiKey\"")
    }

    buildFeatures {
        buildConfig = true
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

    // 🌐 Retrofit (Networking)
    implementation(libs.retrofit.runtime)
    implementation(libs.retrofit.gson) // JSON Converter

    // 💾 Room (SQLite Abstraction)
    implementation(libs.room.runtime)

    annotationProcessor(libs.room.compiler)

    // 🧠 Lifecycle (ViewModel and LiveData)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.lifecycle.livedata)


    // 🖼️ UI (RecyclerView cho Lịch sử/Kết quả)
    implementation(libs.recyclerview)

    implementation(libs.viewpager2)
    implementation(libs.cardview)
    implementation(libs.legacy.support)
    implementation(libs.androidx.annotation)

    // ✅ BỔ SUNG: Thư viện Gemini SDK
    implementation("com.google.ai.client.generativeai:generativeai:0.8.0")

    // ✅ BỔ SUNG: Thư viện Guava cho ListenableFuture và Futures
    implementation(libs.guava)


}