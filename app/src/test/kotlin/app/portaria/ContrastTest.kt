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
        val regex = Regex("""$name\s*=\s*Color\(0x([0-9A-Fa-f]{8})\)""")
        val match = regex.find(source) ?: error("color $name not found")
        return parseHex(match.groupValues[1])
    }

    @Test
    fun `dark theme pairs meet AA`() {
        val src = themeSource()
        val asphalt = colorFromTheme("asphalt", src.substringAfter("DarkPortariaColors").substringBefore("LightPortariaColors"))
        val bone = colorFromTheme("bone", src.substringAfter("DarkPortariaColors").substringBefore("LightPortariaColors"))
        val secondary = colorFromTheme("secondary", src.substringAfter("DarkPortariaColors").substringBefore("LightPortariaColors"))
        val valid = colorFromTheme("valid", src.substringAfter("DarkPortariaColors").substringBefore("LightPortariaColors"))
        val warning = colorFromTheme("warning", src.substringAfter("DarkPortariaColors").substringBefore("LightPortariaColors"))
        val invalidText = colorFromTheme("invalidText", src.substringAfter("DarkPortariaColors").substringBefore("LightPortariaColors"))
        val validOnFilled = colorFromTheme("validOnFilled", src.substringAfter("DarkPortariaColors").substringBefore("LightPortariaColors"))

        assertTrue("bone on asphalt", contrast(bone, asphalt) >= 4.5)
        assertTrue("secondary on asphalt", contrast(secondary, asphalt) >= 4.5)
        assertTrue("valid on asphalt", contrast(valid, asphalt) >= 4.5)
        assertTrue("warning on asphalt", contrast(warning, asphalt) >= 4.5)
        assertTrue("invalidText on asphalt", contrast(invalidText, asphalt) >= 4.5)
        assertTrue("validOnFilled on valid", contrast(validOnFilled, valid) >= 4.5)
    }

    @Test
    fun `light theme pairs meet AA`() {
        val src = themeSource()
        val light = src.substringAfter("LightPortariaColors")
        val asphalt = colorFromTheme("asphalt", light)
        val bone = colorFromTheme("bone", light)
        val secondary = colorFromTheme("secondary", light)
        val valid = colorFromTheme("valid", light)
        val warning = colorFromTheme("warning", light)
        val invalidText = colorFromTheme("invalidText", light)
        val validOnFilled = colorFromTheme("validOnFilled", light)

        assertTrue("bone on asphalt", contrast(bone, asphalt) >= 4.5)
        assertTrue("secondary on asphalt", contrast(secondary, asphalt) >= 4.5)
        assertTrue("valid on asphalt", contrast(valid, asphalt) >= 4.5)
        assertTrue("warning on asphalt", contrast(warning, asphalt) >= 4.5)
        assertTrue("invalidText on asphalt", contrast(invalidText, asphalt) >= 4.5)
        assertTrue("validOnFilled on valid", contrast(validOnFilled, valid) >= 4.5)
    }
}
