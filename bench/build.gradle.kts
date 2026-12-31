plugins { id("com.android.library"); id("org.jetbrains.kotlin.android"); id("org.jetbrains.kotlin.plugin.compose") }
android { namespace = "org.navgurukul.geometry.bench" }
dependencies {
    api(project(":core")); api(project(":kit"))
    api("junit:junit:4.13.2")
    api("org.robolectric:robolectric:4.14.1")
    api("androidx.test.ext:junit:1.2.1")
    api("androidx.compose.ui:ui-test-junit4:1.11.2")
    api("androidx.activity:activity-compose:1.12.1")
    api("androidx.test:core-ktx:1.6.1")
}
