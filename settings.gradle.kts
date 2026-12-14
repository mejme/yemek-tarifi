// Gradle eklentilerinin ve kütüphanelerin indirileceği depolar
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    // Modüllerin kendi depo tanımlamasına izin verme; hepsi buradan yönetilir
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "YemekTarifi"
include(":app")
