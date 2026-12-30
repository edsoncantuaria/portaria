package app.portaria

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ResultSemanticsTest {

    private fun projectRoot(): File {
        val candidates = listOf(File("."), File(".."), File("../.."))
        return candidates.firstOrNull { File(it, "app/src/main/res/values/strings.xml").exists() }
            ?: error("project root not found")
    }

    private fun strings(locale: String = "values-pt-rBR"): Map<String, String> {
        val file = File(projectRoot(), "app/src/main/res/$locale/strings.xml")
        val regex = Regex("""<string name="([^"]+)">(.*?)</string>""", RegexOption.DOT_MATCHES_ALL)
        return regex.findAll(file.readText()).associate { it.groupValues[1] to it.groupValues[2] }
    }

    @Test
    fun validAnnouncementContainsLiberadaNameAndType() {
        val template = strings()["a11y_valid"] ?: error("missing")
        val text = template.replace("%1\$s", "Ana Souza").replace("%2\$s", "VIP")
        assertEquals("Entrada liberada. Ana Souza. VIP.", text)
        assertTrue(text.contains("Entrada liberada"))
        assertTrue(text.contains("Ana Souza"))
        assertTrue(text.contains("VIP"))
    }

    @Test
    fun alreadyUsedAnnouncementContainsNameTypeAndGate() {
        val template = strings()["a11y_already_used"] ?: error("missing")
        val text = template
            .replace("%1\$s", "Ana Souza")
            .replace("%2\$s", "VIP")
            .replace("%3\$s", "21:42:00")
            .replace("%4\$s", "PORTARIA B")
        assertTrue(text.contains("Ana Souza"))
        assertTrue(text.contains("VIP"))
        assertTrue(text.contains("PORTARIA B"))
    }

    @Test
    fun invalidAnnouncementContainsReason() {
        val reason = strings()["result_reason_signature"] ?: error("missing")
        val template = strings()["a11y_invalid"] ?: error("missing")
        val text = template.replace("%1\$s", reason)
        assertTrue(text.contains("Assinatura inválida"))
    }
}
