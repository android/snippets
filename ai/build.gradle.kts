
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.compose.compiler)
}

android {
    compileSdk = libs.versions.compileSdk.get().toInt()
    compileSdkMinor = libs.versions.compileSdkMinor.get().toInt()
    namespace = "com.example.snippets.ai"

    defaultConfig {
        applicationId = "com.example.snippets.ai"
        minSdk = 26 // This is required by firebase-ai-ondevice, mlkit:genai-prompt, and google-adk
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    kotlin {
        jvmToolchain(17)
    }

    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("debug")
        }

        getByName("release") {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{INDEX.LIST,DEPENDENCIES}"
        }
    }

}

dependencies {
    val composeBom = platform(libs.androidx.compose.bom)
    implementation(composeBom)
    androidTestImplementation(composeBom)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
// [START android_appfunction_dependencies]
    implementation(libs.androidx.appfunctions)
    ksp(libs.androidx.appfunctions.compiler)
// [END android_appfunction_dependencies]
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.foundation.layout)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewModelCompose)

    implementation(libs.hilt.android)
    implementation(libs.androidx.hilt.navigation.compose)
    ksp(libs.hilt.compiler)
    ksp(libs.kotlinx.metadata.jvm)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.ai)
    implementation(libs.firebase.ondevice)
    implementation(libs.guava.android)
    implementation(libs.google.adk.core.android)
    ksp(libs.google.adk.processor)
    implementation(libs.mlkit.genai.prompt)
    // litertlm-android depends on litert-ynnpack, which has the same classes as litert and
    // takes its place. Exclude litert wherever another LiteRT artifact brings it in.
    implementation(libs.litert.ynnpack)
    implementation(libs.litert.gpu) {
        exclude(group = "com.google.ai.edge.litert", module = "litert")
    }
    implementation(libs.litert.support) {
        exclude(group = "com.google.ai.edge.litert", module = "litert")
    }
    compileOnly(libs.play.services.litert)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.litertlm.android)
    ksp(libs.genai.schema.compiler)
    testImplementation(libs.junit)
    testImplementation(kotlin("test"))
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.espresso.core)
    implementation(libs.kotlinx.serialization.json)
}
