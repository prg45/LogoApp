import java.net.URI
import java.security.MessageDigest
import java.util.zip.ZipFile

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "de.logoapp.speech.vosk"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        minSdk = 29
        consumerProguardFiles("consumer-rules.pro")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    api(project(":core:speech"))
    implementation(libs.vosk.android)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
}

/**
 * Downloads the German Vosk model (Apache 2.0) at build time, verifies its checksum and
 * puts it into the app's assets. The model is not committed to the repository.
 */
abstract class DownloadVoskModel : DefaultTask() {
    @get:Input abstract val url: Property<String>
    @get:Input abstract val sha256: Property<String>
    @get:Input abstract val assetDir: Property<String>
    @get:Internal abstract val cacheDir: DirectoryProperty
    @get:OutputDirectory abstract val outputDir: DirectoryProperty

    @TaskAction
    fun run() {
        val zip = cacheDir.get().file(url.get().substringAfterLast('/')).asFile
        if (!zip.isFile || zip.sha256() != sha256.get()) {
            zip.parentFile.mkdirs()
            logger.lifecycle("Downloading ${url.get()}")
            URI(url.get()).toURL().openStream().use { input -> zip.outputStream().use { input.copyTo(it) } }
            check(zip.sha256() == sha256.get()) { "Checksum mismatch for ${zip.name}" }
        }
        val target = outputDir.get().dir(assetDir.get()).asFile
        outputDir.get().asFile.deleteRecursively()
        target.mkdirs()
        ZipFile(zip).use { z ->
            for (entry in z.entries()) {
                // Strip the top-level folder of the archive.
                val relative = entry.name.substringAfter('/', "")
                if (relative.isEmpty() || entry.isDirectory) continue
                val file = File(target, relative)
                require(file.canonicalPath.startsWith(target.canonicalPath)) { "Bad entry ${entry.name}" }
                file.parentFile.mkdirs()
                z.getInputStream(entry).use { input -> file.outputStream().use { input.copyTo(it) } }
            }
        }
        File(target, "VERSION").writeText(url.get().substringAfterLast('/').removeSuffix(".zip"))
    }

    private fun File.sha256(): String = MessageDigest.getInstance("SHA-256").let { md ->
        inputStream().use { input ->
            val buffer = ByteArray(1 shl 16)
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                md.update(buffer, 0, n)
            }
        }
        md.digest().joinToString("") { "%02x".format(it) }
    }
}

val downloadVoskModel = tasks.register<DownloadVoskModel>("downloadVoskModel") {
    url.set("https://alphacephei.com/vosk/models/vosk-model-small-de-0.15.zip")
    sha256.set("b7e53c90b1f0a38456f4cd62b366ecd58803cd97cd42b06438e2c131713d5e43")
    assetDir.set("vosk-model-de")
    cacheDir.set(File(gradle.gradleUserHomeDir, "caches/logoapp"))
    outputDir.set(layout.buildDirectory.dir("generated/voskModel"))
}

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(downloadVoskModel, DownloadVoskModel::outputDir)
    }
}
