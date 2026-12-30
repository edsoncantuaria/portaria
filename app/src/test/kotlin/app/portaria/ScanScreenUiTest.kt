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
    fun offlineSealShowsPendingCountInEveryLanguage() {
        fun seal(locale: String) = (strings(locale)["seal_offline"] ?: "").replace("%1\$d", "7")
        assertEquals("OFFLINE · 7 PENDING", seal("values"))
        assertEquals("OFFLINE · 7 PENDENTES", seal("values-pt-rBR"))
        assertEquals("OFFLINE · 7 PENDIENTES", seal("values-es"))
    }

    @Test
    fun cameraPermissionStringsExist() {
        val s = strings()
        assertTrue((s["scan_camera_permission_title"] ?: "").contains("CAMERA"))
        assertTrue((s["scan_camera_permission_button"] ?: "").contains("ALLOW"))
    }
}
