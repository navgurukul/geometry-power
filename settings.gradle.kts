pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "GeometryPower"
// core: the maths engine, everything the app believes about a learner, the log and the trainer. Plain Kotlin.
// kit: the look, drawn maths, keypad, sound, and the contract every topic follows. bench: test tools that open and photograph topics.
// topics/tNN: one module per sub-topic, each with its own interactions and game. app: the screens around them.
include(":core", ":kit", ":bench", ":app")
file("topics").listFiles()?.filter { File(it, "build.gradle.kts").exists() }?.sorted()?.forEach {
    include(":topics:${it.name}"); project(":topics:${it.name}").projectDir = it
}

// Fonts. The app's text font, Synonym, may not be passed on, so it is not in this repository: tools/get_fonts.sh gets
// it from Fontshare into fonts/brand (git ignores it). Without it the build uses Fira Sans (fonts/open, SIL OFL).
// The copies below are made before every build. A release passes -PrequireBrandFonts=true, and stops without Synonym.
run {
    val fonts = mapOf("medium" to "Medium", "semibold" to "SemiBold", "bold" to "Bold")
    val brand = fonts.keys.associateWith { file("fonts/brand/synonym_$it.otf") }
    val haveBrand = brand.values.all { it.isFile }
    if (!haveBrand && providers.gradleProperty("requireBrandFonts").orNull == "true")
        throw GradleException("Synonym is missing: run bash tools/get_fonts.sh, then build again.")
    for ((w, open) in fonts) {
        val from = if (haveBrand) brand.getValue(w) else file("fonts/open/FiraSans-$open.ttf")
        val to = file("kit/src/main/res/font/synonym_$w.otf")
        if (!to.isFile || !to.readBytes().contentEquals(from.readBytes())) from.copyTo(to, overwrite = true)
    }
}
