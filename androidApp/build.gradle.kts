import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.googleServices)
    alias(libs.plugins.ktlint)
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}

ktlint {
    version.set(libs.versions.ktlint.get())
}

dependencies {
    implementation(project(":sharedLogic"))

    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.navigation.compose)
    // 다른 화면에서 돌아올 때 목록을 다시 불러오는 LifecycleResumeEffect
    implementation(libs.androidx.lifecycle.runtimeCompose)

    implementation(libs.koin.android)
    // 화면에서 koinViewModel()로 ViewModel을 받는 연결
    implementation(libs.koin.androidxCompose)

    // 03-06 QR 시트에서 열람 링크를 QR 그림으로 바꿈
    implementation(libs.zxing.core)

    // 약봉투 촬영 화면의 카메라 화면과 촬영
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.compose)

    // 01-01 카카오 로그인
    implementation(libs.kakao.user)

    // 01-01 Google 로그인
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.playServicesAuth)
    implementation(libs.googleid)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)

    implementation(libs.androidx.compose.uiToolingPreview)
    debugImplementation(libs.androidx.compose.uiTooling)

    testImplementation(libs.kotlin.testJunit)
    // ViewModel 테스트에서 viewModelScope의 Main 디스패처를 테스트용으로 바꿈
    testImplementation(libs.kotlinx.coroutines.test)
}

// debug 앱의 저장소 선택, 루트 local.properties(커밋 제외)에 itdam.useMock=false를 적으면 서버 저장소 사용
// 적지 않으면 mock 저장소, release는 항상 서버 저장소
val useMockPropertyKey = "itdam.useMock"
val debugUseMock: Boolean =
    Properties()
        .apply {
            val localPropsFile = rootProject.file("local.properties")
            if (localPropsFile.exists()) localPropsFile.inputStream().use { stream -> load(stream) }
        }.getProperty(useMockPropertyKey)
        ?.let { value ->
            value.trim().toBooleanStrictOrNull() ?: error("$useMockPropertyKey 값은 true 또는 false만 가능: $value")
        } ?: true

android {
    namespace = "com.itdam.app"
    compileSdk =
        libs.versions.android.compileSdk
            .get()
            .toInt()

    defaultConfig {
        applicationId = "com.itdam.app"
        minSdk =
            libs.versions.android.minSdk
                .get()
                .toInt()
        targetSdk =
            libs.versions.android.targetSdk
                .get()
                .toInt()
        versionCode = 1
        versionName = "1.0"

        // 배포 서버 주소, debug·release 공통이고 경로 앞에 /v1을 붙이지 않음
        buildConfigField("String", "BASE_URL", "\"https://itdam-server.vercel.app/\"")
    }
    signingConfigs {
        create("release") {
            // 서명 정보는 저장소 밖 키 파일 + 루트 keystore.properties(커밋 제외)에서 읽음
            val props = Properties()
            val propsFile = rootProject.file("keystore.properties")
            if (propsFile.exists()) {
                propsFile.inputStream().use { stream -> props.load(stream) }
                storeFile = file(props.getProperty("storeFile"))
                storePassword = props.getProperty("storePassword")
                keyAlias = props.getProperty("keyAlias")
                keyPassword = props.getProperty("keyPassword")
            }
        }
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        debug {
            // debug 앱을 별도 앱(com.itdam.app.debug)으로 설치해 release 앱과 나란히 사용
            applicationIdSuffix = ".debug"
            buildConfigField("boolean", "USE_MOCK", debugUseMock.toString())
        }
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
            buildConfigField("boolean", "USE_MOCK", "false")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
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
