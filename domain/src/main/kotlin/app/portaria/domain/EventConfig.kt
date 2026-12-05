package app.portaria.domain

import java.time.Instant

data class EventConfig(
    val eventId: String,
    val name: String,
    val windowStart: Instant,
    val windowEnd: Instant,
    val allowedTypes: Set<TicketType> = TicketType.entries.toSet(),
)
