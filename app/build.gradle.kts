import java.util.Properties
import java.io.File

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

// 고정 서명 키: GitHub 빌드는 Secret으로 만든 키 파일 경로를 TODO_KEYSTORE로 넘겨요.
// PC에서는 local.properties에 signing.keystore=키 파일 경로 를 적으면 같은 키로 서명돼요.
// 둘 다 없으면 안드로이드 기본 디버그 키를 써요 (이 경우 다른 키로 만든 앱 위에는 업데이트되지 않아요).
val fixedKeystore: File? = run {
    val props = Properties()
    val local = rootProject.file("local.properties")
    if (local.exists()) local.reader(Charsets.UTF_8).use { props.load(it) }
    (System.getenv("TODO_KEYSTORE") ?: props.getProperty("signing.keystore"))
        ?.takeIf { it.isNotBlank() }
        ?.let { file(it) }
        ?.takeIf { it.exists() }
}

// 로그인(Firebase): app/google-services.json 에서 필요한 값만 읽어 BuildConfig로 넘겨요.
// google-services 플러그인 없이 앱이 직접 Firebase를 켜요. 파일이 없으면 로그인 메뉴가 "준비 중"으로 보여요.
val firebase: Map<String, String> = run {
    val f = file("google-services.json")
    if (!f.exists()) return@run emptyMap()
    @Suppress("UNCHECKED_CAST")
    val root = groovy.json.JsonSlurper().parse(f) as Map<String, Any?>
    val project = root["project_info"] as Map<String, Any?>
    val clients = root["client"] as List<Map<String, Any?>>
    val client = clients.firstOrNull {
        val info = (it["client_info"] as Map<String, Any?>)["android_client_info"] as Map<String, Any?>
        info["package_name"] == "com.example.todo"
    } ?: clients.first()
    val info = client["client_info"] as Map<String, Any?>
    val keys = client["api_key"] as List<Map<String, Any?>>
    // 웹 클라이언트(type 3) ID: 구글 로그인에 필요해요 (Google 로그인 방법을 켠 뒤 받은 파일에 들어 있어요)
    val oauth = (client["oauth_client"] as? List<Map<String, Any?>>).orEmpty()
    val other = (((client["services"] as? Map<String, Any?>)?.get("appinvite_service") as? Map<String, Any?>)
        ?.get("other_platform_oauth_client") as? List<Map<String, Any?>>).orEmpty()
    val web = (oauth + other).firstOrNull { it["client_type"].toString() == "3" }?.get("client_id")?.toString() ?: ""
    mapOf(
        "API_KEY" to (keys.firstOrNull()?.get("current_key")?.toString() ?: ""),
        "APP_ID" to (info["mobilesdk_app_id"]?.toString() ?: ""),
        "PROJECT_ID" to (project["project_id"]?.toString() ?: ""),
        "WEB_CLIENT_ID" to web,
    )
}

android {
    namespace = "com.example.todo"
    compileSdk = 37
    compileSdkMinor = 2   // 최신 Compose/AndroidX 라이브러리가 37.1 이상을 요구

    defaultConfig {
        applicationId = "com.example.todo"
        minSdk = 26          // java.time(LocalDate)을 그대로 쓰기 위해 26 이상
        targetSdk = 36
        versionCode = 43
        versionName = "0.5.21-T.0.0.11"
        buildConfigField("String", "FEEDBACK_EMAIL", "\"$feedbackEmail\"")
        resValue("string", "app_name", "할 일")
        listOf("API_KEY", "APP_ID", "PROJECT_ID", "WEB_CLIENT_ID").forEach { k ->
            buildConfigField("String", "FIREBASE_$k", "\"${firebase[k] ?: ""}\"")
        }
    }

    signingConfigs {
        if (fixedKeystore != null) {
            create("fixed") {
                storeFile = fixedKeystore
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }

    buildTypes {
        debug {
            signingConfigs.findByName("fixed")?.let { signingConfig = it }
        }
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
        buildConfig = true   // BuildConfig.VERSION_NAME, FEEDBACK_EMAIL 사용
        resValues = true     // 앱 이름(resValue)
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

    // 로그인: Firebase 인증(이메일·구글) + 구글 계정 고르기(Credential Manager)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play)
    implementation(libs.googleid)
}
