pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        // Maven Central, via the host that also serves very large files reliably.
        maven("https://repo1.maven.org/maven2")
        mavenCentral()
    }
}

rootProject.name = "LogoApp"

include(":app")
include(":core:model")
include(":core:content")
include(":core:speech")
include(":core:ui")
include(":core:game")
include(":core:progress")
include(":speech:android-tts")
include(":speech:vosk")
include(":game:hoer-genau")
include(":game:silben-trommel")
include(":game:was-ist-das")
include(":game:bildertafel")
include(":game:bilder-kino")
