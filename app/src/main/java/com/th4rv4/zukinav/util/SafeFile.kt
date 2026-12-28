package com.th4rv4.zukinav.util

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * Saves the rider's data so that one bad write can't lose it. Next to
 * "trips.json" there is "trips.json.bak", the version before it, read when
 * the newest can't be. If neither can, the bad file is put aside as
 * "trips.json.damaged" and never written over.
 */
object SafeFile {

    const val BACKUP = ".bak"
    private const val DAMAGED = ".damaged"

    private fun File.with(suffix: String) = File(parentFile, name + suffix)

    /** What [parse] makes of [f], or of the version before it. Null when there is nothing to read. */
    fun <T : Any> read(f: File, onProblem: (String) -> Unit = {}, parse: (String) -> T): T? {
        val bak = f.with(BACKUP)
        fun attempt(from: File): T? = if (!from.exists()) null else try {
            parse(from.readText())
        } catch (e: Exception) {
            onProblem("Could not read ${from.name}: $e")
            null
        }
        attempt(f)?.let { return it }
        val older = attempt(bak)
        if (f.exists()) {
            // Out of the way, so the next save can't put it in place of the good copy.
            val aside = f.with(DAMAGED)
            if (older != null || aside.exists() || !f.renameTo(aside)) f.delete()
        }
        if (older != null) onProblem("Using the copy of ${f.name} from the save before")
        return older
    }

    /** True once [f] and the version before it were both unreadable: what belonged to it must not be cleaned up. */
    fun wasLost(f: File): Boolean = f.with(DAMAGED).exists()

    /** Writes [text], all the way to storage, and keeps what was there before. Throws if it can't; [f] is then as it was. */
    fun write(f: File, text: String) {
        val tmp = f.with(".tmp")
        FileOutputStream(tmp).use {
            it.write(text.toByteArray())
            it.fd.sync()
        }
        // Copied, not moved, so there is a readable f at every moment.
        if (f.exists()) f.copyTo(f.with(BACKUP), overwrite = true)
        // Not renameTo: Windows, where the tests also run, won't rename over a file.
        Files.move(tmp.toPath(), f.toPath(), StandardCopyOption.ATOMIC_MOVE)
    }

    /**
     * Replaces what's in [folder] with what's in [fresh]. The old files wait in
     * [aside] and come back if anything goes wrong. All three must be on the
     * same storage: files are moved, not copied, so it can't run out of space.
     * shortcut: the app being killed in these few milliseconds leaves the old files in [aside]; put them back at startup if that is ever seen.
     */
    fun swap(folder: File, fresh: File, aside: File) {
        aside.deleteRecursively()
        aside.mkdirs()
        var emptied = false
        try {
            moveAll(folder, aside)
            emptied = true
            moveAll(fresh, folder)
        } catch (e: Exception) {
            if (emptied) folder.listFiles()?.forEach { it.deleteRecursively() }
            moveAll(aside, folder)
            throw e
        }
        aside.deleteRecursively()
    }

    private fun moveAll(from: File, to: File) {
        for (f in from.listFiles() ?: throw IOException("Could not list ${from.name}")) {
            val target = File(to, f.name)
            if (target.exists()) target.deleteRecursively()
            if (!f.renameTo(target)) throw IOException("Could not move ${f.name}")
        }
    }
}
