plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.zemer.cipher"
    compileSdk { version = release(37) { minorApiLevel = 2 } }

    defaultConfig {
        minSdk = 24
        consumerProguardFiles("consumer-rules.pro")
    }
}

kotlin {
    jvmToolchain(libs.versions.jvm.get().toInt())
}

tasks.withType<dev.detekt.gradle.Detekt>().configureEach {
    enabled = false
}

dependencies {
    implementation(libs.kotlin.coroutines)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.1")
    implementation("com.squareup.okio:okio:3.18.2")
    implementation("androidx.collection:collection-ktx:1.7.0")
    implementation(libs.core.ktx)
    implementation("com.jakewharton.timber:timber:5.0.1")
}
