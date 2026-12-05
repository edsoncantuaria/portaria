package app.portaria

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class I18nTest {

    private fun projectRoot(): File {
        val candidates = listOf(File("."), File(".."), File("../.."))
        return candidates.firstOrNull { File(it, "app/src/main/res/values/strings.xml").exists() }
            ?: error("project root not found")
    }

    private fun parseKeys(file: File): Set<String> {
        val regex = Regex("""<string\s+name="([^"]+)"""")
        return file.readLines().mapNotNull { regex.find(it)?.groupValues?.get(1) }.toSet()
    }

    @Test
    fun `all locales have same string keys`() {
        val root = projectRoot()
        val values = File(root, "app/src/main/res/values/strings.xml")
        val en = File(root, "app/src/main/res/values-en/strings.xml")
        val ptBr = File(root, "app/src/main/res/values-pt-rBR/strings.xml")

        val base = parseKeys(values)
        val enKeys = parseKeys(en)
        val ptKeys = parseKeys(ptBr)

        val missingEn = base - enKeys
        val missingPt = base - ptKeys
        val extraEn = enKeys - base
        val extraPt = ptKeys - base

        assertTrue("Missing in en: $missingEn", missingEn.isEmpty())
        assertTrue("Missing in pt-rBR: $missingPt", missingPt.isEmpty())
        assertTrue("Extra in en: $extraEn", extraEn.isEmpty())
        assertTrue("Extra in pt-rBR: $extraPt", extraPt.isEmpty())
    }

    @Test
    fun `no visible string literal in compose kotlin files`() {
        val root = projectRoot()
        val uiDir = File(root, "app/src/main/kotlin/app/portaria/ui")
        val kotlinFiles = uiDir.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
        assertTrue("No UI kotlin files found", kotlinFiles.isNotEmpty())

        val stringLiteral = Regex("\"[^\"]{2,}\"")
        val allowed = setOf(
            "HH:mm:ss",
            "HH:mm",
            "operador",
            "GATE-A",
            "EVT-DEMO-2026",
            "portaria.db",
            "PortariaCamera",
            "scan failed",
            "camera bind failed",
        )
        val violations = mutableListOf<String>()
        for (file in kotlinFiles) {
            file.readLines().forEachIndexed { index, line ->
                val trimmed = line.trim()
                if (trimmed.startsWith("import ") || trimmed.startsWith("//")) return@forEachIndexed
                if (trimmed.contains("Log.")) return@forEachIndexed
                val matches = stringLiteral.findAll(line).map { it.value.trim('"') }.toList()
                for (m in matches) {
                    if (m in allowed) continue
                    if (m.contains("${'$'}{")) continue
                    if (m.contains("=") || m.contains(";")) continue
                    if (m.all { it.isUpperCase() || it.isDigit() || it == '-' || it == '_' || it == '.' || it == ':' || it == ' ' }) continue
                    if (m.none { it.isLetter() }) continue
                    violations += "${file.name}:${index + 1}: $m"
                }
            }
        }
        assertTrue("Visible string literals found in Compose/UI code:\n${violations.joinToString("\n")}", violations.isEmpty())
    }
}
