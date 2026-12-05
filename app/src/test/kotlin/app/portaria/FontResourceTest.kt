package app.portaria

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class FontResourceTest {

    private fun projectRoot(): File {
        val candidates = listOf(File("."), File(".."), File("../.."))
        return candidates.firstOrNull { File(it, "app/src/main/res/font").exists() }
            ?: error("project root not found")
    }

    @Test
    fun bundledFontsAreRealTrueTypeFiles() {
        val dir = File(projectRoot(), "app/src/main/res/font")
        val fonts = dir.listFiles { f -> f.extension == "ttf" }.orEmpty()
        assertTrue("no fonts found", fonts.isNotEmpty())
        fonts.forEach { font ->
            val head = font.inputStream().use { it.readNBytes(4) }
            val isTrueType = head.contentEquals(byteArrayOf(0, 1, 0, 0)) || String(head, Charsets.ISO_8859_1) in setOf("true", "OTTO")
            assertTrue("${font.name} is not a TrueType/OpenType file (got an HTML error page?)", isTrueType)
        }
    }

    @Test
    fun barlowCondensedBoldIsBundled() {
        assertTrue(File(projectRoot(), "app/src/main/res/font/barlow_condensed_bold.ttf").exists())
    }

    @Test
    fun interFontsAreBundled() {
        val root = projectRoot()
        assertTrue(File(root, "app/src/main/res/font/inter_regular.ttf").exists())
        assertTrue(File(root, "app/src/main/res/font/inter_medium.ttf").exists())
        assertTrue(File(root, "app/src/main/res/font/inter_semibold.ttf").exists())
    }

    @Test
    fun jetBrainsMonoFontsAreBundled() {
        val root = projectRoot()
        assertTrue(File(root, "app/src/main/res/font/jetbrains_mono_regular.ttf").exists())
        assertTrue(File(root, "app/src/main/res/font/jetbrains_mono_medium.ttf").exists())
    }

    @Test
    fun themeUsesBundledFontFamilies() {
        assertNotNull(app.portaria.ui.theme.BarlowCondensed)
        assertNotNull(app.portaria.ui.theme.Inter)
        assertNotNull(app.portaria.ui.theme.JetBrainsMono)
    }
}
