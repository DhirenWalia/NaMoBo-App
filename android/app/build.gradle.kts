import com.android.build.api.artifact.SingleArtifact
import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

val firebaseConfigExists = file("google-services.json").exists()

android {
  namespace = "com.example"
  compileSdk { version = release(37) { minorApiLevel = 0 } }

  defaultConfig {
    applicationId = "com.aistudio.namobo.kptxwz"
    minSdk = 26
    targetSdk = 37
    versionCode = 1
    versionName = "0.1.0-pilot"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    buildConfigField("boolean", "FIREBASE_ENABLED", firebaseConfigExists.toString())
    buildConfigField("boolean", "REVIEWED_ONLY", "false")
    // The Convex "HTTP actions" address. Set it with -PconvexSiteUrl=https://... While empty, linking shows as coming soon.
    val convexSiteUrl = providers.gradleProperty("convexSiteUrl").getOrElse("")
    buildConfigField("String", "CONVEX_SITE_URL", "\"$convexSiteUrl\"")
  }

  // Do not remove or modify these signingConfigs. They are necessary for building, installing,
  // and updating Android apps in AI Studio.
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
      buildConfigField("boolean", "REVIEWED_ONLY", "true")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("release")
    }
    debug {
      buildConfigField("boolean", "REVIEWED_ONLY", "false")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("debugConfig")
    }
  }
  // English only for now. Remove this line, and see Features.kt, to bring Hindi and Hinglish back.
  androidResources { localeFilters += "en" }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  lint {
    error += "MissingTranslation"
    abortOnError = false
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

ksp {
  arg("room.schemaLocation", "$projectDir/schemas")
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

// Verify merged manifest never contains forbidden Play Protect / privacy-sensitive permissions
val forbiddenPermissions = listOf(
  "android.permission.READ_SMS",
  "android.permission.RECEIVE_SMS",
  "android.permission.BIND_NOTIFICATION_LISTENER_SERVICE",
  "android.permission.BIND_ACCESSIBILITY_SERVICE",
  "android.permission.QUERY_ALL_PACKAGES",
  "com.google.android.gms.permission.AD_ID",
  "android.permission.ACCESS_FINE_LOCATION",
  "android.permission.ACCESS_COARSE_LOCATION",
  "android.permission.ACCESS_BACKGROUND_LOCATION",
  "android.permission.READ_CONTACTS",
  "android.permission.WRITE_CONTACTS",
  "android.permission.CAMERA",
  "android.permission.RECORD_AUDIO",
  "android.permission.READ_CALL_LOG",
  "android.permission.WRITE_CALL_LOG",
  "android.permission.READ_PHONE_STATE",
  "android.permission.READ_EXTERNAL_STORAGE",
  "android.permission.WRITE_EXTERNAL_STORAGE",
  "android.permission.READ_MEDIA_IMAGES",
  "android.permission.READ_MEDIA_VIDEO"
)

abstract class VerifyForbiddenPermissionsTask : DefaultTask() {
  @get:InputFile
  abstract val mergedManifest: RegularFileProperty

  @get:Input
  abstract val forbidden: ListProperty<String>

  @get:Input
  abstract val variantName: Property<String>

  @TaskAction
  fun verify() {
    val text = mergedManifest.get().asFile.readText()
    val found = forbidden.get().filter { perm ->
      text.contains("android:name=\"$perm\"")
    }
    if (found.isNotEmpty()) {
      throw GradleException(
        "Forbidden permissions found in merged manifest (${variantName.get()}): ${found.joinToString(", ")}"
      )
    }
    logger.lifecycle("verifyForbiddenPermissions (${variantName.get()}): PASSED (0 forbidden permissions)")
  }
}

androidComponents {
  onVariants { variant ->
    val vName = variant.name
    val capName = vName.replaceFirstChar { it.uppercase() }
    val manifestArtifact = variant.artifacts.get(SingleArtifact.MERGED_MANIFEST)
    val verifyTask = tasks.register<VerifyForbiddenPermissionsTask>("verifyForbiddenPermissions$capName") {
      group = "verification"
      description = "Fails the build if any forbidden permission is found in the merged manifest for $vName."
      mergedManifest.set(manifestArtifact)
      forbidden.set(forbiddenPermissions)
      variantName.set(vName)
    }
    tasks.matching { it.name == "assemble$capName" || it.name == "check" }.configureEach {
      dependsOn(verifyTask)
    }
  }
}

dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.moshi.kotlin)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  "ksp"(libs.androidx.room.compiler)
  "ksp"(libs.moshi.kotlin.codegen)
}
