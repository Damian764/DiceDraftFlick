package com.dicedraft.flick.data

import android.content.Context
import android.util.AtomicFile
import com.dicedraft.flick.engine.Progress
import com.dicedraft.flick.engine.ProgressCodec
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

    fun save(state: GameState) = write(file, SaveCodec.encode(state))

    private val progressFile = AtomicFile(File(context.filesDir, "progress.save"))
    /** Written by 0.9, which only remembered the difficulty level. */
    private val oldLevelFile = File(context.filesDir, "unlocked")

    fun loadProgress(): Progress =
        runCatching { ProgressCodec.decode(progressFile.readFully().toString(Charsets.UTF_8)) }
            .getOrElse {
                val level = runCatching { oldLevelFile.readText().trim().toInt() }.getOrDefault(0)
                Progress(unlockedLevel = level)
            }

    fun saveProgress(progress: Progress) = write(progressFile, ProgressCodec.encode(progress))

    private fun write(target: AtomicFile, text: String) {
        val bytes = text.toByteArray(Charsets.UTF_8)
        writer.launch {
            runCatching {
                val out = target.startWrite()
                try {
                    out.write(bytes)
                    target.finishWrite(out)
                } catch (e: Exception) {
                    target.failWrite(out)
                }
            }
        }
    }

    private companion object {
        // Outlives any ViewModel; one thread keeps writes in order.
        val writer = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))
    }
}
