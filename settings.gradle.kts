val snapshotVersion: String? by settings

pluginManagement {
    repositories {
        gradlePluginPortal()
        google()
        mavenCentral()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.PREFER_PROJECT)
    repositories {
        snapshotVersion?.let {
            println("https://androidx.dev/snapshots/builds/$it/artifacts/repository/")
            maven { url = uri("https://androidx.dev/snapshots/builds/$it/artifacts/repository/") }
        }
        maven {
            url = uri("https://jitpack.io")
            content {
                includeGroup("com.github.xgouchet")
            }
        }
        google()
        mavenCentral()
    }
    versionCatalogs {
        create("xrLibs") {
            from(files("xr/libs.versions.toml"))
        }
    }
}
rootProject.name = "snippets"
include(
    ":ai",
    ":ai:litert-play-services",
    ":backgroundwork",
    ":bluetoothle",
    ":connectivity",
    ":compose:recomposehighlighter",
    ":kotlin",
    ":compose:snippets",
    ":datastore",
    ":camera",
    ":watchface",
    ":wear",
    ":wearcompanion",
    ":views",
    ":media",
    ":misc",
    ":security",
    ":identity:credentialmanager",
    ":xr",
    ":watchfacepush:validator",
    ":kmp:androidApp",
    ":kmp:shared",
    ":playbilling",
    ":tv",
    ":contacts",
    ":healthconnect",
    ":cars",
    ":installprompt",
    ":telecom",
    ":room",
    ":performance",
    ":location",
    ":sensors",
    ":preview:wasm",
    ":preview:generator",
    ":ink",
    ":studio"
)
