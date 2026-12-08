package io.github.carlok.intervalclick.ui

/**
 * Everything the About screen says, in one editable place. Links are constants so a rename of the
 * repository is a one-line change instead of a search through layout code.
 */
object AboutInfo {
    const val APP_NAME = "Interval Click"
    const val AUTHOR = "Carlo Perassi"
    const val COPYRIGHT_HOLDER = "Carlo"
    const val TAGLINE = "A loud click every N seconds, for hours, with the screen off."

    const val WEBSITE = "https://carlo.perassi.com"
    const val GITHUB_PROFILE = "https://github.com/carlok"
    const val REPOSITORY = "https://github.com/carlok/interval-click"
    const val ISSUE_TRACKER = "https://github.com/carlok/interval-click/issues"

    const val LICENSE_NAME = "GPL-3.0-or-later"
    const val LICENSE_URL = "https://www.gnu.org/licenses/gpl-3.0.html"

    /**
     * The privacy statement is a fact about the build, not a promise: the app has no INTERNET
     * permission, and CI fails if one appears.
     */
    val PRIVACY_STATEMENT = listOf(
        "This app collects nothing. There is no analytics, no crash reporting, no advertising, " +
            "and no Play Services.",
        "It has no INTERNET permission at all, so it cannot send anything anywhere even if it " +
            "wanted to. The build fails in CI if that permission is ever added.",
        "Settings are stored on this device, in this app's private storage. Nothing else is " +
            "written.",
        "Links on this screen open your browser. The app never loads a web page itself.",
    )

    data class Library(val name: String, val license: String, val url: String)

    val LIBRARIES = listOf(
        Library("Kotlin standard library", "Apache-2.0", "https://kotlinlang.org"),
        Library("AndroidX Core, Activity, Lifecycle", "Apache-2.0", "https://developer.android.com/jetpack/androidx"),
        Library("Jetpack Compose, Material 3", "Apache-2.0", "https://developer.android.com/jetpack/compose"),
        Library("AndroidX DataStore", "Apache-2.0", "https://developer.android.com/jetpack/androidx/releases/datastore"),
    )
}
