import java.util.Properties

import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.shuangxu.todo"
    // 与参考项目同批工具链：SoftGlass 0.1.12 编译在 Compose 1.13 / compileSdk 37.1 上
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }
    buildToolsVersion = "37.0.0"

    defaultConfig {
        applicationId = "com.shuangxu.todo"
        minSdk = 26
        targetSdk = 36
        versionCode = 53
        versionName = "v1.4.1-1137"

        vectorDrawables {
            useSupportLibrary = true
        }

        // 更新检测指向的公开仓库：owner/repo，可由 -Pshuangxu.repo=xxx/yyy 覆盖
        val repo = (project.findProperty("shuangxu.repo") as String?) ?: "FQ-1096728/Shuangxu-"
        buildConfigField("String", "UPDATE_REPO", "\"$repo\"")
    }

    // 签名信息不落仓库：从项目根目录的 keystore.properties 读取（该文件已 gitignore）。
    // 公开仓库里没有它也能构建，只是产出的 release APK 未签名，仅供本地验证。
    val keystorePropsFile = rootProject.file("keystore.properties")
    val keystoreProps = Properties().apply {
        if (keystorePropsFile.exists()) keystorePropsFile.inputStream().use { load(it) }
    }
    val hasKeystore = keystoreProps.getProperty("storeFile")?.let { file(it).exists() } == true

    signingConfigs {
        if (hasKeystore) {
            create("release") {
                storeFile = file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // 没有签名配置时留空，AGP 会产出 unsigned APK 而不是报错
            signingConfig = signingConfigs.findByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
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

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.19.0")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.0")

    val composeBom = platform("androidx.compose:compose-bom:2026.12.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("com.google.code.gson:gson:2.11.0")

    // 柔光玻璃渲染引擎：与参考项目 NexioSchedule 同一份库（采样层录制 + RenderEffect 链 + AGSL 着色器）
    implementation("com.github.HaoZai000.SoftGlass:softglass:0.1.12")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
