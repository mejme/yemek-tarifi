plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

// Sürüm numarası kökteki VERSION dosyasından okunur (1 -> v1, 2 -> v2 ...)
val appVersion = rootProject.file("VERSION").readText().trim().toInt()

android {
    namespace = "com.mejme.yemektarifi"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.mejme.yemektarifi"
        minSdk = 26          // Android 8.0 ve üzeri
        targetSdk = 35
        versionCode = appVersion
        versionName = "v$appVersion"
        // Emülatörde çalışan otomatik testler için
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Sabit imza anahtarı: her yeni sürüm eskisinin ÜZERİNE kurulabilsin diye
    signingConfigs {
        create("kisisel") {
            storeFile = rootProject.file("signing/yemek_tarifi.keystore")
            storePassword = "yemektarifi"
            keyAlias = "yemektarifi"
            keyPassword = "yemektarifi"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("kisisel")
        }
        debug {
            signingConfig = signingConfigs.getByName("kisisel")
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
    // Jetpack Compose (arayüz) - sürümler BOM ile uyumlu tutulur
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")

    // Android temel kütüphaneleri
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.navigation:navigation-compose:2.8.4")

    // Kullanıcı verisi (tikler, favoriler, ayarlar) için kalıcı depolama
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // JSON tarif paketlerini okumak için
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    // İnternetten görsel yükleme (Coil) ve HTTP istekleri (OkHttp)
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    // Otomatik testler (GitHub'da Android emülatöründe çalışır)
    androidTestImplementation(platform("androidx.compose:compose-bom:2024.10.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
