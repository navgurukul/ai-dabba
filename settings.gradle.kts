pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "AiDabba"
// core: catalogue, installing, languages, text and sound in plain Kotlin (no Android), unit-tested on the JVM.
// app: the Android app: the two engines, the services other apps use, and the screens.
// client: a separate app with its own key that uses :app the way any other app would. Only for tests; never released.
include(":core")
include(":app")
include(":client")
