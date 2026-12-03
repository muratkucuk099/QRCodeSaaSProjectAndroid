import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.google.services)
}

val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties()
val hasReleaseKeystore = keystorePropertiesFile.exists()
if (hasReleaseKeystore) {
    keystorePropertiesFile.inputStream().use { keystoreProperties.load(it) }
}
val releaseStoreFile = if (hasReleaseKeystore) {
    rootProject.file(keystoreProperties.getProperty("storeFile"))
} else {
    null
}

android {
    namespace = "murat.com.saasproject"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "murat.com.saasproject"
        // Android 7.0 (API 24) ve üzeri. Play'e ilk yüklemeden sonra bu paket adı değişmez.
        minSdk = 24
        // Play, 31 Ağustos 2026'dan beri yeni uygulama ve güncellemelerde Android 16 ister.
        targetSdk = 36
        // Play her yeni yüklemede versionCode'un artmasını ister. versionName kullanıcının gördüğü sürümdür.
        versionCode = 5
        versionName = "1.0.3"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Yalnızca Türkçe ve İngilizce kaynaklar pakete girer. Eski resourceConfigurations
    // çağrısı AGP 9'da kullanımdan kalktı.
    androidResources {
        localeFilters += listOf("tr", "en")
    }

    // Play, API 35+ hedefleyen paketlerde 16 KB bellek sayfası ister. Native kütüphaneler
    // (CameraX, ML Kit) sıkıştırılmadan hizalanır.
    packaging {
        jniLibs {
            useLegacyPackaging = false
        }
    }

    signingConfigs {
        if (hasReleaseKeystore) {
            create("release") {
                storeFile = releaseStoreFile
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            // Günlük geliştirme derlemesi. R8 kapalı kalır: her değişiklikte
            // shrink çalışmaz, debugger kaynak satırına denk gelir ve derleme kısa sürer.
            // isShrinkResources burada yazılmaz; minify kapalıyken shrink zaten kapalıdır
            // ve açıkça false vermek AGP uyarısı üretir.
            isMinifyEnabled = false
        }
        release {
            // keystore.properties yoksa paket imzasız kalır; Play imzasız bundle kabul etmez.
            if (hasReleaseKeystore) {
                signingConfig = signingConfigs.getByName("release")
            }
            isDebuggable = false

            // Play Console native kilitlenme analizi için. CameraX / ML Kit .so
            // dosyaları pakette olduğu için sembol dosyası ister. SYMBOL_TABLE
            // yeterli; FULL daha büyük üretir.
            ndk {
                debugSymbolLevel = "SYMBOL_TABLE"
            }

            // Minify (kod küçültme). R8 şunları yapar:
            // 1. Erişilmeyen sınıf, metot ve alanı siler (tree shaking). Giriş noktaları
            //    manifestteki Activity/Service ve layout/navigation içindeki android:name'dir.
            // 2. Kalan adları kısaltır (obfuscation). Çökme izleri
            //    app/build/outputs/mapping/release/mapping.txt ile geri çözülür.
            // 3. Metot gövdesini çağrı yerine yazar, sınıfları birleştirir (optimize).
            // Yalnızca mağazaya giden release derlemesinde açılır.
            isMinifyEnabled = true

            // Shrink (kaynak küçültme). Kodun R.layout / R.string / R.drawable ile
            // erişmediği res dosyalarını APK ve AAB'den çıkarır. Minify kapalıyken
            // çalışmaz: hangi kodun kaldığı bilinmeden hangi kaynağın gereksiz olduğu
            // bilinemez. AGP 9 bu ikisini aynı R8 geçişinde değerlendirir; yalnızca
            // ölü kodun tuttuğu kaynaklar da silinir.
            //
            // getIdentifier("...") ile isimden okunan kaynaklar bu analize girmez.
            // Google oturumunun web client id'si böyle okunuyor; res/raw/keep.xml
            // onu pakette tutar. Keep dosyası values/ altında durursa tools özniteliği
            // kaynak birleştirmede düşer.
            isShrinkResources = true

            // AGP 9.2, proguardFiles doluysa varsayılan kuralları kendiliğinden eklemez.
            // proguard-android-optimize.txt Android runtime, Parcelable ve enum için
            // gerekli kuralları içerir ve -dontoptimize taşımaz (eski proguard-android.txt
            // AGP 9'da desteklenmez). proguard-rules.pro yalnızca bu uygulamaya özeldir.
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
        }
    }

    buildFeatures {
        viewBinding = true
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation(platform(libs.firebase.bom))

    // AndroidX + Material (XML UI)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.swiperefreshlayout)
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.androidx.activity.ktx)

    // MVVM
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.livedata.ktx)

    // Navigation
    implementation(libs.androidx.navigation.fragment.ktx)
    implementation(libs.androidx.navigation.ui.ktx)

    // Firebase
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.storage)
    implementation(libs.firebase.messaging)

    // Google Sign-In
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services)
    implementation(libs.googleid)

    // Coroutines
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)

    // Görsel yükleme ve ağ. JSON için Android'in yerleşik org.json'u kullanılıyor:
    // QR yükünde `points` alanının tam sayı olarak serileştirilmesi Swift ile
    // bayt uyumu için zorunlu (bkz. data/model/QrPayload.kt).
    implementation(libs.coil)
    implementation(libs.okhttp)

    // Camera + QR
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.mlkit.barcode)
    implementation(libs.zxing.core)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.arch.core.testing)
    testImplementation(libs.mockk)
    // QR yükü org.json kullanıyor; android.jar stub'ı yerine gerçek uygulamayı test
    // sınıf yoluna ekliyoruz, aksi halde JSONObject boş değer döner.
    testImplementation(libs.json.unit.test)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}
