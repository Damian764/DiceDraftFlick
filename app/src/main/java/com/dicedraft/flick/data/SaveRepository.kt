package com.dicedraft.flick.data

import android.content.Context
import android.util.AtomicFile
import com.dicedraft.flick.engine.SaveCodec
import com.dicedraft.flick.model.GameState
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** One save file in filesDir. AtomicFile keeps the old save if a write is cut off. */
class SaveRepository(context: Context) {
    private val file = AtomicFile(File(context.filesDir, "run.save"))

    fun load(): GameState? =
        runCatching { SaveCodec.decode(file.readFully().toString(Charsets.UTF_8)) }.getOrNull()

    fun save(state: GameState) {
        val bytes = SaveCodec.encode(state).toByteArray(Charsets.UTF_8)
        writer.launch {
            runCatching {
                val out = file.startWrite()
                try {
                    out.write(bytes)
                    file.finishWrite(out)
                } catch (e: Exception) {
                    file.failWrite(out)
                }
            }
        }
    }

    private val progress = File(context.filesDir, "unlocked")

    /** Highest difficulty level the player may start. */
    fun unlockedLevel(): Int = runCatching { progress.readText().trim().toInt() }.getOrDefault(0)

    fun unlockLevel(level: Int) {
        if (level > unlockedLevel()) runCatching { progress.writeText(level.toString()) }
    }

    private companion object {
        // Outlives any ViewModel; one thread keeps writes in order.
        val writer = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))
    }
}
