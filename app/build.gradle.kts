import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

/*
 * Release signing.
 *
 * Locally, credentials live in an ignored `keystore.properties` at the repo
 * root. CI supplies the same values through NOTEY_* environment variables and
 * points NOTEY_STORE_FILE at the decoded temporary keystore, so no secret is
 * ever written into the repository or printed in logs.
 *
 * Note: use forward slashes for `storeFile` (keystore/notey-release.jks).
 * Java properties treat backslashes as escape characters.
 */
val keystoreProperties = Properties().apply {
    val propertiesFile = rootProject.file("keystore.properties")
    if (propertiesFile.isFile) {
        propertiesFile.inputStream().use { load(it) }
    }
}

fun signingValue(environmentName: String, propertyName: String): String? =
    providers.environmentVariable(environmentName).orNull?.takeIf { it.isNotBlank() }
        ?: keystoreProperties.getProperty(propertyName)?.takeIf { it.isNotBlank() }

val releaseStoreFile = signingValue("NOTEY_STORE_FILE", "storeFile")
val releaseStorePassword = signingValue("NOTEY_STORE_PASSWORD", "storePassword")
val releaseKeyAlias = signingValue("NOTEY_KEY_ALIAS", "keyAlias")
val releaseKeyPassword = signingValue("NOTEY_KEY_PASSWORD", "keyPassword")

val missingSigningValues = buildList {
    if (releaseStoreFile == null) add("storeFile")
    if (releaseStorePassword == null) add("storePassword")
    if (releaseKeyAlias == null) add("keyAlias")
    if (releaseKeyPassword == null) add("keyPassword")
}

val releaseSigningConfigured = missingSigningValues.isEmpty()
val releaseStoreFileResolved = releaseStoreFile?.let { rootProject.file(it) }
val releaseSigningError = buildString {
    append("Release signing is not configured. ")
    if (missingSigningValues.isNotEmpty()) {
        append("Missing ${missingSigningValues.joinToString(", ")} in keystore.properties ")
        append("(or the matching NOTEY_* environment variables). ")
    }
    if (releaseStoreFileResolved != null && !releaseStoreFileResolved.isFile) {
        append("The keystore file does not exist at ${releaseStoreFileResolved.absolutePath}. ")
    }
    append("Create keystore.properties from your local keystore before building a release.")
}

android {
    namespace = "com.techvisiondz.notey"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.techvisiondz.notey"
        minSdk = 36
        targetSdk = 37
        versionCode = 8
        versionName = "2.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (releaseSigningConfigured) {
            create("release") {
                storeFile = releaseStoreFileResolved
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }
    buildTypes {
        release {
            if (releaseSigningConfigured) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
    lint {
        abortOnError = true
    }
}

tasks.withType<Test>().configureEach {
    jvmArgs(
        "--add-opens=java.base/java.io=ALL-UNNAMED",
        "--add-opens=java.base/java.lang=ALL-UNNAMED",
        "--add-opens=java.base/java.util=ALL-UNNAMED",
        "--add-opens=java.base/jdk.internal.access=ALL-UNNAMED"
    )
}

/*
 * Release artifacts must never be produced unsigned. Fail before compilation
 * when signing credentials are absent or the keystore cannot be found, and
 * keep debug builds completely independent of release signing.
 */
val releaseSigningBlocker: String? =
    if (releaseSigningConfigured && releaseStoreFileResolved?.isFile == true) {
        null
    } else {
        releaseSigningError
    }

tasks.matching {
    it.name == "preReleaseBuild" ||
        it.name == "packageRelease" ||
        it.name == "bundleRelease"
}.configureEach {
    releaseSigningBlocker?.let { message ->
        doFirst { throw GradleException(message) }
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.compose.material.icons.extended)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.androidx.work.runtime.ktx)

    testImplementation(libs.junit)
    testImplementation(libs.androidx.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.room.testing)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.core.ktx)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)

    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
