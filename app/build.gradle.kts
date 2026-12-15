plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

import java.util.Properties

// Release signing: environment variables from CI secrets first, then an untracked
// keystore.properties at the repo root for a local release build.
val signingProperties = Properties().apply {
    val propertiesFile = rootProject.file("keystore.properties")
    if (propertiesFile.exists()) propertiesFile.inputStream().use { load(it) }
}

fun signingValue(envName: String, propertyName: String): String? =
    System.getenv(envName) ?: signingProperties.getProperty(propertyName)

val releaseKeystorePath: String? = signingValue("RELEASE_KEYSTORE_PATH", "storeFile")
val releaseStorePassword: String? = signingValue("RELEASE_STORE_PASSWORD", "storePassword")
val releaseKeyAlias: String? = signingValue("RELEASE_KEY_ALIAS", "keyAlias")
val releaseKeyPassword: String? = signingValue("RELEASE_KEY_PASSWORD", "keyPassword")
val hasReleaseSigning: Boolean = releaseKeystorePath != null && releaseStorePassword != null &&
    releaseKeyAlias != null && releaseKeyPassword != null

android {
    namespace = "com.youssef.kora"
    compileSdk = libs.versions.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.youssef.kora"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = 7
        versionName = "1.2.3"
        resourceConfigurations += listOf("ar", "en")
    }

    // Release signing material is never committed. CI passes the keystore path and the passwords in
    // environment variables taken from repository secrets; a local release build can use an
    // untracked keystore.properties at the repo root instead. With neither, the release build is
    // left unsigned.
    signingConfigs {
        create("release") {
            val path = releaseKeystorePath
            val storePw = releaseStorePassword
            val alias = releaseKeyAlias
            val keyPw = releaseKeyPassword
            if (path != null && storePw != null && alias != null && keyPw != null) {
                storeFile = file(path)
                storePassword = storePw
                keyAlias = alias
                keyPassword = keyPw
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            signingConfig = if (hasReleaseSigning) signingConfigs.getByName("release") else null
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        debug {
            applicationIdSuffix = ".debug"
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
        resources.excludes += setOf("/META-INF/{AL2.0,LGPL2.1}", "/META-INF/DEPENDENCIES")
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }

    lint {
        abortOnError = true
        // Lint runs as its own CI job with room to breathe; the release build here does not run it,
        // because lintVital plus the Kotlin compile does not fit in this build machine's memory.
        checkReleaseBuilds = false
        warningsAsErrors = false
        disable += setOf("GradleDependency", "AndroidGradlePluginVersion", "OldTargetApi")
    }
}

dependencies {
    implementation(libs.core.ktx)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.runtime.ktx)
    implementation(libs.lifecycle.viewmodel.compose)

    implementation(platform(libs.compose.bom))
    implementation(libs.ui)
    implementation(libs.ui.graphics)
    implementation(libs.ui.tooling.preview)
    implementation(libs.material3)
    implementation(libs.material.icons.extended)
    debugImplementation(libs.ui.tooling)

    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)

    implementation(libs.okhttp)
    implementation(libs.coroutines.core)
    implementation(libs.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    implementation(libs.media3.exoplayer)
    implementation(libs.media3.exoplayer.hls)
    implementation(libs.media3.ui)

    testImplementation(libs.junit)
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.32.2")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.32.2")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("androidx.test.ext:junit:1.2.1")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    testImplementation(libs.coroutines.core)
}

// The screenshot harness renders the UI; it is not a logic test. It runs in its own CI step against
// the debug variant, where the compose test activity is in the manifest, and stays out of the gate.
tasks.withType<org.gradle.api.tasks.testing.Test>().configureEach {
    if (project.hasProperty("roborazzi.test.record")) {
        // Hand the record flag to the test JVM: the image is written, not compared.
        systemProperty("roborazzi.test.record", "true")
    } else {
        exclude("**/ScreenshotTest*")
    }
}
