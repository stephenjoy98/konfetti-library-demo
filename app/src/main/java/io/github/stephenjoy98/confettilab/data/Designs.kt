package io.github.stephenjoy98.confettilab.data

import android.content.Context
import org.json.JSONArray
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File

/**
 * The design being edited (kept so it survives closing the app) and the designs you saved, as JSON in the app's
 * files: `current.json` and `saved.json`. Call [init] once from the Application.
 */
object Designs {
    private lateinit var dir: File

    private val _current = MutableStateFlow(Presets.all[1])
    /** The design on the editor. */
    val current: StateFlow<Design> = _current

    private val _saved = MutableStateFlow<List<Design>>(emptyList())
    /** Saved designs, newest first. */
    val saved: StateFlow<List<Design>> = _saved

    fun init(context: Context) {
        dir = context.filesDir
        read("current.json")?.let { Design.parse(it) }?.let { _current.value = it }
        read("saved.json")?.let { text ->
            runCatching {
                val a = JSONArray(text)
                _saved.value = (0 until a.length()).mapNotNull { a.optJSONObject(it)?.let(Design::fromJson) }
            }
        }
    }

    fun setCurrent(design: Design) {
        _current.value = design
        write("current.json", design.toJson().toString())
    }

    /** Saves [design], replacing a saved one with the same name. */
    fun save(design: Design) {
        _saved.value = listOf(design) + _saved.value.filter { it.name != design.name }
        writeSaved()
    }

    fun delete(design: Design) {
        _saved.value = _saved.value.filter { it != design }
        writeSaved()
    }

    private fun writeSaved() = write("saved.json", JSONArray(_saved.value.map(Design::toJson)).toString())

    private fun read(name: String): String? = File(dir, name).takeIf { it.exists() }?.readText()

    /** Writes to a temporary file first, so a crash never leaves half a file behind. */
    private fun write(name: String, text: String) {
        val tmp = File(dir, "$name.tmp")
        tmp.writeText(text)
        tmp.renameTo(File(dir, name))
    }
}
