package app.portaria.domain

import java.security.MessageDigest

/**
 * Short, deterministic integrity code of an exported CSV: `BX-XXXX-XXXX`,
 * the first 8 hex digits of the SHA-256 of the file without its
 * `# integrity` line.
 *
 * It detects edits and truncation. It is not a signature: anyone able to
 * rewrite the file can also recompute the code, so compare it with the code
 * noted at export time.
 */
object AuditHash {
    const val LINE_PREFIX = "# integrity,"

    fun code(content: String): String {
        val hex = MessageDigest.getInstance("SHA-256")
            .digest(content.toByteArray(Charsets.UTF_8))
            .take(4)
            .joinToString("") { "%02X".format(it) }
        return "BX-${hex.take(4)}-${hex.takeLast(4)}"
    }
}
