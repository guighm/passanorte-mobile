import java.net.URI

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

fun httpsEndpoint(value: String): String {
    val uri = URI.create(value)
    require(uri.scheme == "https" && uri.host != null && uri.userInfo == null &&
        uri.query == null && uri.fragment == null && uri.path.orEmpty() in listOf("", "/")
    ) { "Configure uma origem HTTPS do Kong, sem caminho, credencial ou parâmetros." }
    return "\"$value\""
}

android {
    namespace = "br.edu.uea.passanorte"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "br.edu.uea.passanorte"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

    }

    buildTypes {
        debug {
            val url = providers.gradleProperty("apiBaseUrl").orElse("https://localhost:8443").get()
            buildConfigField("String", "API_BASE_URL", httpsEndpoint(url))
        }
        release {
            val url = providers.gradleProperty("releaseApiBaseUrl").orNull
            buildConfigField("String", "API_BASE_URL", url?.let(::httpsEndpoint) ?: "\"\"")
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

val releaseApiBaseUrl = providers.gradleProperty("releaseApiBaseUrl")

tasks.register("requireReleaseApiBaseUrl") {
    val configured = releaseApiBaseUrl.isPresent
    doLast {
        require(configured) {
            "Informe -PreleaseApiBaseUrl=https://<kong> para gerar a versão release."
        }
    }
}

tasks.matching { it.name == "preReleaseBuild" }.configureEach {
    dependsOn("requireReleaseApiBaseUrl")
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp.logging)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.coil.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}