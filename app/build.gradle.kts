plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

val namespaceName = "io.github.vvb2060.ims"
val applicationIdName = "io.github.vvb2060.ims.mod"
val gitVersionCode: Int = providers.exec {
    commandLine(
        "git",
        "rev-list",
        "HEAD",
        "--count"
    )
}.standardOutput.asText.get().trim().toInt()
val gitVersionName: String =
    providers.exec {
        commandLine(
            "git",
            "rev-parse",
            "--short=8",
            "HEAD"
        )
    }.standardOutput.asText.get().trim()
val appVersionName: String = libs.versions.app.version.get()
val githubRepository: String = run {
    val fromEnv = providers.environmentVariable("GITHUB_REPOSITORY").orNull?.trim().orEmpty()
    if (fromEnv.matches(Regex("""[^/\s]+/[^/\s]+"""))) {
        return@run fromEnv
    }
    val remoteUrl = runCatching {
        providers.exec {
            commandLine("git", "remote", "get-url", "origin")
        }.standardOutput.asText.get().trim()
    }.getOrDefault("")
    val match = Regex("""github\.com[:/]([^/\s]+/[^/\s]+?)(?:\.git)?$""").find(remoteUrl)
    match?.groupValues?.getOrNull(1) ?: "VOD-Studio/carrier-ims-for-pixel"
}
val debugApplicationIdSuffix: String =
    providers.gradleProperty("turboims.debugApplicationIdSuffix")
        .orElse(providers.environmentVariable("TURBOIMS_DEBUG_APPLICATION_ID_SUFFIX"))
        .orElse("")
        .get()

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
        optIn.add("androidx.compose.material3.ExperimentalMaterial3Api")
        optIn.add("androidx.compose.material3.ExperimentalMaterial3ExpressiveApi")
    }
}

android {
    namespace = namespaceName
    compileSdk {
        version = release(libs.versions.android.compileSdk.get().toInt())
    }
    defaultConfig {
        applicationId = applicationIdName
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = gitVersionCode
        versionName = appVersionName
        buildConfigField("String", "GITHUB_REPO", "\"$githubRepository\"")
        ndk {
            abiFilters.add("arm64-v8a")
        }
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    signingConfigs {
        create("sign")
    }
    buildTypes {
        debug {
            isMinifyEnabled = false
            isShrinkResources = false
            @Suppress("UnstableApiUsage")
            vcsInfo.include = false
            versionNameSuffix = ".d$gitVersionCode.$gitVersionName"
            if (debugApplicationIdSuffix.isNotBlank()) {
                applicationIdSuffix = debugApplicationIdSuffix
            }
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            @Suppress("UnstableApiUsage")
            vcsInfo.include = false
            proguardFiles("proguard-rules.pro")
            versionNameSuffix = ".r$gitVersionCode.$gitVersionName"
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    buildFeatures {
        buildConfig = true
        compose = true
    }
    lint {
        checkReleaseBuilds = false
    }
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }
    @Suppress("UnstableApiUsage")
    androidResources {
        localeFilters.add("en")
        localeFilters.add("zh-rCN")
    }
}

dependencies {
    compileOnly(project(":stub"))
    implementation(libs.shizuku.provider)
    implementation(libs.shizuku.api)
    implementation(libs.hiddenapibypass)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.splashscreen)
    implementation(libs.lifecycle.viewmodel.ktx)

    testImplementation(kotlin("test"))
    testImplementation(libs.org.json)
}

apply(from = rootProject.file("signing.gradle"))
