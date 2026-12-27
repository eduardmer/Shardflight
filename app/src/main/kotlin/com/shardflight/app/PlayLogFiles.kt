package com.shardflight.app

import android.content.Context
import android.util.Log
import com.shardflight.engine.compose.PlayLogSink
import java.io.File
import java.io.IOException
import java.util.concurrent.Executors

/** Keeps the latest endless and story runs as files inside the app. Nothing leaves the device by itself. */
class PlayLogFiles(context: Context) : PlayLogSink {
    private val folder = File(context.filesDir, "playlogs")
    private val writer = Executors.newSingleThreadExecutor()

    override fun save(name: String, lines: List<String>) {
        writer.execute {
            try {
                folder.mkdirs()
                File(folder, name).writeText(lines.joinToString("\n", postfix = "\n"))
                folder.listFiles().orEmpty().sortedByDescending { it.name }.drop(MAX_RUNS).forEach { it.delete() }
                Log.i("PlayLog", "Saved $name with ${lines.size} lines")
            } catch (e: IOException) {
                Log.w("PlayLog", "Could not save $name", e)
            }
        }
    }

    private companion object {
        const val MAX_RUNS = 300
    }
}
