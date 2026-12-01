import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.kover)
}

// Datos de la llave de firma (keystore/keystore.properties). Se incluyen en el repositorio porque la evaluación lo pide.
val propiedadesFirma = Properties().apply {
    val archivo = rootProject.file("keystore/keystore.properties")
    if (archivo.exists()) archivo.inputStream().use { load(it) }
}

// Dirección del computador donde corren los microservicios. 10.0.2.2 es el computador visto desde el emulador.
// Para un celular físico, cambiar probador.host en gradle.properties por la IP del computador en la red wifi.
val hostMicroservicios = (project.findProperty("probador.host") as String?) ?: "10.0.2.2"

android {
    namespace = "cl.duoc.probadorapp"
    compileSdk = 36

    defaultConfig {
        applicationId = "cl.duoc.probadorapp"
        minSdk = 24
        targetSdk = 36
        versionCode = 5
        versionName = "1.1.0"

        buildConfigField("String", "URL_MS_INCIDENCIAS", "\"http://$hostMicroservicios:8081/\"")
        buildConfigField("String", "URL_MS_PERSONAL", "\"http://$hostMicroservicios:8082/\"")
        buildConfigField("String", "URL_FERIADOS", "\"https://date.nager.at/\"")
    }

    signingConfigs {
        create("release") {
            if (propiedadesFirma.isNotEmpty()) {
                storeFile = rootProject.file(propiedadesFirma.getProperty("storeFile"))
                storeType = propiedadesFirma.getProperty("storeType", "JKS")
                storePassword = propiedadesFirma.getProperty("storePassword")
                keyAlias = propiedadesFirma.getProperty("keyAlias")
                keyPassword = propiedadesFirma.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (propiedadesFirma.isNotEmpty()) signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

// Cobertura de las pruebas unitarias: ./gradlew koverHtmlReportDebug
// Se mide la lógica (modelo, reglas, motor, repositorios, red y ViewModel). Se excluyen las pantallas
// de Compose, la navegación, los recursos nativos y Room, que necesitan un dispositivo para probarse.
kover {
    reports {
        filters {
            excludes {
                packages(
                    "cl.duoc.probadorapp.ui.screen",
                    "cl.duoc.probadorapp.ui.components",
                    "cl.duoc.probadorapp.ui.theme",
                    "cl.duoc.probadorapp.navigation",
                    "cl.duoc.probadorapp.nativo",
                    "cl.duoc.probadorapp.data.local",
                )
                classes(
                    "cl.duoc.probadorapp.MainActivity*",
                    "cl.duoc.probadorapp.ProbadorApp",
                    "cl.duoc.probadorapp.Contenedor*",
                    "cl.duoc.probadorapp.BuildConfig",
                    "cl.duoc.probadorapp.data.remote.ClientesRed*",
                    "*ComposableSingletons*",
                )
                annotatedBy("androidx.compose.runtime.Composable")
            }
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material3.window.size)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.coil.compose)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp.logging)
    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.mockk)
    testImplementation(libs.okhttp.mockwebserver)
}
