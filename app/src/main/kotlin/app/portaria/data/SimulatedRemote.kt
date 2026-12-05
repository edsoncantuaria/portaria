package app.portaria.data

import app.portaria.domain.EventConfig
import app.portaria.domain.Guest
import app.portaria.domain.ScanRecord
import app.portaria.domain.SyncResolver
import app.portaria.domain.SyncStatus
import app.portaria.domain.SyncTransport
import app.portaria.domain.SyncUploadResponse
import app.portaria.domain.TicketType
import kotlinx.coroutines.delay
import java.security.MessageDigest
import java.time.Instant
import java.util.UUID
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

class SimulatedRemote(
    var latencyMs: Long = 350,
    var failureRate: Float = 0f,
    var forcedFailure: Boolean = false,
    var clockOffsetSeconds: Long = 0,
) : SyncTransport {

    private val records = linkedMapOf<String, ScanRecord>()

    fun serverNow(): Instant = Instant.now().plusSeconds(clockOffsetSeconds)

    fun demoEvent(): DemoEvent {
        val guests = demoGuests()
        return DemoEvent(
            config = EventConfig(
                eventId = EVENT_ID,
                name = EVENT_NAME,
                windowStart = Instant.parse("2026-12-01T18:00:00Z"),
                windowEnd = Instant.parse("2026-12-02T05:00:00Z"),
            ),
            guests = guests,
            gateIds = listOf("GATE-A", "GATE-B"),
        )
    }

    fun login(pin: String): DemoLoginResult {
        if (pin != DEMO_PIN) return DemoLoginResult.InvalidPin
        val key = deriveDemoKey(pin)
        return DemoLoginResult.Success(event = demoEvent(), eventKey = key)
    }

    override suspend fun upload(records: List<ScanRecord>, deviceNow: Instant): SyncUploadResponse {
        delay(latencyMs)
        if (forcedFailure || (failureRate > 0f && Math.random() < failureRate)) {
            throw RuntimeException("simulated network failure")
        }
        val accepted = mutableSetOf<String>()
        for (record in records) {
            accepted += record.id
            if (!this.records.containsKey(record.id)) {
                this.records[record.id] = record.copy(syncStatus = SyncStatus.SENT)
            } else {
                // idempotent: keep existing
            }
        }
        val conflicts = SyncResolver.resolve(this.records.values.toList())
            .filter { it.syncStatus == SyncStatus.CONFLICT_DUPLICATE_LATE }
        // persist resolved statuses
        for (r in SyncResolver.resolve(this.records.values.toList())) {
            this.records[r.id] = r
        }
        return SyncUploadResponse(
            acceptedIds = accepted,
            serverNow = serverNow(),
            remoteRecords = this.records.values.toList(),
            conflicts = conflicts,
        )
    }

    fun snapshotRecords(): List<ScanRecord> = records.values.toList()

    companion object {
        const val EVENT_ID = "EVT-DEMO-2026"
        const val EVENT_NAME = "Encontro Demo Portaria 2026"
        const val DEMO_PIN = "2468"
        const val DEMO_SUPERVISOR_PIN = "1357"

        fun deriveDemoKey(pin: String): ByteArray {
            // Demo-only derivation. Not a real secret.
            val digest = MessageDigest.getInstance("SHA-256")
            return digest.digest("portaria-demo-salt-v1:$pin".toByteArray(Charsets.UTF_8))
        }

        fun demoGuests(): List<Guest> {
            val firstNames = listOf(
                "Ana", "Bruno", "Caio", "Dara", "Elisa", "Felipe", "Gabriela", "Heitor", "Isabela", "Joao",
                "Karina", "Lucas", "Marina", "Nina", "Otavio", "Paula", "Quintino", "Rafaela", "Sergio", "Tais",
                "Ulisses", "Vitoria", "Wesley", "Xenia", "Yara", "Zeca", "Alice", "Bento", "Clara", "Diego",
            )
            val lastNames = listOf(
                "Almeida", "Barros", "Cardoso", "Duarte", "Esteves", "Ferreira", "Gomes", "Henriques", "Ibrahim", "Jesus",
                "Klein", "Lima", "Macedo", "Nogueira", "Oliveira", "Pereira", "Queiroz", "Ribeiro", "Souza", "Teixeira",
            )
            val types = listOf(TicketType.VIP, TicketType.PISTA, TicketType.MEIA, TicketType.STAFF)
            val guests = (0 until 240).map { i ->
                val n = (i + 1).toString().padStart(4, '0')
                val first = firstNames[i % firstNames.size]
                val last = lastNames[(i / firstNames.size + i) % lastNames.size]
                Guest(
                    ticketId = "TKT-$n",
                    name = "$first $last $n",
                    email = "convidado$n@demo.portaria.local",
                    type = types[i % types.size],
                    canceled = i == 10 || i == 11,
                )
            }
            return guests
        }
    }
}

data class DemoEvent(
    val config: EventConfig,
    val guests: List<Guest>,
    val gateIds: List<String>,
)

sealed interface DemoLoginResult {
    data class Success(val event: DemoEvent, val eventKey: ByteArray) : DemoLoginResult
    data object InvalidPin : DemoLoginResult
}
