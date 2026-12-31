import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Release signing reads keystore.properties (kept out of version control; CI writes it from secrets).
val keyProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

// Every finished topic module joins the app by itself. -PonlyTopics=g01,g02 builds with a few, for a quick look.
val only = (project.findProperty("onlyTopics") as String?)?.split(',')
val topicIds = rootProject.file("topics").listFiles().orEmpty().filter { File(it, "build.gradle.kts").exists() }.map { it.name }.filter { only == null || it in only }.sorted()
val topicList = layout.buildDirectory.dir("generated/topics")
val listTopics by tasks.registering {
    inputs.property("ids", topicIds); outputs.dir(topicList)
    doLast {
        val f = topicList.get().file("AllTopics.kt").asFile; f.parentFile.mkdirs()
        f.writeText("package org.navgurukul.geometry\n\nimport org.navgurukul.geometry.kit.Topic\n\n/** Made by the build from the topics folder. */\nobject AllTopics {\n    val list: List<Topic> = listOf(${topicIds.joinToString { "org.navgurukul.geometry.$it.${it.uppercase()}" }})\n}\n")
    }
}

android {
    sourceSets["main"].kotlin.srcDir(topicList)
    namespace = "org.navgurukul.geometry"
    compileSdk = 36

    defaultConfig {
        applicationId = "org.navgurukul.geometry"
        minSdk = 24
        targetSdk = 36
        // A release passes -PversionCode=<one more than Play has seen>.
        versionCode = (project.findProperty("versionCode") as String?)?.toInt() ?: 1
        versionName = "1.0.2"
    }
    signingConfigs {
        if (keyProps.isNotEmpty()) create("release") {
            storeFile = file(keyProps.getProperty("storeFile"))
            storePassword = keyProps.getProperty("storePassword")
            keyAlias = keyProps.getProperty("keyAlias")
            keyPassword = keyProps.getProperty("keyPassword")
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
    // Robolectric runs the app's screens as plain unit tests, with no emulator (LaunchSmokeTest).
    testOptions {
        unitTests.isReturnDefaultValues = true
        unitTests.isIncludeAndroidResources = true
        unitTests.all { it.maxHeapSize = "1g"; it.systemProperty("shots", layout.buildDirectory.dir("shots").get().asFile.absolutePath); it.systemProperty("robolectric.graphicsMode", "NATIVE")
            if (only != null) it.systemProperty("partial", "yes"); it.testLogging { events("failed"); exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL; showStandardStreams = true } }
    }
}

tasks.matching { it.name.startsWith("compile") && it.name.endsWith("Kotlin") }.configureEach { dependsOn(listTopics) }
tasks.matching { it.name.contains("lint", ignoreCase = true) }.configureEach { dependsOn(listTopics) }

kotlin { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }

dependencies {
    implementation(project(":core"))
    implementation(project(":kit"))
    topicIds.forEach { implementation(project(":topics:$it")) }
    // Children's app (Play Families policy): no ads, analytics, Firebase or Play services libraries.
    // The app asks for no permissions. Releases are checked for both.
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.12.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.10.0")

    testImplementation(project(":bench"))
    testImplementation("androidx.test:core-ktx:1.6.1")
    testImplementation("androidx.test.ext:junit:1.2.1")
}
