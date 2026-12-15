plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "app.sofakat.launcher"
    // Compiling against a newer SDK is fine and needed by current AndroidX libraries.
    // The app still targets and requires Android 14 (SDK 34), see docs/DECISIONS.md.
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        // Can't change after the first install.
        applicationId = "app.sofakat.launcher"
        minSdk = 34
        targetSdk = 34
        versionCode = 1
        versionName = "0.1"
    }

    buildFeatures {
        compose = true
    }

    buildTypes {
        // Compose is much slower in debug builds. Install the release build on the box.
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            // The debug key for now, so it installs over debug builds. Phase 5 sets up the real key.
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    // Use the files in assets/ directly, so they stay the single source.
    sourceSets["main"].res.directories.add("../assets/app-icon/res")
    sourceSets["main"].res.directories.add(layout.buildDirectory.dir("generated/icon-res").get().asFile.path)
    sourceSets["main"].assets.directories.add("../assets/fonts")
    sourceSets["main"].assets.directories.add("../assets/wallpapers")
    sourceSets["main"].assets.directories.add("../assets/colors")

    androidResources {
        // Leave the wallpaper scripts and the web font out of the APK.
        ignoreAssetsPatterns += listOf("!source", "!*.woff2")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// assets/icons/android holds plain vector files; Android wants them in a drawable/ folder.
val copyIcons = tasks.register<Sync>("copyIcons") {
    from("../assets/icons/android")
    into(layout.buildDirectory.dir("generated/icon-res/drawable"))
}
tasks.named("preBuild") { dependsOn(copyIcons) }

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.activity:activity-compose:1.13.0")
    // Google's Material colour library, ported to plain Kotlin: makes colour schemes from custom wallpapers.
    implementation("com.materialkolor:material-color-utilities:6.1.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20261213") // Android's own org.json is a stub in unit tests
}
