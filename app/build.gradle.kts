import com.android.build.api.variant.VariantOutputConfiguration
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.serialization)
    alias(libs.plugins.ksp)
}

val nativeAudio = providers.gradleProperty("bymusicNativeAudio").map { it == "true" }.orElse(false).get()
val audioEditionSuffix = if (nativeAudio) "_AudioEnhanced" else ""

androidComponents {
    val releaseVariant = selector().withBuildType("release")

    onVariants(releaseVariant) { variant ->
        val mainOutput = variant.outputs.single { it.outputType == VariantOutputConfiguration.OutputType.SINGLE }

        @Suppress("UnstableApiUsage")
        mainOutput.outputFileName = "ByMusic_${mainOutput.versionName.get()}${audioEditionSuffix}.apk"
    }
}

android {
    namespace = "com.sosauce.chocola"
    compileSdk = 37
    if (nativeAudio) {
        ndkVersion = "29.0.14206865"
        sourceSets.getByName("main").assets.srcDir("src/nativeAudio/assets")
        externalNativeBuild {
            cmake {
                path = file("src/main/cpp/CMakeLists.txt")
                version = "3.22.1"
            }
        }
    }

    defaultConfig {
        applicationId = "c2cw.bymusic"
        minSdk = 28
        targetSdk = 37
        buildConfigField("boolean", "NATIVE_AUDIO_ENABLED", nativeAudio.toString())
        if (nativeAudio) {
            externalNativeBuild {
                cmake {
                    arguments += "-DANDROID_STL=c++_shared"
                }
            }
        }
        resourceConfigurations += listOf("zh-rCN")
        versionCode = 48
        versionName = "4.8"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
        ndk {
            //noinspection ChromeOsAbiSupport
            abiFilters += arrayOf("arm64-v8a", "armeabi-v7a")
        }
    }


    signingConfigs {
        create("release") {
            val keystoreFile = System.getenv("KEYSTORE_FILE")
            val keystorePassword = System.getenv("KEYSTORE_PASSWORD")
            val keyAlias = System.getenv("KEY_ALIAS")
            val keyPassword = System.getenv("KEY_PASSWORD")
            if (keystoreFile != null && keystorePassword != null && keyAlias != null && keyPassword != null) {
                storeFile = file(keystoreFile)
                storePassword = keystorePassword
                this.keyAlias = keyAlias
                this.keyPassword = keyPassword
            } else {
                println("App won't be signed!")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            // Only attach the release signing config when the Korea release pipeline
            // (or a local signed build) supplies keystore env vars; CI builds stay unsigned.
            if (System.getenv("KEYSTORE_FILE") != null) {
                signingConfig = signingConfigs.findByName("release")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "debug"
        }
        compileOptions {
            sourceCompatibility = JavaVersion.VERSION_17
            targetCompatibility = JavaVersion.VERSION_17
        }
        kotlin {
            compilerOptions {
                jvmTarget = JvmTarget.JVM_17
            }
        }
        buildFeatures {
            compose = true
            buildConfig = true
            prefab = nativeAudio
        }
        packaging {
            resources {
                excludes += "/META-INF/{AL2.0,LGPL2.1}"
            }
        }
        dependenciesInfo {
            includeInApk = false
            includeInBundle = false
        }
    }
}

dependencies {
    if (nativeAudio) implementation(libs.google.oboe)
    // AndroidX Core
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.emoji2.emojipicker)

    // Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.coui.ui)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.animation.graphics.android)
    implementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.tooling.preview)

    // Navigation
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)

    // Dependency Injection
    implementation(libs.koin.android)
    implementation(libs.koin.androidx.compose)
    implementation(libs.koin.androidx.startup)

    // Media
    implementation(libs.androidx.media3.common)
    implementation(libs.androidx.media3.exoplayer)
    if (nativeAudio) {
        val ffmpegAar = rootProject.layout.buildDirectory.file("native-audio/media3-ffmpeg.aar").get().asFile
        require(ffmpegAar.isFile) { "Run scripts/native-audio/build-ffmpeg.sh before building enhanced audio." }
        implementation(files(ffmpegAar))
    }
    implementation(libs.androidx.media3.session)
    implementation(libs.androidx.media3.transformer)
    implementation(libs.androidx.media3.effect)
    implementation(libs.androidx.media3.datasource.okhttp)
    implementation(libs.taglib)
    implementation(libs.lyrics.core)

    // Data & Persistence
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.room.ktx)
    implementation(libs.kotlinx.serialization.json)

    // Networking for online playback
    implementation(libs.okhttp)
    implementation(libs.androidx.work.runtime)

    // Sandboxed JavaScript engine for user-imported MusicFree-format plugins.
    implementation(libs.quickjs.kt)

    // Widgets
    implementation(libs.androidx.glance)
    implementation(libs.androidx.glance.appwidget)

    // Images & Theming
    implementation(libs.coil.compose)
    // Online cover art (http/https); auto-registered with Coil.
    implementation(libs.coil.network.okhttp)
    implementation(libs.material.kolor)
    implementation(libs.kmpalette.core)

    // UI Components
    implementation(libs.reorderable)
    implementation(libs.sweetselect.compose)
    implementation(libs.squircle.shape)
    implementation(libs.cloudy)
    implementation(libs.sosauce.nekobites)

    testImplementation(libs.junit)
}

// Local JVM unit tests cannot load the Android QuickJS .so; use the desktop JVM artifact
// (same API, ships linux/macos/windows natives) as documented by quickjs-kt.
configurations.matching { it.name.endsWith("UnitTestRuntimeClasspath") }.configureEach {
    resolutionStrategy.dependencySubstitution {
        substitute(module("io.github.dokar3:quickjs-kt-android"))
            .using(module("io.github.dokar3:quickjs-kt-jvm:${libs.versions.quickjsKt.get()}"))
    }
}
