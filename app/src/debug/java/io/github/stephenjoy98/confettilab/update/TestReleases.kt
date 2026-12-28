package io.github.stephenjoy98.confettilab.update

import android.content.ContentProvider
import android.content.ContentValues
import android.net.Uri

/**
 * Makes a debug build ask the address in the system property `debug.confettilab.releases` for updates instead of GitHub,
 * so the emulator test can be offered one (tools/fake_releases.py). A provider, because those are made before anything
 * looks for updates. Without the property it does nothing.
 */
class TestReleases : ContentProvider() {
    override fun onCreate(): Boolean {
        val address = runCatching {
            Runtime.getRuntime().exec(arrayOf("getprop", "debug.confettilab.releases")).inputStream.bufferedReader().use { it.readText().trim() }
        }.getOrNull()
        if (!address.isNullOrEmpty()) Updater.releases = address
        return true
    }

    override fun query(uri: Uri, p: Array<out String>?, s: String?, a: Array<out String>?, o: String?) = null
    override fun getType(uri: Uri) = null
    override fun insert(uri: Uri, values: ContentValues?) = null
    override fun delete(uri: Uri, s: String?, a: Array<out String>?) = 0
    override fun update(uri: Uri, v: ContentValues?, s: String?, a: Array<out String>?) = 0
}
