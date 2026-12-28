package com.th4rv4.zukinav.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class SafeFileTest {

    @get:Rule val tmp = TemporaryFolder()
    private lateinit var f: File

    @Before fun setUp() { f = File(tmp.root, "trips.json") }

    /** Like the real readers: only a complete file is any good. */
    private fun read(): String? = SafeFile.read(f) { require(it.startsWith("[") && it.endsWith("]")); it }

    @Test fun savesAndReads() {
        assertNull(read())
        SafeFile.write(f, "[1]")
        SafeFile.write(f, "[1,2]")
        assertEquals("[1,2]", read())
    }

    @Test fun anEmptyFileFallsBackToTheSaveBefore() {
        SafeFile.write(f, "[1]")
        SafeFile.write(f, "[1,2]")
        f.writeText("")
        assertEquals("[1]", read())
        assertFalse(SafeFile.wasLost(f))
        // Carrying on keeps a good copy of both, not the bad file.
        SafeFile.write(f, "[1,3]")
        assertEquals("[1,3]", read())
        f.writeText("[1,")
        assertEquals("[1]", read())
    }

    @Test fun stoppedBetweenTheTwoRenames() {
        SafeFile.write(f, "[1]")
        SafeFile.write(f, "[1,2]")
        f.delete()
        assertEquals("[1]", read())
    }

    @Test fun nothingReadableIsPutAsideNotOverwritten() {
        f.writeText("[1,2,3")
        assertNull(read())
        assertTrue(SafeFile.wasLost(f))
        SafeFile.write(f, "[4]")
        SafeFile.write(f, "[4,5]")
        assertEquals("[4,5]", read())
        assertEquals("[1,2,3", File(tmp.root, "trips.json.damaged").readText())
        // A second time keeps the first, which has the most in it.
        File(tmp.root, "trips.json.bak").delete()
        f.writeText("[4")
        assertNull(read())
        assertEquals("[1,2,3", File(tmp.root, "trips.json.damaged").readText())
    }

    @Test fun swapReplacesEverything() {
        val (files, fresh, aside) = folders()
        SafeFile.swap(files, fresh, aside)
        assertEquals("new", File(files, "trips.json").readText())
        assertEquals("new route", File(files, "routes/1.txt").readText())
        assertFalse(File(files, "old.json").exists())
        assertFalse(aside.exists())
    }

    @Test fun aFailedSwapPutsEverythingBack() {
        val (files, fresh, aside) = folders()
        fresh.deleteRecursively()
        try {
            SafeFile.swap(files, fresh, aside)
            fail("should have thrown")
        } catch (_: java.io.IOException) {
        }
        assertEquals("old", File(files, "trips.json").readText())
        assertEquals("old route", File(files, "routes/1.txt").readText())
        assertTrue(File(files, "old.json").exists())
    }

    private fun folders(): Triple<File, File, File> {
        val files = tmp.newFolder("files")
        val fresh = tmp.newFolder("fresh")
        for ((d, w) in listOf(files to "old", fresh to "new")) {
            File(d, "trips.json").writeText(w)
            File(d, "routes").mkdirs()
            File(d, "routes/1.txt").writeText("$w route")
        }
        File(files, "old.json").writeText("x")
        return Triple(files, fresh, File(tmp.root, "aside"))
    }
}
