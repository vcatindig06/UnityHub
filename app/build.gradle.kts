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
val firebaseProperties = Properties().apply {
    val propertiesFile = rootProject.file("firebase-config.properties")
    if (propertiesFile.exists()) {
        propertiesFile.inputStream().use(::load)
    }
}

fun configurationValue(name: String): String =
    providers.environmentVariable(name).orNull
        ?.trim()
        ?.takeIf(String::isNotBlank)
        ?: localProperties.getProperty(name)
            ?.trim()
            ?.takeIf(String::isNotBlank)
        ?: firebaseProperties.getProperty(name).orEmpty().trim()

fun String.asBuildConfigString(): String =
    "\"" + replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\r", "\\r")
        .replace("\n", "\\n") + "\""

val supabaseUrl = configurationValue("SUPABASE_URL")
val supabasePublishableKey = configurationValue("SUPABASE_PUBLISHABLE_KEY")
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
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        minSdk = 26
        targetSdk = 36
        versionCode = 71
        versionName = "0.71.0"

        buildConfigField("String", "SUPABASE_URL", supabaseUrl.asBuildConfigString())
        buildConfigField("String", "SUPABASE_PUBLISHABLE_KEY", supabasePublishableKey.asBuildConfigString())
        buildConfigField("String", "FIREBASE_API_KEY", firebaseApiKey.asBuildConfigString())
        buildConfigField("String", "FIREBASE_APPLICATION_ID", firebaseApplicationId.asBuildConfigString())
        buildConfigField("String", "FIREBASE_PROJECT_ID", firebaseProjectId.asBuildConfigString())
        buildConfigField("String", "FIREBASE_SENDER_ID", firebaseSenderId.asBuildConfigString())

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

tasks.register("verifySupabaseBuildConfig") {
    group = "verification"
    description = "Verify Supabase values are embedded in the generated debug BuildConfig."

    dependsOn("generateDebugBuildConfig")
    mustRunAfter("clean")

    doLast {
        check(supabaseUrl.isNotBlank()) {
            "SUPABASE_URL is empty after trimming. Check the GitHub Actions secret value."
        }
        check(supabasePublishableKey.startsWith("sb_publishable_")) {
            "SUPABASE_PUBLISHABLE_KEY is empty or is not a Supabase publishable key."
        }

        val projectHost = supabaseUrl
            .removePrefix("https://")
            .substringBefore('/')
        check(supabaseUrl.startsWith("https://") && projectHost.endsWith(".supabase.co")) {
            "SUPABASE_URL is not a valid Supabase project URL."
        }

        val generatedBuildConfig = layout.buildDirectory
            .file("generated/source/buildConfig/debug/com/unityhub/app/BuildConfig.java")
            .get()
            .asFile
        check(generatedBuildConfig.isFile) {
            "The generated Android BuildConfig.java file was not found."
        }

        val generatedSource = generatedBuildConfig.readText()
        check(generatedSource.contains("SUPABASE_URL = ${supabaseUrl.asBuildConfigString()};")) {
            "The Supabase project URL was not embedded in the Android BuildConfig."
        }
        check(generatedSource.contains("SUPABASE_PUBLISHABLE_KEY = ${supabasePublishableKey.asBuildConfigString()};")) {
            "The Supabase publishable key was not embedded in the Android BuildConfig."
        }

        println("Supabase BuildConfig verified for project host: $projectHost")
    }
}

tasks.configureEach {
    if (name == "assembleDebug") {
        dependsOn("verifySupabaseBuildConfig")
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.work.runtime.ktx)
    annotationProcessor(libs.androidx.room.compiler)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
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
