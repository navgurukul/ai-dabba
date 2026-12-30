pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "OfflineModels"
// core: content, learning engine, tracing and save format in plain Kotlin (no Android), unit-tested on the JVM.
// app: the Android app (Jetpack Compose screens, audio, storage).
include(":core")
include(":app")
