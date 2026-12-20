import java.util.Properties

plugins {
    alias(libs.plugins.vocabuilder.android.application)
    alias(libs.plugins.vocabuilder.android.application.compose)
    alias(libs.plugins.vocabuilder.hilt)
}

// Publication requires the runner's key. Local credentials are optional and stay outside Git.
val keystoreProperties = if (providers.gradleProperty("vocabuilder.requireSigning").orNull == "true") {
    fun required(name: String) = requireNotNull(System.getenv(name)?.takeIf { it.isNotBlank() }) {
        "Missing release signing input $name"
    }
    Properties().apply {
        setProperty("storeFile", required("RELEASE_KEYSTORE"))
        setProperty("storePassword", required("RELEASE_KEYSTORE_PASSWORD"))
        setProperty("keyAlias", required("RELEASE_KEY_ALIAS"))
        setProperty(
            "keyPassword",
            System.getenv("RELEASE_KEY_PASSWORD").orEmpty().ifEmpty { getProperty("storePassword") },
        )
    }
} else {
    rootProject.file("keystore.properties").takeIf { it.isFile }?.let { file ->
        Properties().apply { file.inputStream().use(::load) }
    }
}

// The release workflow passes the version from the git tag, e.g. -Pvocabuilder.versionName=1.2.3.
val appVersionName: String = providers.gradleProperty("vocabuilder.versionName").getOrElse("1.5.1")

/** Turns "1.2.3" into 10203, so every release has a higher version code than the one before. */
fun versionCodeOf(versionName: String): Int {
    val parts = versionName.split('.').map { it.toIntOrNull() }
    require(parts.size == 3 && parts.all { it != null && it in 0..99 }) {
        "The version must look like 1.2.3, with each part from 0 to 99, but was \"$versionName\"."
    }
    val (major, minor, patch) = parts.requireNoNulls()
    return major * 10_000 + minor * 100 + patch
}

android {
    namespace = "io.github.abhik9.vocabuilder"

    defaultConfig {
        applicationId = "io.github.abhik9.vocabuilder"
        versionCode = versionCodeOf(appVersionName)
        versionName = appVersionName
        buildConfigField("String", "SOURCE_CODE_URL", "\"https://github.com/abhi-k9/Vocabuilder\"")
    }

    buildFeatures {
        buildConfig = true
    }

    signingConfigs {
        if (keystoreProperties != null) {
            create("release") {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile")).also {
                    require(it.isFile && it.length() > 0) { "Release keystore is missing or empty" }
                }
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword", storePassword)
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Without a release keystore, sign with the debug key so release builds still install.
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(projects.core.common)
    implementation(projects.core.data)
    implementation(projects.core.designsystem)
    implementation(projects.core.diagnostics)
    implementation(projects.core.domain)
    implementation(projects.core.model)
    implementation(projects.core.navigation)
    implementation(projects.core.reminders)
    implementation(projects.core.speech)
    implementation(projects.feature.decks)
    implementation(projects.feature.home)
    implementation(projects.feature.settings)
    implementation(projects.feature.study)
    implementation(projects.feature.words)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material.iconsExtended)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material3.navigationSuite)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtimeCompose)
    implementation(libs.androidx.lifecycle.viewModel.navigation3)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)

    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.robolectric)
}
