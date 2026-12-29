buildscript {
    repositories {
        google()
        mavenCentral()
    }
    dependencies {
        // Kotlin 2.4.21 + R8 8.10.x (AGP 8.10.1's bundled version) hits an ART
        // VerifyError from register coalescing in DetailScreenKt. A newer R8
        // parses the Kotlin metadata cleanly and avoids the bad optimization;
        // -dontoptimize is not used because it stalls minifyReleaseWithR8.
        classpath("com.android.tools:r8:8.13.25")
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
}
