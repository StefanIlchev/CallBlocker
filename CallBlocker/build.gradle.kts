import com.android.build.api.variant.impl.VariantOutputImpl
import com.android.build.gradle.tasks.PackageApplication
import org.ajoberstar.grgit.Grgit
import org.apache.tools.ant.types.Commandline

plugins {
	alias(libs.plugins.android.application)
	alias(libs.plugins.aboutlibraries)
	alias(libs.plugins.grgit)
	alias(libs.plugins.github.release)
}

@Suppress("UNCHECKED_CAST")
val getPropertyValue = rootProject.extra["getPropertyValue"] as (String) -> String?

android {
	namespace = "stef40.${name.lowercase()}"
	testNamespace = "$namespace.test"
	testBuildType = getPropertyValue("test.build.type") ?: "debug"
	buildToolsVersion = libs.versions.buildToolsVersion.get()

	compileSdk {
		val parts = libs.versions.compileSdk.get().split('.')
		version = release(parts[0].toInt()) {
			parts.getOrNull(1)?.toInt()?.let { minorApiLevel = it }
		}
	}

	defaultConfig {
		minSdk = libs.versions.minSdk.get().toInt()
		targetSdk = libs.versions.compileSdk.get().split('.')[0].toInt()
		versionCode = (getPropertyValue("version.code") ?: libs.versions.versionCode.get()).toInt()
		versionName = getPropertyValue("version.name") ?: "$versionCode"
		testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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

	signingConfigs {

		named("debug") {
			storeFile = rootProject.file(getPropertyValue("store.file") ?: return@named)
			storePassword = getPropertyValue("store.password") ?: return@named
			keyAlias = getPropertyValue("key.alias") ?: return@named
			keyPassword = getPropertyValue("key.password") ?: return@named
		}
	}

	buildTypes {

		release {
			val isNotTestBuildType = testBuildType != name
			isMinifyEnabled = isNotTestBuildType
			isShrinkResources = isNotTestBuildType
			if (isNotTestBuildType) {
				proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
			}
			signingConfig = signingConfigs["debug"]
		}
	}

	buildFeatures {
		buildConfig = true
	}
}

androidComponents {

	onVariants { variant ->
		variant.outputs.forEach {
			if (it !is VariantOutputImpl) return@forEach
			it.outputFileName = file(it.outputFileName.get()).run {
				"$nameWithoutExtension-${it.versionName.get()}.$extension"
			}
		}
	}
}

dependencies {
	implementation(project(":about"))
	implementation(project(":base"))
	getPropertyValue("latest.release.url")?.let { implementation(project(":update")) }
	androidTestImplementation(libs.androidTest.runner)
	androidTestImplementation(libs.androidTest.junit)
	androidTestImplementation(libs.androidTest.uiautomator)
	testImplementation(libs.test.junit)
}

getPropertyValue("adb.args")?.let {
	tasks.register<Exec>("adb") {
		group = rootProject.name

		doFirst {
			executable(androidComponents.sdkComponents.adb.get())
			args(*Commandline.translateCommandline(it))
			println("adb ${args.joinToString(" ")}")
		}
	}
}

tasks.githubRelease {
	val packageRelease = tasks.named<PackageApplication>("packageRelease")
	dependsOn(packageRelease)
	owner = getPropertyValue("github.owner")
	repo = getPropertyValue("github.repo")
	authorization = getPropertyValue("github.authorization")
	tagName = "v${android.defaultConfig.versionName}"
	targetCommitish = Grgit.open { dir = rootDir }.use { it.branch.current().name }
	releaseName = android.defaultConfig.versionName
	body = getPropertyValue("github.body")
	prerelease = true
	releaseAssets.from(packageRelease.map { task ->
		task.outputDirectory.asFileTree.filter { it.extension == "apk" }.sorted()
	})
}
