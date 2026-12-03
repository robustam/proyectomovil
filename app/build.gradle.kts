plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    id("com.google.devtools.ksp")
}

// Dirección del backend. Se puede cambiar sin tocar el código en gradle.properties:
//   api.host=192.168.1.50            (debug: IP del computador si pruebas en un teléfono real)
//   api.hostRelease=api.midominio.cl  (release: servidor publicado con HTTPS)
val apiHostDebug = (findProperty("api.host") as String?)?.trim().takeUnless { it.isNullOrEmpty() } ?: "10.0.2.2"
val apiHostRelease = (findProperty("api.hostRelease") as String?)?.trim().takeUnless { it.isNullOrEmpty() } ?: "api.redpatrimonial.cl"

/** Crea los campos BuildConfig.URL_* para los 5 microservicios. */
fun com.android.build.api.dsl.VariantDimension.urlsBackend(esquema: String, host: String) {
    listOf("USUARIOS" to 8081, "NODOS" to 8082, "EVENTOS" to 8083, "RUTAS" to 8084, "AVISOS" to 8085).forEach { (nombre, puerto) ->
        buildConfigField("String", "URL_$nombre", "\"$esquema://$host:$puerto/\"")
    }
}


android {
    namespace = "com.arzobispado.redpatrimonial"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.arzobispado.redpatrimonial"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Idiomas incluidos en el APK (español por defecto e inglés)
    androidResources {
        localeFilters += listOf("es", "en")
    }

    buildTypes {
        debug {
            // HTTP hacia el computador local (permitido solo en debug, ver src/debug/res/xml/network_security_config.xml)
            urlsBackend("http", apiHostDebug)
        }
        release {
            // Demo: HTTP hacia el backend local (10.0.2.2 = el PC visto desde el emulador)
            urlsBackend("http", apiHostRelease)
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
dependencies {
    // Core y Compose Base
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.0")
    implementation("androidx.activity:activity-compose:1.9.0")
    // AppCompat: cambio de idioma dentro de la app (AppCompatDelegate.setApplicationLocales)
    implementation("androidx.appcompat:appcompat:1.7.0")

    // Compose BOM (Mantiene todas las librerías de Compose sincronizadas)
    implementation(platform("androidx.compose:compose-bom:2024.04.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")

    // Dependencias del Proyecto (Navegación, ViewModel e Íconos)
    implementation("androidx.navigation:navigation-compose:2.8.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.0")
    implementation("androidx.compose.material:material-icons-extended:1.7.0")

    // Conexión con los microservicios (API REST)
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")

    // Base de datos local (Room): favoritos guardados en el teléfono.
    // ksp(...) genera el código de acceso a la base durante la compilación.
    implementation("androidx.room:room-runtime:2.7.2")
    implementation("androidx.room:room-ktx:2.7.2")
    ksp("androidx.room:room-compiler:2.7.2")

    // Código QR: generar (ZXing core) y escanear con la cámara (zxing-android-embedded)
    implementation("com.google.zxing:core:3.5.3")
    implementation("com.journeyapps:zxing-android-embedded:4.3.0")

    // Pruebas y Herramientas de Debug
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
    androidTestImplementation(platform("androidx.compose:compose-bom:2024.04.00"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}