/*
 * Copyright 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

kotlin {
    jvmToolchain(17)
}

android {
    namespace = "com.example.camera.snippets"
    compileSdk = libs.versions.compileSdk.get().toInt()
    compileSdkMinor = libs.versions.compileSdkMinor.get().toInt()

    defaultConfig {
        applicationId = "com.example.camera.snippets"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0"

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
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime)

    implementation(libs.androidx.fragment.ktx)
    implementation(libs.google.android.material)
    implementation(libs.kotlinx.coroutines.android)

    // CameraX dependencies
    implementation(libs.androidx.camera.latest.camera2)
    implementation(libs.androidx.camera.latest.compose)
    implementation(libs.androidx.camera.latest.core)
    implementation(libs.androidx.camera.latest.effects)
    implementation(libs.androidx.camera.latest.extensions)
    implementation(libs.androidx.camera.latest.lifecycle)
    implementation(libs.androidx.camera.latest.mlkit.vision)
    implementation(libs.androidx.camera.latest.video)
    implementation(libs.androidx.camera.latest.view)
    implementation(libs.androidx.camera.latest.viewfinder.compose)
    implementation(libs.androidx.concurrent.futures.ktx)
    implementation(libs.androidx.media3.effect)
    implementation(libs.androidx.window)
    implementation(libs.kotlinx.coroutines.guava)
    implementation(libs.mlkit.barcode.scanning)
    implementation(libs.mlkit.face.detection)
    implementation(libs.mockito.kotlin)
    implementation(libs.play.services.wearable)

    // Google Low Light Boost dependencies
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.play.services.camera.low.light.boost)

    testImplementation(libs.junit)
    testImplementation(libs.truth)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.espresso.core)
    androidTestImplementation(libs.androidx.test.ext.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
