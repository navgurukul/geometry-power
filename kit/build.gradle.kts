plugins { id("com.android.library"); id("org.jetbrains.kotlin.android"); id("org.jetbrains.kotlin.plugin.compose") }
android { namespace = "org.navgurukul.geometry.kit" }
dependencies {
    api(project(":core"))
    api("androidx.compose.foundation:foundation:1.11.2")
    api("androidx.compose.ui:ui:1.11.2")
    api("androidx.compose.animation:animation:1.11.2")
    // :bench builds on this module, so the kit's own tests bring these themselves.
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.test.ext:junit:1.2.1")
    testImplementation("androidx.compose.ui:ui-test-junit4:1.11.2")
    testImplementation("androidx.activity:activity-compose:1.12.1")
    testImplementation("androidx.test:core-ktx:1.6.1")
}
