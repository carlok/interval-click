// Top-level build file. Plugins are applied in :app only; declaring them here with `apply false`
// keeps their versions in one place (the version catalog) so the two cannot drift.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
}
