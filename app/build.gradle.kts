import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    jacoco
}

// Firma del APK: los datos viven en keystore.properties (raíz del proyecto).
val keystoreProps = Properties().apply {
    val archivo = rootProject.file("keystore.properties")
    if (archivo.exists()) archivo.inputStream().use { load(it) }
}

android {
    namespace = "com.clorocheck.app"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.clorocheck.app"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (keystoreProps.isNotEmpty()) {
            create("release") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            enableUnitTestCoverage = true
        }
        release {
            signingConfigs.findByName("release")?.let { signingConfig = it }
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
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
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.4")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
    implementation("androidx.navigation:navigation-compose:2.9.2")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("com.squareup.retrofit2:retrofit:3.0.0")
    implementation("com.squareup.retrofit2:converter-gson:3.0.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("androidx.compose.animation:animation")
    testImplementation(libs.junit)
    testImplementation("io.mockk:mockk:1.14.12")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}

// ---------------------------------------------------------------------------
// Cobertura (JaCoCo) de la LÓGICA: ViewModels, repositorios, validaciones y modelo.
// Quedan fuera la UI Compose, el tema, la navegación y las clases que dependen de Android
// (SesionStore, BorradorDb, notificaciones), que no se prueban con tests unitarios JVM.
//   ./gradlew :app:jacocoLogicaReport      -> app/build/reports/jacoco/jacocoLogicaReport/html/index.html
//   ./gradlew :app:jacocoLogicaVerificar   -> falla si la cobertura de líneas es < 80 %
// ---------------------------------------------------------------------------
jacoco { toolVersion = "0.8.13" }

val patronesLogica = listOf(
    "**/ui/viewmodel/**",
    "**/data/repository/**",
    "**/validation/**",
    "**/model/**"
)

val clasesLogica = files(
    fileTree(layout.buildDirectory.dir("tmp/kotlin-classes/debug")) { include(patronesLogica) },
    fileTree(layout.buildDirectory.dir("intermediates/built_in_kotlinc/debug")) { include(patronesLogica) },
    fileTree(layout.buildDirectory.dir("intermediates/javac/debug")) { include(patronesLogica) }
)

val datosEjecucion = files(
    fileTree(layout.buildDirectory) {
        include("outputs/unit_test_code_coverage/**/*.exec", "jacoco/*.exec")
    }
)

tasks.register<JacocoReport>("jacocoLogicaReport") {
    group = "verification"
    description = "Reporte de cobertura de la lógica (ViewModel, repository, validation, model)."
    dependsOn("testDebugUnitTest")
    classDirectories.setFrom(clasesLogica)
    sourceDirectories.setFrom(files("src/main/java"))
    executionData.setFrom(datosEjecucion)
    reports {
        html.required.set(true)
        xml.required.set(true)
    }
}

tasks.register<JacocoCoverageVerification>("jacocoLogicaVerificar") {
    group = "verification"
    description = "Falla si la cobertura de líneas de la lógica es menor a 80 %."
    dependsOn("testDebugUnitTest")
    classDirectories.setFrom(clasesLogica)
    sourceDirectories.setFrom(files("src/main/java"))
    executionData.setFrom(datosEjecucion)
    violationRules {
        rule {
            limit {
                counter = "LINE"
                value = "COVEREDRATIO"
                minimum = "0.80".toBigDecimal()
            }
        }
    }
}
