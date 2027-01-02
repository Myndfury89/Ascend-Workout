import java.io.File
import java.util.Properties

// Backend config (Supabase) is read from a git-ignored secrets.properties at the repo root and
// surfaced via BuildConfig. Absent/empty is a valid state: the app builds and runs fully local-only
// with no backend configured — Community is additive and never required for the core loop.
val secretsProperties =
    Properties().apply {
        val file = rootProject.file("secrets.properties")
        if (file.exists()) file.inputStream().use { load(it) }
    }

fun secretConfigValue(key: String): String = "\"${secretsProperties.getProperty(key).orEmpty()}\""

// Visibility of the existing onboarding "Connect step history" suggestion only.
// Default off for the initial seven-class beta in every variant. This does not
// enable Health Connect integration, permissions, or sync. Pass
// -Phealthconnect.onboardingSuggestion.enabled=true to restore the suggestion
// in a local build. Keep the suggestion code.
fun healthConnectOnboardingSuggestionEnabledField(default: Boolean = false): String {
    val raw =
        (project.findProperty("healthconnect.onboardingSuggestion.enabled") as String?)
            ?.trim()
            ?.lowercase()
    val enabled =
        when (raw) {
            "true", "1", "yes" -> true
            "false", "0", "no" -> false
            else -> default
        }
    return enabled.toString()
}

// Community is excluded from the initial beta (Play internal testing). False for every build type
// unless overridden. Re-enable a variant by setting the default below to true, or pass
// -Pcommunity.enabled=true (debug and release stay independently configurable).
fun communityEnabledField(default: Boolean = false): String {
    val raw = (project.findProperty("community.enabled") as String?)?.trim()?.lowercase()
    val enabled =
        when (raw) {
            "true", "1", "yes" -> true
            "false", "0", "no" -> false
            else -> default
        }
    return enabled.toString()
}

// Upload-key signing for Play release bundles. Values come from the environment first, then from
// Gradle properties of the same names (or the dotted aliases below). Signing is applied only when
// every value is present and the keystore file exists, so local debug builds and CI without
// secrets keep working. Never commit a keystore or any of these values.
fun releaseSigningValue(
    envName: String,
    vararg propertyAliases: String,
): String? {
    val fromEnv = System.getenv(envName)?.trim().orEmpty()
    if (fromEnv.isNotEmpty()) return fromEnv
    for (name in listOf(envName) + propertyAliases) {
        val fromProperty = (project.findProperty(name) as String?)?.trim().orEmpty()
        if (fromProperty.isNotEmpty()) return fromProperty
    }
    return null
}

val releaseKeystorePath =
    releaseSigningValue("ASCEND_UPLOAD_KEYSTORE_PATH", "ascend.upload.keystore.path")
val releaseKeystorePassword =
    releaseSigningValue("ASCEND_UPLOAD_KEYSTORE_PASSWORD", "ascend.upload.keystore.password")
val releaseKeyAlias =
    releaseSigningValue("ASCEND_UPLOAD_KEY_ALIAS", "ascend.upload.key.alias")
val releaseKeyPassword =
    releaseSigningValue("ASCEND_UPLOAD_KEY_PASSWORD", "ascend.upload.key.password")
val releaseKeystoreFile: File? =
    releaseKeystorePath?.let { path ->
        val candidate = File(path)
        if (candidate.isAbsolute) candidate else rootProject.file(path)
    }
val releaseSigningReady =
    releaseKeystoreFile?.isFile == true &&
        !releaseKeystorePassword.isNullOrBlank() &&
        !releaseKeyAlias.isNullOrBlank() &&
        !releaseKeyPassword.isNullOrBlank()

if (!releaseSigningReady &&
    listOf(
        releaseKeystorePath,
        releaseKeystorePassword,
        releaseKeyAlias,
        releaseKeyPassword,
    ).any { !it.isNullOrBlank() }
) {
    logger.warn(
        "Release signing is disabled: set ASCEND_UPLOAD_KEYSTORE_PATH, " +
            "ASCEND_UPLOAD_KEYSTORE_PASSWORD, ASCEND_UPLOAD_KEY_ALIAS, and " +
            "ASCEND_UPLOAD_KEY_PASSWORD together, and point the path at an existing keystore.",
    )
}

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.detekt)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.roborazzi)
}

android {
    namespace = "com.ascend"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.ascend"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables { useSupportLibrary = true }

        // Supabase config (empty when unconfigured — local-only play is unaffected).
        buildConfigField("String", "SUPABASE_URL", secretConfigValue("SUPABASE_URL"))
        buildConfigField("String", "SUPABASE_ANON_KEY", secretConfigValue("SUPABASE_ANON_KEY"))
        // Google Web (server) OAuth client id for the Credential Manager ID-token flow. Empty disables
        // the Google button gracefully; email/password still works.
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", secretConfigValue("GOOGLE_WEB_CLIENT_ID"))
        buildConfigField(
            "boolean",
            "HEALTH_CONNECT_ONBOARDING_SUGGESTION_ENABLED",
            healthConnectOnboardingSuggestionEnabledField(default = false),
        )
        // Community social surfaces (Account sign-in, friends, share settings, backend client).
        // Overridden per build type below; default is off for the beta.
        buildConfigField("boolean", "COMMUNITY_ENABLED", communityEnabledField(default = false))
    }

    signingConfigs {
        if (releaseSigningReady) {
            create("release") {
                storeFile = releaseKeystoreFile
                storePassword = releaseKeystorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            isMinifyEnabled = false
            buildConfigField(
                "boolean",
                "HEALTH_CONNECT_ONBOARDING_SUGGESTION_ENABLED",
                healthConnectOnboardingSuggestionEnabledField(default = false),
            )
            buildConfigField("boolean", "COMMUNITY_ENABLED", communityEnabledField(default = false))
        }
        create("beta") {
            applicationIdSuffix = ".beta"
            versionNameSuffix = "-beta"
            isDebuggable = false
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
            // Keep sideloaded test sessions independent of any configured backend.
            buildConfigField("String", "SUPABASE_URL", "\"\"")
            buildConfigField("String", "SUPABASE_ANON_KEY", "\"\"")
            buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"\"")
            buildConfigField("boolean", "COMMUNITY_ENABLED", "false")
        }
        release {
            isMinifyEnabled = true
            if (releaseSigningReady) {
                signingConfig = signingConfigs.getByName("release")
            }
            buildConfigField("boolean", "COMMUNITY_ENABLED", communityEnabledField(default = false))
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            buildConfigField(
                "boolean",
                "HEALTH_CONNECT_ONBOARDING_SUGGESTION_ENABLED",
                healthConnectOnboardingSuggestionEnabledField(default = false),
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
        unitTests.isIncludeAndroidResources = true
    }

    // Expose the exported Room schemas to Robolectric so MigrationTestHelper can
    // load them from assets (JVM migration tests, no emulator). Scoped to the debug
    // build type so the schema JSONs never ship in the release APK.
    sourceSets {
        getByName("debug") {
            assets.srcDir("$projectDir/schemas")
        }
    }
}

// Room: export schemas so migrations have a versioned baseline from v1.
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
    arg("room.generateKotlin", "true")
}

// Static analysis. Baselines let existing code pass while new violations fail CI.
detekt {
    buildUponDefaultConfig = true
    baseline = file("detekt-baseline.xml")
    parallel = true
}

ktlint {
    android.set(true)
    ignoreFailures.set(false)
}

dependencies {
    // Core
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    // Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)

    // Navigation
    implementation(libs.androidx.navigation.compose)

    // DI
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)

    // Persistence
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)

    // Async + serialization
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    // Supabase (Community backend): identity + shared state only, behind domain gateways.
    implementation(platform(libs.supabase.bom))
    implementation(libs.supabase.auth)
    implementation(libs.supabase.postgrest)
    implementation(libs.ktor.client.okhttp)
    // Google sign-in via Credential Manager (ID-token flow; no client secret in the app).
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.google.identity.googleid)

    // Debug tooling
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    // Unit tests
    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.turbine)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.room.testing)
    testImplementation(libs.robolectric)
    // Screenshot goldens (Roborazzi) — see TESTING.md "Screenshot baselines".
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.junit.rule)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.core.ktx)
    testImplementation(libs.androidx.test.ext.junit)
    // Compose UI tests run on the JVM via Robolectric (no device needed).
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.compose.ui.test.manifest)

    // Instrumented tests
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
}

roborazzi {
    // Goldens are committed next to the unit tests so verify runs in CI against the repo copy.
    outputDir.set(file("src/test/screenshots"))
}

// Fast release-safety gate: debug-only launchers and prototype activities must not appear in the
// merged release manifest, and release BuildConfig.DEBUG must stay false. The companion unit test
// ReleaseSafetyGuardTest covers source-set and navigation reachability without an Android build.
tasks.register<Exec>("checkReleaseSafety") {
    group = "verification"
    description =
        "Fails if debug-only launchers, prototype activities, or a debuggable process leak into release."
    dependsOn("processReleaseManifest", "generateReleaseBuildConfig")
    workingDir = rootProject.projectDir
    commandLine("bash", rootProject.file(".github/scripts/check-release-safety.sh").absolutePath)
}
