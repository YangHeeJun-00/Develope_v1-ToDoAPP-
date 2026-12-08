import java.util.Properties

// AGP 9부터는 Kotlin이 내장되어 있어 kotlin-android 플러그인을 따로 넣지 않습니다.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

// 의견 보내기 받는 주소: 공개 저장소에 올리지 않도록 local.properties의 feedback.email 에서 읽어요.
val feedbackEmail: String = run {
    val props = Properties()
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        val reader = file.reader(Charsets.UTF_8)
        try {
            props.load(reader)
        } finally {
            reader.close()
        }
    }
    props.getProperty("feedback.email", "")
}

android {
    namespace = "com.example.todo"
    compileSdk = 37
    compileSdkMinor = 2   // 최신 Compose/AndroidX 라이브러리가 37.1 이상을 요구

    defaultConfig {
        applicationId = "com.example.todo"
        minSdk = 26          // java.time(LocalDate)을 그대로 쓰기 위해 26 이상
        targetSdk = 36
        versionCode = 5
        versionName = "1.2.1"
        buildConfigField("String", "FEEDBACK_EMAIL", "\"$feedbackEmail\"")
    }

    // 디자인 시안 2종: 서로 다른 앱으로 설치돼서 한 폰에 나란히 깔고 비교할 수 있어요.
    // 시안 A는 기존 앱(com.example.todo)을 그대로 이어받아 데이터가 유지됩니다.
    flavorDimensions += "design"
    productFlavors {
        create("designA") {
            dimension = "design"
            buildConfigField("String", "DESIGN", "\"A\"")
            resValue("string", "app_name", "할 일 A")
        }
        create("designB") {
            dimension = "design"
            applicationIdSuffix = ".b"
            buildConfigField("String", "DESIGN", "\"B\"")
            resValue("string", "app_name", "할 일 B")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true   // BuildConfig.DESIGN, VERSION_NAME 사용
        resValues = true     // 시안별 앱 이름(resValue)
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    debugImplementation(libs.androidx.ui.tooling)

    // Room: 할 일을 휴대폰 안의 SQLite DB에 저장
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
}
