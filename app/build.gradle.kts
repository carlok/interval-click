import java.time.LocalDate
import java.time.ZoneOffset

plugins {
    // No `org.jetbrains.kotlin.android` here on purpose: AGP 9 has built-in Kotlin support and
    // applying that plugin is an error. The Compose compiler plugin is still required, and its
    // version is what aligns the Kotlin Gradle plugin that AGP injects.
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Single source for the version, used by the manifest via versionName/versionCode and by the
// About screen via BuildConfig (which needs those strings as compile-time constants).
val appVersionName = "0.1.0"
val appVersionCode = 1

fun git(vararg args: String): String = runCatching {
    providers.exec {
        commandLine("git", *args)
        isIgnoreExitValue = true
    }.standardOutput.asText.get().trim()
}.getOrDefault("").ifEmpty { "unknown" }

// The About screen shows where this build came from. In CI, GITHUB_SHA is authoritative because
// the checkout can be a detached merge commit whose short hash matches nothing a user can find.
val commitHash: String = System.getenv("GITHUB_SHA")?.take(7) ?: git("rev-parse", "--short=7", "HEAD")
val buildDateUtc: String = LocalDate.now(ZoneOffset.UTC).toString()

android {
    namespace = "io.github.carlok.intervalclick"
    // Compose 1.13 (BOM 2026.12.00) requires compiling against API 37.1, and AGP 9.5 supports up to
    // 37.x. targetSdk stays at the stable 37: compiling against a newer API is independent of the
    // runtime behaviour level the app opts into.
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "io.github.carlok.intervalclick"
        minSdk = 26
        targetSdk = 37
        versionCode = appVersionCode
        versionName = appVersionName

        buildConfigField("String", "COMMIT_HASH", "\"$commitHash\"")
        buildConfigField("String", "BUILD_DATE", "\"$buildDateUtc\"")
    }

    buildTypes {
        release {
            // R8 with resource shrinking: no debug code paths, no unused resources, no
            // reflection into Compose or Room — obfuscation is not enabled because it costs
            // nothing and stack traces stay readable.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    lint {
        abortOnError = true
        warningsAsErrors = false
        // Pinned dependencies are a deliberate choice (see the version catalog header); the
        // "newer version available" advisory is noise in CI, and Dependabot opens the PRs.
        disable += setOf("GradleDependency", "AndroidGradlePluginVersion", "NewerVersionAvailable")
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }

    packaging {
        resources {
            excludes += setOf("/META-INF/{AL2.0,LGPL2.1}")
        }
    }
}

// Kotlin's jvmTarget follows compileOptions.targetCompatibility under built-in Kotlin, so it is
// set once, above, rather than twice.

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.datastore.preferences)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)

    testImplementation(libs.junit)
}
