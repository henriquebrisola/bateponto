plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}

// Keep Gradle build outputs outside cloud-synced folders (Google Drive / OneDrive)
// to prevent Windows AccessDeniedException locks during merge/clean tasks.
val isCloudSyncedPath = rootDir.absolutePath.contains("Google Drive", ignoreCase = true) ||
    rootDir.absolutePath.contains("OneDrive", ignoreCase = true)

if (isCloudSyncedPath) {
    val localBuildRoot = File(
        System.getenv("LOCALAPPDATA") ?: System.getProperty("java.io.tmpdir"),
        "AndroidBuilds/${rootProject.name}"
    )
    allprojects {
        val subPath = if (this == rootProject) "root" else path.trimStart(':').replace(':', '/')
        layout.buildDirectory.set(File(localBuildRoot, subPath))
    }
}
