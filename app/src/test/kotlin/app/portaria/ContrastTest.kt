package app.portaria

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class ContrastTest {

    data class Rgb(val r: Int, val g: Int, val b: Int)

    private fun parseHex(hex: String): Rgb {
        val h = hex.removePrefix("#")
        val v = when (h.length) {
            6 -> h
            8 -> h.substring(2) // ARGB
            else -> error("bad hex: $hex")
        }
        return Rgb(v.substring(0, 2).toInt(16), v.substring(2, 4).toInt(16), v.substring(4, 6).toInt(16))
    }

    private fun luminance(c: Rgb): Double {
        fun channel(v: Int): Double {
            val s = v / 255.0
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(c.r) + 0.7152 * channel(c.g) + 0.0722 * channel(c.b)
    }

    private fun contrast(a: Rgb, b: Rgb): Double {
        val l1 = luminance(a)
        val l2 = luminance(b)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun projectRoot(): File {
        val candidates = listOf(File("."), File(".."), File("../.."))
        return candidates.firstOrNull { File(it, "app/src/main/kotlin/app/portaria/ui/theme/Theme.kt").exists() }
            ?: error("project root not found")
    }

    private fun themeSource(): String = File(projectRoot(), "app/src/main/kotlin/app/portaria/ui/theme/Theme.kt").readText()

    private fun colorFromTheme(name: String, source: String): Rgb {
        val regex = Regex("""\b$name\s*=\s*Color\(0x([0-9A-Fa-f]{8})\)""")
        val match = regex.find(source) ?: error("color $name not found")
        return parseHex(match.groupValues[1])
    }

    private fun assertPalette(source: String) {
        fun color(name: String) = colorFromTheme(name, source)
        fun check(fg: String, bg: String) =
            assertTrue("$fg on $bg", contrast(color(fg), color(bg)) >= 4.5)

        for (background in listOf("bg", "surface")) {
            listOf("ink", "ink2", "valid", "warning", "invalidText").forEach { check(it, background) }
        }
        check("ink", "recess")
        check("ink", "accentSoft")
        check("accent", "bg")
        check("onAccent", "accent")
        check("validOnFilled", "valid")
        check("bg", "warning")
        check("bg", "invalid")
    }

    @Test
    fun `dark theme pairs meet AA`() {
        assertPalette(themeSource().substringAfter("val DarkPortariaColors").substringBefore("val LightPortariaColors"))
    }

    @Test
    fun `light theme pairs meet AA`() {
        assertPalette(themeSource().substringAfter("val LightPortariaColors"))
    }
}
