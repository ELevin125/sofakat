plugins {
    id("com.android.application")
}

android {
    namespace = "app.sofakat.launcher"
    compileSdk = 34

    defaultConfig {
        // Can't change after the first install.
        applicationId = "app.sofakat.launcher"
        minSdk = 34
        targetSdk = 34
        versionCode = 1
        versionName = "0.1"
    }

    sourceSets["main"].res.directories.add("../assets/app-icon/res")

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}
