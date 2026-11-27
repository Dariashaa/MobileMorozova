import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

// Чтение настроек Supabase из local.properties
val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) {
        f.inputStream().use { load(it) }
    }
}

fun quoteBuildConfig(value: String): String =
    "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

android {
    namespace = "com.example.mobilemorozova"

    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.mobilemorozova"

        minSdk = 31
        targetSdk = 37

        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner =
            "androidx.test.runner.AndroidJUnitRunner"

        // Настройки Supabase
        buildConfigField(
            "String",
            "SUPABASE_URL",
            quoteBuildConfig(
                localProps.getProperty(
                    "SUPABASE_URL",
                    "https://jkgxlybuwxgnumiyxxiq.supabase.co"
                )
            )
        )

        buildConfigField(
            "String",
            "SUPABASE_PUBLISHABLE_KEY",
            quoteBuildConfig(
                localProps.getProperty(
                    "SUPABASE_PUBLISHABLE_KEY",
                    ""
                )
            )
        )
    }

    buildTypes {
        release {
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
        viewBinding = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)

    implementation("androidx.core:core-splashscreen:1.2.0")
    implementation("androidx.viewpager2:viewpager2:1.1.0")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.room:room-runtime:2.7.2")
    annotationProcessor("androidx.room:room-compiler:2.7.2")

    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-livedata-ktx:2.8.7")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")

    // Supabase BOM — единая версия библиотек
    implementation(platform("io.github.jan-tennert.supabase:bom:3.5.0"))

    // Авторизация пользователей
    implementation("io.github.jan-tennert.supabase:auth-kt")

    // Работа с таблицами PostgreSQL
    implementation("io.github.jan-tennert.supabase:postgrest-kt")

    // Загрузка и хранение фотографий
    implementation("io.github.jan-tennert.supabase:storage-kt")

    // HTTP-клиент для Android
    implementation("io.ktor:ktor-client-android:3.0.3")
}
