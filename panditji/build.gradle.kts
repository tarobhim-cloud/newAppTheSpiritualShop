import groovy.json.JsonSlurper

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
}

@Suppress("UNCHECKED_CAST")
fun readFirebaseResValues(): Map<String, String> {
  val gsFile = rootProject.file("app/google-services.json")
  if (!gsFile.exists()) return emptyMap()
  val json = JsonSlurper().parse(gsFile) as Map<String, Any?>
  val projectInfo = json["project_info"] as? Map<String, Any?> ?: return emptyMap()
  val projectId = projectInfo["project_id"] as? String ?: ""
  val senderId = projectInfo["project_number"] as? String ?: ""
  val storageBucket = projectInfo["storage_bucket"] as? String ?: ""
  val clients = json["client"] as? List<Map<String, Any?>> ?: emptyList()
  val firstClient = clients.firstOrNull() ?: return emptyMap()
  val clientInfo = firstClient["client_info"] as? Map<String, Any?>
  val appId = clientInfo?.get("mobilesdk_app_id") as? String ?: ""
  val apiKeys = firstClient["api_key"] as? List<Map<String, Any?>> ?: emptyList()
  val apiKey = apiKeys.firstOrNull()?.get("current_key") as? String ?: ""
  if (projectId.isBlank() || appId.isBlank() || apiKey.isBlank()) return emptyMap()
  return mapOf(
    "pnd_firebase_project_id" to projectId,
    "pnd_firebase_sender_id" to senderId,
    "pnd_firebase_storage_bucket" to storageBucket,
    "pnd_firebase_app_id" to appId,
    "pnd_firebase_api_key" to apiKey
  )
}

android {
  namespace = "com.thespiritualshop.panditji"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.thespiritualshop.panditji"
    minSdk = 24
    targetSdk = 36
    versionCode = 1
    versionName = "1.0"

    val firebaseRes = readFirebaseResValues()
    resValue("string", "pnd_firebase_project_id", firebaseRes["pnd_firebase_project_id"] ?: "")
    resValue("string", "pnd_firebase_sender_id", firebaseRes["pnd_firebase_sender_id"] ?: "")
    resValue("string", "pnd_firebase_storage_bucket", firebaseRes["pnd_firebase_storage_bucket"] ?: "")
    resValue("string", "pnd_firebase_app_id", firebaseRes["pnd_firebase_app_id"] ?: "")
    resValue("string", "pnd_firebase_api_key", firebaseRes["pnd_firebase_api_key"] ?: "")
  }

  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      signingConfig = signingConfigs.getByName("release")
    }
    debug {
      signingConfig = signingConfigs.getByName("debugConfig")
    }
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }

  buildFeatures {
    compose = true
    buildConfig = true
    resValues = true
  }

  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(platform(libs.firebase.bom))
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.coil.compose)
  implementation(libs.firebase.firestore)
  implementation(libs.firebase.auth)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  debugImplementation(libs.androidx.compose.ui.tooling)
}
