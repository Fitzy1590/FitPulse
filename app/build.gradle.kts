import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.fitzy.fitpulse"
    compileSdk { version = release(37) { minorApiLevel = 1 } }
    defaultConfig {
        applicationId = "com.fitzy.fitpulse"
        minSdk = 28
        targetSdk = 37
        versionCode = 15
        versionName = "0.7.0"
    }
    // The key and passwords live outside the repository: -PreleaseSigning=/path/to/release.properties
    (project.findProperty("releaseSigning") as String?)?.let { path ->
        val file = file(path)
        val keys = Properties().apply { file.inputStream().use(::load) }
        val release = signingConfigs.create("release") {
            storeFile = file.parentFile.resolve(keys.getProperty("storeFile"))
            storePassword = keys.getProperty("storePassword")
            keyAlias = keys.getProperty("keyAlias")
            keyPassword = keys.getProperty("keyPassword")
        }
        buildTypes.getByName("release").signingConfig = release
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
        // ./gradlew testDebugUnitTest -Pscreenshots writes PNGs to app/build/screenshots.
        unitTests.all { it.systemProperty("roborazzi.test.record", project.hasProperty("screenshots").toString()) }
    }
}

ksp { arg("room.schemaLocation", "$projectDir/schemas") }

dependencies {
    implementation(project(":domain"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.compose.ui)
    implementation(libs.core.ktx)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.compose)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.coroutines.android)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.work)
    implementation(libs.camera.camera2)
    implementation(libs.camera.lifecycle)
    implementation(libs.camera.view)
    implementation(libs.health)
    implementation(libs.glance)
    implementation(libs.datastore)
    implementation(libs.genai.prompt)
    implementation(libs.code.scanner)
    implementation(libs.haze)
    implementation(libs.haze.blur)

    testImplementation(libs.junit)
    testImplementation(libs.work.testing)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.test)
    debugImplementation(platform(libs.compose.bom))
    debugImplementation(libs.compose.test.manifest)
}
