plugins {
    id("com.android.application")
}

android {
    namespace = "app.sofakat.probe"
    compileSdk = 34

    defaultConfig {
        applicationId = "app.sofakat.probe"
        minSdk = 34
        targetSdk = 34
        versionCode = 1
        versionName = "0.1"
    }

    // Reuse the real app icon and TV banner instead of copying them.
    sourceSets["main"].res.directories.add("../assets/app-icon/res")

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// No AndroidX: the probe uses plain framework views and services only.
dependencies {
    testImplementation("junit:junit:4.13.2")
}
