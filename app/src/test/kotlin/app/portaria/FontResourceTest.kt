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
    fun sairaCondensedBoldIsBundled() {
        assertTrue(File(projectRoot(), "app/src/main/res/font/saira_condensed_bold.ttf").exists())
    }

    @Test
    fun sairaFontsAreBundled() {
        val root = projectRoot()
        assertTrue(File(root, "app/src/main/res/font/saira_regular.ttf").exists())
        assertTrue(File(root, "app/src/main/res/font/saira_semibold.ttf").exists())
        assertTrue(File(root, "app/src/main/res/font/saira_bold.ttf").exists())
    }

    @Test
    fun splineSansMonoFontsAreBundled() {
        val root = projectRoot()
        assertTrue(File(root, "app/src/main/res/font/spline_sans_mono_regular.ttf").exists())
        assertTrue(File(root, "app/src/main/res/font/spline_sans_mono_semibold.ttf").exists())
    }

    @Test
    fun themeUsesBundledFontFamilies() {
        assertNotNull(app.portaria.ui.theme.SairaCondensed)
        assertNotNull(app.portaria.ui.theme.Saira)
        assertNotNull(app.portaria.ui.theme.SplineSansMono)
    }
}
