package app.portaria

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ScanScreenUiTest {

    private fun projectRoot(): File {
        val candidates = listOf(File("."), File(".."), File("../.."))
        return candidates.firstOrNull { File(it, "app/src/main/res/values/strings.xml").exists() }
            ?: error("project root not found")
    }

    private fun strings(locale: String = "values"): Map<String, String> {
        val file = File(projectRoot(), "app/src/main/res/$locale/strings.xml")
        val regex = Regex("""<string name="([^"]+)">(.*?)</string>""", RegexOption.DOT_MATCHES_ALL)
        return regex.findAll(file.readText()).associate { it.groupValues[1] to it.groupValues[2] }
    }

    @Test
    fun counterAndOfflineStampStringsFormatCorrectly() {
        val s = strings()
        assertEquals("128 DE 240", (s["scan_counter"] ?: "").replace("%1\$d", "128").replace("%2\$d", "240"))
        assertEquals("OFFLINE · %1\$d PENDENTES", s["scan_sync_offline"])
        assertEquals("OFFLINE · 7 PENDENTES", (s["scan_sync_offline"] ?: "").replace("%1\$d", "7"))
        assertEquals("SINCRONIZADO", s["scan_sync_synced"])
    }

    @Test
    fun cameraPermissionStringsExist() {
        val s = strings()
        assertTrue((s["scan_camera_permission_title"] ?: "").contains("CÂMERA"))
        assertTrue((s["scan_camera_permission_button"] ?: "").contains("PERMITIR"))
    }
}
