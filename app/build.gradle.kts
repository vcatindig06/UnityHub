import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
}

val localProperties = Properties().apply {
    val propertiesFile = rootProject.file("local.properties")
    if (propertiesFile.exists()) {
        propertiesFile.inputStream().use(::load)
    }
}

// Firebase Android client values are public project/app identifiers. Keep them
// separate from private server credentials and load them from a checked-in,
// four-field config so CI can build without manually copying GitHub secrets.
val supabaseProperties = Properties().apply {
    val propertiesFile = rootProject.file("supabase-config.properties")
    if (propertiesFile.exists()) {
        propertiesFile.inputStream().use(::load)
    }
}

val firebaseProperties = Properties().apply {
    val propertiesFile = rootProject.file("firebase-config.properties")
    if (propertiesFile.exists()) {
        propertiesFile.inputStream().use(::load)
    }
}

fun configurationValue(name: String): String =
    providers.environmentVariable(name).orNull
        ?.takeIf(String::isNotBlank)
        ?: localProperties.getProperty(name).orEmpty().takeIf(String::isNotBlank)
        ?: supabaseProperties.getProperty(name).orEmpty().takeIf(String::isNotBlank)
        ?: firebaseProperties.getProperty(name).orEmpty()

fun String.asBuildConfigString(): String =
    "\"" + replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\r", "\\r")
        .replace("\n", "\\n") + "\""

val supabaseUrl = configurationValue("SUPABASE_URL")
val supabasePublishableKey = configurationValue("SUPABASE_PUBLISHABLE_KEY")

val verifySupabaseClientConfiguration by tasks.registering {
    group = "verification"
    description = "Verifies that the Android app has a public Supabase URL and publishable client key."

    doLast {
        check(supabaseUrl.isNotBlank()) {
            "SUPABASE_URL is missing. Configure supabase-config.properties or the SUPABASE_URL environment variable."
        }
        check(
            supabasePublishableKey.startsWith("sb_publishable_") ||
                supabasePublishableKey.startsWith("eyJ")
        ) {
            "SUPABASE_PUBLISHABLE_KEY is missing or is not a supported publishable/legacy anon key. Never use a Supabase secret key in the Android app."
        }
    }
}

tasks.named("preBuild") {
    dependsOn(verifySupabaseClientConfiguration)
}

val firebaseApiKey = configurationValue("FIREBASE_API_KEY")
val firebaseApplicationId = configurationValue("FIREBASE_APPLICATION_ID")
val firebaseProjectId = configurationValue("FIREBASE_PROJECT_ID")
val firebaseSenderId = configurationValue("FIREBASE_SENDER_ID")
val firebaseConfigurationIsComplete = listOf(
    firebaseApiKey,
    firebaseApplicationId,
    firebaseProjectId,
    firebaseSenderId
).all(String::isNotBlank)

// Keep non-secret build provenance in the APK so testers can identify exactly
// which PR commit and CI run they installed. Local builds remain clearly labeled.
val buildEvent = providers.environmentVariable("UNITYHUB_BUILD_EVENT").orNull.orEmpty()
val buildChannel = when (buildEvent) {
    "pull_request" -> "Pull request test"
    "workflow_dispatch" -> "Manual workflow test"
    "push" -> "Main branch build"
    else -> "Local debug build"
}
val buildRef = providers.environmentVariable("UNITYHUB_SOURCE_REF").orNull
    ?.takeIf(String::isNotBlank) ?: "local"
val buildCommit = (
    providers.environmentVariable("UNITYHUB_SOURCE_SHA").orNull
        ?.takeIf(String::isNotBlank)
        ?: providers.environmentVariable("GITHUB_SHA").orNull
        ?: "local"
    ).take(12)
val buildRunNumber = providers.environmentVariable("UNITYHUB_BUILD_RUN_NUMBER").orNull
    ?.takeIf(String::isNotBlank) ?: "local"
val baseAppVersionCode = 72
val baseAppVersionName = "0.72.0"
val isPullRequestTestBuild = buildEvent == "pull_request"
val testBuildNumber = buildRunNumber.toIntOrNull()?.coerceIn(1, 1_000_000) ?: 1
val effectiveAppVersionCode = if (isPullRequestTestBuild) 100_000 + testBuildNumber else baseAppVersionCode
val effectiveAppVersionName = if (isPullRequestTestBuild) "$baseAppVersionName-test.$testBuildNumber" else baseAppVersionName

val stableUpdateKeystorePath = providers.environmentVariable("UNITYHUB_KEYSTORE_PATH")
    .orNull?.takeIf(String::isNotBlank)
val stableUpdateKeystorePassword = providers.environmentVariable("UNITYHUB_KEYSTORE_PASSWORD")
    .orNull?.takeIf(String::isNotBlank)
val stableUpdateKeyAlias = providers.environmentVariable("UNITYHUB_KEY_ALIAS")
    .orNull?.takeIf(String::isNotBlank)
val stableUpdateKeyPassword = providers.environmentVariable("UNITYHUB_KEY_PASSWORD")
    .orNull?.takeIf(String::isNotBlank)
val stableUpdateSigningConfigured = listOf(
    stableUpdateKeystorePath,
    stableUpdateKeystorePassword,
    stableUpdateKeyAlias,
    stableUpdateKeyPassword
).all { !it.isNullOrBlank() }

android {
    namespace = "com.unityhub.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.unityhub.app"
        minSdk = 26
        targetSdk = 36
        versionCode = effectiveAppVersionCode
        versionName = effectiveAppVersionName

        buildConfigField("String", "SUPABASE_URL", supabaseUrl.asBuildConfigString())
        buildConfigField("String", "SUPABASE_PUBLISHABLE_KEY", supabasePublishableKey.asBuildConfigString())
        buildConfigField("String", "FIREBASE_API_KEY", firebaseApiKey.asBuildConfigString())
        buildConfigField("String", "FIREBASE_APPLICATION_ID", firebaseApplicationId.asBuildConfigString())
        buildConfigField("String", "FIREBASE_PROJECT_ID", firebaseProjectId.asBuildConfigString())
        buildConfigField("String", "FIREBASE_SENDER_ID", firebaseSenderId.asBuildConfigString())
        buildConfigField("String", "BUILD_CHANNEL", buildChannel.asBuildConfigString())
        buildConfigField("String", "BUILD_REF", buildRef.asBuildConfigString())
        buildConfigField("String", "BUILD_COMMIT", buildCommit.asBuildConfigString())
        buildConfigField("String", "BUILD_RUN_NUMBER", buildRunNumber.asBuildConfigString())
        buildConfigField("String", "UPDATE_CHANNEL", (if (isPullRequestTestBuild) "test" else "stable").asBuildConfigString())

        // These resource names are read by FirebaseInitProvider before an Activity or
        // FirebaseMessagingService starts, so notification delivery also works from a
        // cold app process after Firebase has been configured.
        if (firebaseConfigurationIsComplete) {
            resValue("string", "google_app_id", firebaseApplicationId)
            resValue("string", "google_api_key", firebaseApiKey)
            resValue("string", "project_id", firebaseProjectId)
            resValue("string", "gcm_defaultSenderId", firebaseSenderId)
        }
    }

    if (stableUpdateSigningConfigured) {
        signingConfigs {
            create("stableUpdate") {
                storeFile = file(stableUpdateKeystorePath!!)
                storePassword = stableUpdateKeystorePassword!!
                keyAlias = stableUpdateKeyAlias!!
                keyPassword = stableUpdateKeyPassword!!
            }
        }
    }

    buildTypes {
        getByName("debug") {
            // CI uses the same private key for every published in-app update.
            // Without the complete secret set, normal debug signing is retained
            // and the publishing workflow deliberately skips release publication.
            if (stableUpdateSigningConfigured) {
                signingConfig = signingConfigs.getByName("stableUpdate")
            }
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
        resValues = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.work.runtime.ktx)
    annotationProcessor(libs.androidx.room.compiler)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.flinger)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)

    implementation(platform(libs.supabase.bom))
    implementation(libs.supabase.auth)
    implementation(libs.supabase.postgrest)
    implementation(libs.supabase.realtime)
    implementation(libs.supabase.storage)
    implementation(libs.coil.compose)
    implementation(libs.ktor.client.okhttp)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)

    testImplementation(libs.junit)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.androidx.test.runner)

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
