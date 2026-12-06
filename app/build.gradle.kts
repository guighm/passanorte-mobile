import java.net.URI
import groovy.json.JsonSlurper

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

val firebasePush = providers.gradleProperty("firebasePush").map(String::toBoolean).orElse(false).get()
val firebaseResources = if (firebasePush) {
    val config = file("google-services.json")
    require(config.isFile) { "Coloque o google-services.json de homologação em app/." }
    val json = JsonSlurper().parse(config) as Map<*, *>
    val projectInfo = json["project_info"] as Map<*, *>
    val client = (json["client"] as List<*>).map { it as Map<*, *> }.single {
        val info = it["client_info"] as Map<*, *>
        (info["android_client_info"] as Map<*, *>)["package_name"] == "br.edu.uea.passanorte"
    }
    val clientInfo = client["client_info"] as Map<*, *>
    val key = (client["api_key"] as List<*>).first() as Map<*, *>
    mapOf(
        "google_app_id" to checkNotNull(clientInfo["mobilesdk_app_id"]).toString(),
        "gcm_defaultSenderId" to checkNotNull(projectInfo["project_number"]).toString(),
        "project_id" to checkNotNull(projectInfo["project_id"]).toString(),
        "google_api_key" to checkNotNull(key["current_key"]).toString(),
    )
} else emptyMap()

android {
    namespace = "br.edu.uea.passanorte"
    compileSdk {
        version = release(37)
    }

    sourceSets.named("main") {
        kotlin.directories += if (firebasePush) "src/push/java" else "src/noPush/java"
    }

    defaultConfig {
        manifestPlaceholders["firebasePushEnabled"] = firebasePush.toString()
        firebaseResources.forEach { (name, value) -> resValue("string", name, value) }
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
        resValues = firebasePush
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
    implementation("com.google.mlkit:translate:17.0.3")
    if (firebasePush) implementation("com.google.firebase:firebase-messaging:25.0.1")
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