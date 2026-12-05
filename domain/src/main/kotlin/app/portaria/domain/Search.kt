package app.portaria.domain

import java.text.Normalizer

object GuestSearch {
    fun normalize(text: String): String {
        val decomposed = Normalizer.normalize(text, Normalizer.Form.NFD)
        val withoutMarks = decomposed.replace(Regex("\\p{M}+"), "")
        return withoutMarks.lowercase().trim()
    }

    fun matches(guest: Guest, query: String): Boolean {
        val q = normalize(query)
        if (q.isEmpty()) return true
        return normalize(guest.name).contains(q) || normalize(guest.email).contains(q)
    }

    fun filter(guests: List<Guest>, query: String): List<Guest> =
        guests.filter { matches(it, query) }
}
