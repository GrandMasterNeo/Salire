buildscript {
    dependencies {
        classpath("com.android.tools.build:gradle:9.3.1")
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.ktlint)
    alias(libs.plugins.ksp)
    alias(libs.plugins.benchmark) apply false
}

allprojects {
    repositories {
        mavenCentral()
        google()
    }
}
