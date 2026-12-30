package app.portaria.domain

data class ImportedGuest(
    val name: String,
    val email: String,
    val type: TicketType,
)

data class CsvImportResult(
    val guests: List<ImportedGuest>,
    val errors: List<Int>,
)

/**
 * Importação da lista do evento: uma linha por convidado,
 * `nome,email,tipo`. Tipo é opcional (padrão PISTA) e aceita
 * VIP, PISTA, STAFF ou MEIA. Linhas vazias e o cabeçalho
 * `nome,email,tipo` são ignorados; linhas inválidas voltam
 * em [CsvImportResult.errors] com o número da linha (1-based).
 */
object CsvImport {

    fun parse(raw: String): CsvImportResult {
        val guests = mutableListOf<ImportedGuest>()
        val errors = mutableListOf<Int>()
        raw.lines().forEachIndexed { index, line ->
            val clean = line.trim()
            if (clean.isEmpty()) return@forEachIndexed
            val parts = splitLine(clean)
            val first = parts.firstOrNull()?.trim()?.lowercase().orEmpty()
            if (first == "nome" || first == "name") return@forEachIndexed
            val name = parts.getOrNull(0)?.trim().orEmpty()
            val email = parts.getOrNull(1)?.trim().orEmpty()
            val typeRaw = parts.getOrNull(2)?.trim().orEmpty()
            val type = if (typeRaw.isEmpty()) TicketType.PISTA else TicketType.fromRaw(typeRaw)
            if (name.isEmpty() || type == null) {
                errors += index + 1
                return@forEachIndexed
            }
            guests += ImportedGuest(name = name, email = email, type = type)
        }
        return CsvImportResult(guests = guests, errors = errors)
    }

    /** Drops rows already on the list (same name and e-mail), so re-importing never duplicates a guest. */
    fun newOnly(imported: List<ImportedGuest>, existing: List<Guest>): List<ImportedGuest> {
        fun key(name: String, email: String) = GuestSearch.normalize(name) to email.trim().lowercase()
        val known = existing.mapTo(mutableSetOf()) { key(it.name, it.email) }
        return imported.filter { known.add(key(it.name, it.email)) }
    }

    private fun splitLine(line: String): List<String> {
        // Separador é o que aparece fora de aspas (nome pode ter vírgula).
        var commas = 0
        var semicolons = 0
        var quoted = false
        for (ch in line) {
            when {
                ch == '"' -> quoted = !quoted
                !quoted && ch == ',' -> commas++
                !quoted && ch == ';' -> semicolons++
            }
        }
        val separator = if (semicolons > commas) ';' else ','
        val parts = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch == separator && !inQuotes -> {
                    parts += current.toString()
                    current.clear()
                }
                else -> current.append(ch)
            }
        }
        parts += current.toString()
        return parts
    }
}
