plugins {
    id("org.jetbrains.kotlin.jvm")
}

kotlin { jvmToolchain(17) }

dependencies {
    testImplementation("junit:junit:4.13.2")
}

tasks.withType<Test>().configureEach {
    systemProperty("topics", rootProject.file("docs/topics.json").absolutePath)
    systemProperty("assets", rootProject.file("app/src/main/assets").absolutePath)
    testLogging { showStandardStreams = true }
    // Simulated learners run on several threads inside one small process.
    maxHeapSize = "768m"
    maxParallelForks = 2
}
