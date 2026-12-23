buildscript {
    dependencies {
        // AGP bundles an older Kotlin; miuix needs the version it was built with.
        classpath(libs.kotlin.gradle.plugin)
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
}
