import com.google.gms.googleservices.GoogleServicesTask
import groovy.json.JsonSlurper
import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
}

val prodFirebaseProject = "trump-576bd"
val prodApplicationId = "com.r2vstudios.trump"
val devFirebaseConfig = file("src/dev/google-services.json")
val prodFirebaseConfig = file("src/prod/google-services.json")
val legacyFirebaseConfig = file("google-services.json")

fun firebaseProjectId(configText: String): String {
    val projectInfo = (JsonSlurper().parseText(configText) as? Map<*, *>)?.get("project_info") as? Map<*, *>
    return projectInfo?.get("project_id") as? String
        ?: throw GradleException("Firebase configuration is missing project_info.project_id.")
}

val devFirebaseProject = providers.fileContents(layout.projectDirectory.file("src/dev/google-services.json"))
    .asText.map(::firebaseProjectId)
val devInviteHost = devFirebaseProject.map { "$it.web.app" }.getOrElse("trump-dev.invalid")

tasks.withType<GoogleServicesTask>().configureEach {
    doFirst {
        val selected = googleServicesJsonFiles.get().firstOrNull { it.isFile }
        val isDev = applicationId.get() == "$prodApplicationId.dev"
        val validLocation = if (isDev) {
            selected == devFirebaseConfig
        } else {
            selected == prodFirebaseConfig || selected == legacyFirebaseConfig
        }
        if (!validLocation) {
            val path = if (isDev) "app/src/dev/google-services.json" else "app/src/prod/google-services.json"
            throw GradleException("Add the Firebase configuration for ${applicationId.get()} at $path.")
        }

        val projectId = firebaseProjectId(checkNotNull(selected).readText())
        val isProdProject = projectId == prodFirebaseProject
        val projectMatchesVariant = if (isDev) !isProdProject else isProdProject
        if (!projectMatchesVariant) {
            throw GradleException("Firebase project $projectId does not match ${applicationId.get()}.")
        }
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

val versionProps = Properties().apply {
    val file = rootProject.file("version.properties")
    if (file.exists()) {
        file.inputStream().use(::load)
    }
}

val versionMajor = (versionProps.getProperty("VERSION_MAJOR") ?: "1").toInt()
val versionMinor = (versionProps.getProperty("VERSION_MINOR") ?: "0").toInt()
val versionPatch = (versionProps.getProperty("VERSION_PATCH") ?: "0").toInt()
val versionBuild = (versionProps.getProperty("VERSION_BUILD") ?: "1").toInt()

val computedVersionCode = (project.findProperty("versionCode") as String?)?.toIntOrNull()
    ?: (versionMajor * 1_000_000 + versionMinor * 10_000 + versionPatch * 100 + versionBuild)
val computedVersionName = (project.findProperty("versionName") as String?)
    ?: "$versionMajor.$versionMinor.$versionPatch"

val keystoreProps = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) {
        file.inputStream().use(::load)
    }
}

val releaseStorePath = System.getenv("TRUMP_KEYSTORE_PATH")
    ?: keystoreProps.getProperty("storeFile")
val releaseStorePassword = System.getenv("TRUMP_KEYSTORE_PASSWORD")
    ?: keystoreProps.getProperty("storePassword")
val releaseKeyAlias = System.getenv("TRUMP_KEY_ALIAS")
    ?: keystoreProps.getProperty("keyAlias")
val releaseKeyPassword = System.getenv("TRUMP_KEY_PASSWORD")
    ?: keystoreProps.getProperty("keyPassword")

val devDebugKeystore = rootProject.file("trump-dev-debug.jks")
val releaseKeystoreFile = releaseStorePath?.takeIf { it.isNotBlank() }?.let { rootProject.file(it) }
val hasReleaseSigning = releaseKeystoreFile?.exists() == true &&
    !releaseStorePassword.isNullOrBlank() &&
    !releaseKeyAlias.isNullOrBlank() &&
    !releaseKeyPassword.isNullOrBlank()

android {
    namespace = "com.r2vstudios.trump"
    compileSdk = 36

    defaultConfig {
        applicationId = prodApplicationId
        minSdk = 28
        targetSdk = 36
        versionCode = computedVersionCode
        versionName = computedVersionName
        buildConfigField("String", "DISPLAY_VERSION_NAME", "\"$computedVersionName\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    flavorDimensions += "environment"
    productFlavors {
        create("dev") {
            dimension = "environment"
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
            manifestPlaceholders["inviteHost"] = devInviteHost
            manifestPlaceholders["inviteScheme"] = "trump52-dev"
            buildConfigField("String", "INVITE_HOST", "\"$devInviteHost\"")
            buildConfigField("String", "INVITE_SCHEME", "\"trump52-dev\"")
        }
        create("prod") {
            dimension = "environment"
            manifestPlaceholders["inviteHost"] = "$prodFirebaseProject.web.app"
            manifestPlaceholders["inviteScheme"] = "trump52"
            buildConfigField("String", "INVITE_HOST", "\"$prodFirebaseProject.web.app\"")
            buildConfigField("String", "INVITE_SCHEME", "\"trump52\"")
        }
    }

    signingConfigs {
        if (devDebugKeystore.isFile) {
            create("devDebug") {
                storeFile = devDebugKeystore
                storePassword = "android"
                keyAlias = "trumpdevdebug"
                keyPassword = "android"
            }
        }
        if (hasReleaseSigning) {
            create("release") {
                storeFile = releaseKeystoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            isDebuggable = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            ndk {
                debugSymbolLevel = "FULL"
            }
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    bundle {
        language {
            enableSplit = true
        }
        density {
            enableSplit = true
        }
        abi {
            enableSplit = true
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

androidComponents {
    onVariants(selector().withFlavor("environment" to "dev").withBuildType("debug")) { variant ->
        android.signingConfigs.findByName("devDebug")?.let { signing ->
            variant.signingConfig?.setConfig(signing)
        }
    }

    beforeVariants(selector().withFlavor("environment" to "dev").withBuildType("release")) {
        it.enable = false
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

gradle.taskGraph.whenReady {
    val runningReleasePackage = allTasks.any { task ->
        task.project == project && task.name in setOf(
            "assembleProdRelease", "bundleProdRelease", "packageProdRelease",
            "packageProdReleaseBundle", "signProdReleaseBundle"
        )
    }
    if (runningReleasePackage && !hasReleaseSigning) {
        throw GradleException(
            "Release signing is not configured. Add keystore.properties (see keystore.properties.template) " +
                "or set TRUMP_KEYSTORE_PATH, TRUMP_KEYSTORE_PASSWORD, TRUMP_KEY_ALIAS, and TRUMP_KEY_PASSWORD."
        )
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.foundation.layout)
    implementation(libs.androidx.compose.animation.graphics)
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.lottie.compose)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth.ktx)
    implementation(libs.firebase.firestore.ktx)
    implementation(libs.firebase.database.ktx)
    implementation(libs.firebase.config.ktx)
    implementation(libs.firebase.messaging.ktx)
    implementation(libs.firebase.crashlytics.ktx)
    implementation(libs.firebase.crashlytics.ndk)
    implementation(libs.firebase.analytics.ktx)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)
    implementation(libs.play.services.games.v2)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)

    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}
