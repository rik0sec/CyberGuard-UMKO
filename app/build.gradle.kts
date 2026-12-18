import java.util.Properties
import org.gradle.api.GradleException

plugins {
    alias(libs.plugins.android.application)
}

// ============================================================
// KONFIGURASI API PER ENVIRONMENT
// ============================================================
// Development (default): backend lokal yang saat ini dipakai di Wi-Fi kampus/rumah.
// Production: WAJIB diisi lewat properti Gradle, mis.
//   ./gradlew assembleRelease -PcgReleaseApiBaseUrl=https://api.domain-anda.ac.id/api/v1/
// Build release akan gagal jika properti belum diisi / bukan HTTPS / mengarah ke IP privat.
val localApiBaseUrl = "http://192.168.1.20:8080/api/v1/"

val debugApiBaseUrl: String = providers.gradleProperty("cgDebugApiBaseUrl")
    .orNull?.trim()?.takeIf { it.isNotEmpty() }
    ?: localApiBaseUrl

val releaseApiBaseUrl: String? = providers.gradleProperty("cgReleaseApiBaseUrl")
    .orNull?.trim()?.takeIf { it.isNotEmpty() }

// Keystore release bersifat opsional dan tidak pernah disimpan di repo.
// Buat keystore.properties secara lokal (lihat docs/final-deployment-plan.md).
val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        keystorePropertiesFile.inputStream().use { load(it) }
    }
}

android {
    namespace = "com.rikonugroho.cyberguardumko"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.rikonugroho.cyberguardumko"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        buildConfig = true
    }

    signingConfigs {
        if (keystorePropertiesFile.exists()) {
            create("release") {
                storeFile = rootProject.file(
                    keystoreProperties.getProperty("storeFile") ?: "release-key.jks"
                )
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            // Dapat diganti tanpa mengubah source, mis. ke URL tunnel saat presentasi.
            buildConfigField("String", "API_BASE_URL", "\"$debugApiBaseUrl\"")
        }
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }

            // Placeholder ini tidak bisa lolos ke APK karena verifyReleaseApiConfig
            // akan menghentikan build sebelum kompilasi release.
            buildConfigField(
                "String",
                "API_BASE_URL",
                "\"${releaseApiBaseUrl ?: "https://invalid.invalid/api/v1/"}\""
            )

            if (keystorePropertiesFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

// ============================================================
// PENGAMAN BUILD RELEASE
// ============================================================
// Menolak release yang belum punya domain HTTPS atau masih memakai alamat lokal.
val verifyReleaseApiConfig = tasks.register("verifyReleaseApiConfig") {
    group = "verification"
    description = "Memastikan API_BASE_URL release berupa HTTPS publik."

    inputs.property("apiBaseUrl", releaseApiBaseUrl ?: "")

    doLast {
        val url = inputs.properties["apiBaseUrl"] as String
        if (url.isBlank()) throw GradleException(
                "API production belum ditentukan. Jalankan assembleRelease dengan " +
                    "-PcgReleaseApiBaseUrl=https://domain-anda/api/v1/ ."
            )

        if (!url.startsWith("https://", ignoreCase = true)) {
            throw GradleException(
                "API_BASE_URL release harus diawali https:// (diberikan: $url)."
            )
        }

        val host = url.substringAfter("https://").substringBefore("/").substringBefore(":")
        val privatePattern = Regex(
            "^(localhost|127\\.|10\\.|192\\.168\\.|172\\.(1[6-9]|2[0-9]|3[01])\\.)"
        )
        if (privatePattern.containsMatchIn(host) || host.endsWith(".local")) {
            throw GradleException(
                "API_BASE_URL release tidak boleh memakai alamat lokal/IP privat: $host"
            )
        }

        if (!host.contains(".")) {
            throw GradleException("API_BASE_URL release bukan domain publik: $host")
        }
    }
}

tasks.matching { it.name == "preReleaseBuild" }.configureEach {
    dependsOn(verifyReleaseApiConfig)
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}
