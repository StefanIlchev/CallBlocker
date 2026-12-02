plugins {
	alias(libs.plugins.android.library)
}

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
	}
}
