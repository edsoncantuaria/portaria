package app.portaria.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class CsvImportTest {

    @Test
    fun `parses guests with header types and defaults`() {
        val result = CsvImport.parse(
            """
            nome,email,tipo
            Ana Souza,ana@exemplo.br,VIP
            João Pedro Silva,joao@exemplo.br,PISTA
            Carla Mendes,carla@exemplo.br,
            """.trimIndent()
        )
        assertEquals(3, result.guests.size)
        assertEquals(TicketType.VIP, result.guests[0].type)
        assertEquals("João Pedro Silva", result.guests[1].name)
        assertEquals(TicketType.PISTA, result.guests[2].type)
        assertEquals(emptyList<Int>(), result.errors)
    }

    @Test
    fun `reports invalid lines by number and keeps valid ones`() {
        val result = CsvImport.parse(
            """
            Ana Souza,ana@exemplo.br,VIP
            ,sem-nome@exemplo.br,PISTA
            Bruno Lima,bruno@exemplo.br,CAMAROTE
            """.trimIndent()
        )
        assertEquals(1, result.guests.size)
        assertEquals(listOf(2, 3), result.errors)
    }

    @Test
    fun `accepts semicolon separator and quoted names`() {
        val result = CsvImport.parse("\"Souza, Ana\";ana@exemplo.br;STAFF")
        assertEquals(1, result.guests.size)
        assertEquals("Souza, Ana", result.guests[0].name)
        assertEquals(TicketType.STAFF, result.guests[0].type)
    }
}
