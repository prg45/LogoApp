import java.nio.ByteBuffer
import java.nio.ByteOrder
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
        slimGrammar(File(target, "graph"))
        File(target, "VERSION").writeText(url.get().substringAfterLast('/').removeSuffix(".zip") + "-grammar-only")
    }

    /**
     * The app always recognises from a short word list (a grammar), never free speech. The
     * model's language model `Gr.fst` (29 MB) is only used for free speech, but Vosk insists on
     * loading it. It is replaced by an empty one-state FST, and the word list it contained is
     * written to `words.txt`, where Vosk then looks for it. Recognition with a grammar is
     * unchanged (checked against the full model: same results for all words of the pack).
     */
    private fun slimGrammar(graph: File) {
        val gr = File(graph, "Gr.fst")
        val data = ByteBuffer.wrap(gr.readBytes()).order(ByteOrder.LITTLE_ENDIAN)
        fun string(): String = ByteArray(data.int).also { data.get(it) }.toString(Charsets.UTF_8)
        check(data.int == FST_MAGIC) { "Gr.fst: not an FST" }
        string(); string() // FST type and arc type
        data.int; val flags = data.int
        data.long; data.long; data.long; data.long // properties, start, states, arcs
        check(flags and 1 != 0) { "Gr.fst has no word list" }
        check(data.int == SYMBOLS_MAGIC) { "Gr.fst: unexpected word list format" }
        string(); data.long // name, next free key
        val size = data.long
        File(graph, "words.txt").bufferedWriter().use { out ->
            repeat(size.toInt()) {
                val word = string()
                out.write("$word ${data.long}\n")
            }
        }
        // Empty "vector" FST: one state, final, no arcs.
        val empty = ByteBuffer.allocate(78).order(ByteOrder.LITTLE_ENDIAN).apply {
            putInt(FST_MAGIC)
            putInt(6); put("vector".toByteArray())
            putInt(8); put("standard".toByteArray())
            putInt(2); putInt(0) // version, flags
            putLong(3); putLong(0); putLong(1); putLong(0) // properties, start, states, arcs
            putFloat(0f); putLong(0) // state 0: final weight, no arcs
        }
        gr.writeBytes(empty.array())
    }

    private companion object {
        const val FST_MAGIC = 2125659606
        const val SYMBOLS_MAGIC = 2125658996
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
