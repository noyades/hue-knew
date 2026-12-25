plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.hueknew"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.hueknew"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        val url = providers.gradleProperty("hueknew.questionsUrl").getOrElse("")
        buildConfigField("String", "QUESTIONS_URL", "\"$url\"")
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            it.systemProperty("robolectric.graphicsMode", "NATIVE")
            it.systemProperty("roborazzi.test.record", "true")
            it.systemProperty("shots.dir", layout.buildDirectory.dir("screenshots").get().asFile.path)
            it.maxHeapSize = "2g"
        }
    }
}

dependencies {
    val bom = platform("androidx.compose:compose-bom:2026.03.00")
    implementation(bom)
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.12.4")
    implementation("androidx.work:work-runtime:2.11.1")

    testImplementation(bom)
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.16.1")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.59.0")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.59.0")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
