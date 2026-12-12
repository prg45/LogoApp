package de.logoapp.core.progress

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Stores finished sessions in a small JSON file in the app's private storage.
 * Nothing leaves the device. A damaged file is kept aside (as `.broken`) and a new one started.
 */
class ProgressStore(private val file: File) {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val lock = Any()

    private val _sessions = MutableStateFlow(load())
    val sessions: StateFlow<List<SessionRecord>> = _sessions.asStateFlow()

    private fun load(): List<SessionRecord> {
        if (!file.isFile) return emptyList()
        return try {
            json.decodeFromString(ProgressFile.serializer(), file.readText()).sessions
        } catch (e: Exception) {
            file.renameTo(File(file.path + ".broken"))
            emptyList()
        }
    }

    fun add(session: SessionRecord) {
        if (session.rounds.isEmpty()) return
        synchronized(lock) { save(_sessions.value + session) }
    }

    fun clear() {
        synchronized(lock) { save(emptyList()) }
    }

    private fun save(sessions: List<SessionRecord>) {
        file.parentFile?.mkdirs()
        // Write to a temporary file first so that a crash cannot leave a half-written file.
        val tmp = File(file.path + ".tmp")
        tmp.writeText(json.encodeToString(ProgressFile.serializer(), ProgressFile(sessions = sessions)))
        if (!tmp.renameTo(file)) {
            file.delete()
            check(tmp.renameTo(file)) { "Cannot save progress" }
        }
        _sessions.value = sessions
    }
}
