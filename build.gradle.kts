plugins {
    id("com.android.application") version "8.10.1" apply false
    id("com.android.library") version "8.10.1" apply false
    id("org.jetbrains.kotlin.android") version "2.5.0" apply false
    id("org.jetbrains.kotlin.jvm") version "2.5.0" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.5.0" apply false
}

// Every Android library here is built the same way, so a topic's own build file is only a namespace.
subprojects {
    // A test that hangs is a failed test. Without this, one endless animation holds everybody's build turn. GitHub's machines are about four times slower.
    tasks.withType<Test>().configureEach { timeout.set(java.time.Duration.ofMinutes(if (System.getenv("CI") == null) 8 else 25)) }
    plugins.withId("com.android.library") {
        extensions.configure<com.android.build.gradle.LibraryExtension> {
            compileSdk = 36
            defaultConfig { minSdk = 24 }
            compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
            buildFeatures { compose = true }
            testOptions { unitTests.isIncludeAndroidResources = true; unitTests.isReturnDefaultValues = true
                unitTests.all { it.maxHeapSize = "1g"; it.systemProperty("shots", layout.buildDirectory.dir("shots").get().asFile.absolutePath)
                    it.outputs.dir(layout.buildDirectory.dir("shots")); it.outputs.cacheIf { false } // missing pictures mean the tests must run again
                    it.systemProperty("robolectric.graphicsMode", "NATIVE"); it.testLogging { events("failed"); exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL; showStandardStreams = true } } }
        }
    }
    plugins.withId("org.jetbrains.kotlin.android") {
        extensions.configure<org.jetbrains.kotlin.gradle.dsl.KotlinAndroidProjectExtension> { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
    }
    if (path.startsWith(":topics:")) afterEvaluate {
        dependencies { "implementation"(project(":core")); "implementation"(project(":kit")); "testImplementation"(project(":bench")) }
    }
}
