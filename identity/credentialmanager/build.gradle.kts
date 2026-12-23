plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "com.example.identity.credentialmanager"
    compileSdk = libs.versions.compileSdk.get().toInt()
    compileSdkMinor = libs.versions.compileSdkMinor.get().toInt()

    defaultConfig {
        applicationId = "com.example.identity.credentialmanager"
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
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{INDEX.LIST,DEPENDENCIES}"
        }
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.autofill)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime)

    // [START android_identity_credman_dependency]
    implementation(libs.androidx.credentials)
    // [END android_identity_credman_dependency]

    // [START android_identity_gradle_dependencies]
    implementation(libs.androidx.credentials)

    // optional - needed for credentials support from play services, for devices running
    // Android 13 and below.
    implementation(libs.androidx.credentials.play.services.auth)
    // [END android_identity_gradle_dependencies]

    // In your app module's build.gradle:
    implementation(libs.androidx.registry.digitalcredentials.openid)
    implementation(libs.androidx.registry.digitalcredentials.mdoc)
    implementation(libs.androidx.registry.digitalcredentials.sdjwtvc)
    implementation(libs.androidx.registry.provider)
    implementation(libs.androidx.registry.provider.play.services)


    // [START android_identity_siwg_gradle_dependencies]
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.android.identity.googleid)
    // [END android_identity_siwg_gradle_dependencies]

    implementation(libs.androidx.credentials.agesignals)
    implementation(libs.androidx.credentials.providerevents)
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.google.api.services.drive)
    implementation(libs.hilt.android)
    implementation(libs.play.age.signals)
    implementation(libs.play.services.auth)
    implementation(libs.okhttp)
    implementation(libs.kotlin.coroutines.okhttp)
    implementation(libs.androidx.webkit)
    implementation(libs.appcompat)
    implementation(libs.play.services.auth.blockstore)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    androidTestImplementation(libs.androidx.test.backup)
    testImplementation(libs.androidx.test.backup.host)
    testImplementation(libs.androidx.test.core.ktx)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.truth)
}
