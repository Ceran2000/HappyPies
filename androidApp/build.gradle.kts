import com.android.build.api.dsl.ApplicationBuildType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.googleServices)
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}
dependencies {
    implementation(projects.sharedUI)

    implementation(libs.androidx.activity.compose)

    implementation(libs.compose.uiToolingPreview)
    debugImplementation(libs.compose.uiTooling)

    //Firebase
    implementation(project.dependencies.platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.functions)
    implementation(libs.firebase.storage)
    implementation(libs.firebase.messaging)

    implementation(libs.media3.transformer)

    implementation(libs.koin.core)
    implementation(libs.koin.android)
}

android {
    namespace = "pl.ceranka.happypies"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = AppConfig.APPLICATION_ID
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0"
        manifestPlaceholders["passwordChangedPath"] = AppConfig.PASSWORD_CHANGED_PATH
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildFeatures {
        buildConfig = true
    }
    buildTypes {
        getByName("debug") {
            useEnvironment(AppEnvironment.DEV)
        }
        getByName("release") {
            isMinifyEnabled = false
            useEnvironment(AppEnvironment.PROD)
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

fun ApplicationBuildType.useEnvironment(environment: AppEnvironment) {
    manifestPlaceholders["appLinkHost"] = environment.appLinkHost
    manifestPlaceholders["authLinkHost"] = environment.authLinkHost
    buildConfigField("String", "APP_LINK_HOST", "\"${environment.appLinkHost}\"")
    buildConfigField("String", "AUTH_LINK_HOST", "\"${environment.authLinkHost}\"")
    buildConfigField("String", "PASSWORD_RESET_CONTINUE_URL", "\"${environment.passwordResetContinueUrl}\"")
}