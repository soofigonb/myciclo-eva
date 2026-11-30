plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.android)
    id("kotlin-kapt")
}

android {
    namespace = "cl.myciclo.eva"
    compileSdk = 35

    val gatewayUrl = providers.gradleProperty("EVA_GATEWAY_URL").orNull
        ?.trim()?.takeIf { it.isNotEmpty() }?.trimEnd('/')?.plus("/")

    defaultConfig {
        applicationId = "cl.myciclo.eva"
        minSdk = 29
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    val releaseStore = providers.environmentVariable("EVA_KEYSTORE_FILE").orNull
    val releaseStorePassword = providers.environmentVariable("EVA_KEYSTORE_PASSWORD").orNull
    val releaseKeyAlias = providers.environmentVariable("EVA_KEY_ALIAS").orNull
    val releaseKeyPassword = providers.environmentVariable("EVA_KEY_PASSWORD").orNull
    val releaseSigning = if (releaseStore.isNullOrBlank()) null else {
        require(!gatewayUrl.isNullOrBlank() && gatewayUrl.startsWith("https://")) {
            "Configura EVA_GATEWAY_URL con la URL HTTPS del Gateway antes de firmar."
        }
        require(!releaseStorePassword.isNullOrBlank() && !releaseKeyAlias.isNullOrBlank() &&
            !releaseKeyPassword.isNullOrBlank()) {
            "Completa las variables de firma EVA_KEYSTORE_PASSWORD, EVA_KEY_ALIAS y EVA_KEY_PASSWORD."
        }
        signingConfigs.create("entrega") {
            storeFile = file(releaseStore)
            storePassword = releaseStorePassword
            keyAlias = releaseKeyAlias
            keyPassword = releaseKeyPassword
        }
    }

    buildTypes {
        debug {
            enableUnitTestCoverage = true
            buildConfigField("String", "GATEWAY_URL", "\"${gatewayUrl ?: "http://10.0.2.2:8080/"}\"")
        }
        release {
            isMinifyEnabled = false
            signingConfig = releaseSigning
            require(gatewayUrl == null || gatewayUrl.startsWith("https://")) {
                "EVA_GATEWAY_URL debe usar HTTPS."
            }
            buildConfigField("String", "GATEWAY_URL", "\"${gatewayUrl.orEmpty()}\"")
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
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    // 2. Componentes de UI y Compose
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)

    implementation("androidx.navigation:navigation-compose:2.8.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.4")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.4")

    val roomVersion = "2.7.2"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    kapt("androidx.room:room-compiler:$roomVersion")
    testImplementation(libs.junit)
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
    testImplementation("org.mockito:mockito-core:5.14.2")
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)

    val cameraVersion = "1.4.2"
    implementation("androidx.camera:camera-camera2:$cameraVersion")
    implementation("androidx.camera:camera-lifecycle:$cameraVersion")
    implementation("androidx.camera:camera-view:$cameraVersion")

    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("com.squareup.retrofit2:retrofit:3.0.0")
    implementation("com.squareup.retrofit2:converter-gson:3.0.0")

}
