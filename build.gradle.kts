plugins {
    // AGP 9 compiles Kotlin itself, so there's no separate Kotlin plugin.
    id("com.android.application") version "9.5.3" apply false
    // Kotlin version for AGP's built-in Kotlin. The Compose compiler must match it.
    id("org.jetbrains.kotlin.android") version "2.5.0" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.5.0" apply false
}
