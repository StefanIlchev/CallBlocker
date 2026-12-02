plugins {
	alias(libs.plugins.android.library)
}

@Suppress("UNCHECKED_CAST")
val getPropertyValue = rootProject.extra["getPropertyValue"] as (String) -> String?

android {
	namespace = "stef40.${name.lowercase()}"
	buildToolsVersion = libs.versions.buildToolsVersion.get()

	compileSdk {
		val parts = libs.versions.compileSdk.get().split('.')
		version = release(parts[0].toInt()) {
			parts.getOrNull(1)?.toInt()?.let { minorApiLevel = it }
		}
	}

	defaultConfig {
		minSdk = libs.versions.minSdk.get().toInt()
		buildConfigField(
			"String",
			"LATEST_RELEASE_URL",
			"\"${getPropertyValue("latest.release.url") ?: ""}\""
		)
		buildConfigField(
			"String",
			"PROJECT_NAME",
			"\"${rootProject.name}\""
		)
	}

	buildFeatures {
		buildConfig = true
	}
}

dependencies {
	implementation(project(":base"))
}
