package app.portaria.domain

import java.time.Duration
import java.time.Instant

data class SyncUploadResponse(
    val acceptedIds: Set<String>,
    val serverNow: Instant,
    val remoteRecords: List<ScanRecord> = emptyList(),
    val conflicts: List<ScanRecord> = emptyList(),
)

interface SyncTransport {
    suspend fun upload(records: List<ScanRecord>, deviceNow: Instant): SyncUploadResponse
}

data class SyncState(
    val lastSyncAt: Instant? = null,
    val lastError: String? = null,
    val pendingCount: Int = 0,
    val consecutiveFailures: Int = 0,
    val clockSkew: Duration? = null,
)

class SyncCoordinator(
    private val transport: SyncTransport,
    private val clock: Clock,
    private val batchSize: Int = 50,
    private val baseBackoff: Duration = Duration.ofSeconds(5),
    private val maxBackoff: Duration = Duration.ofMinutes(5),
) {
    fun backoffFor(consecutiveFailures: Int): Duration {
        if (consecutiveFailures <= 0) return Duration.ZERO
        var factor = 1L
        repeat((consecutiveFailures - 1).coerceAtMost(10)) { factor *= 2 }
        val candidate = baseBackoff.multipliedBy(factor)
        return if (candidate > maxBackoff) maxBackoff else candidate
    }

    /**
     * Uploads pending records in batches. Idempotent: already-accepted ids are treated as success.
     * Returns updated records (marked SENT/conflict) and the final sync state.
     */
    suspend fun sync(
        pending: List<ScanRecord>,
        state: SyncState = SyncState(pendingCount = pending.size),
        nowOverride: Instant? = null,
    ): SyncOutcome {
        val now = nowOverride ?: clock.now()
        if (pending.isEmpty()) {
            return SyncOutcome(
                uploaded = emptyList(),
                remaining = emptyList(),
                state = state.copy(lastSyncAt = now, lastError = null, pendingCount = 0, consecutiveFailures = 0),
            )
        }

        val sorted = pending.sortedWith(compareBy<ScanRecord> { it.timestamp }.thenBy { it.gateId }.thenBy { it.id })
        val uploaded = mutableListOf<ScanRecord>()
        val remaining = mutableListOf<ScanRecord>()
        var failures = state.consecutiveFailures
        var lastError: String? = null
        var lastServerNow: Instant? = null
        val remoteRecords = mutableListOf<ScanRecord>()
        var stoppedByFailure = false

        var index = 0
        while (index < sorted.size) {
            val batch = sorted.subList(index, minOf(index + batchSize, sorted.size)).toList()
            if (stoppedByFailure) {
                remaining += batch
                index += batch.size
                continue
            }
            try {
                val response = transport.upload(batch, now)
                lastServerNow = response.serverNow
                val acceptedSet = response.acceptedIds
                for (record in batch) {
                    val conflict = response.conflicts.firstOrNull { it.id == record.id }
                    when {
                        conflict != null -> uploaded += conflict
                        record.id in acceptedSet -> uploaded += record.copy(syncStatus = SyncStatus.SENT)
                        else -> remaining += record
                    }
                }
                remoteRecords += response.remoteRecords
                remoteRecords += response.conflicts
                failures = 0
                lastError = null
            } catch (e: Exception) {
                failures += 1
                lastError = e.message ?: e::class.simpleName ?: "sync error"
                remaining += batch
                stoppedByFailure = true
            }
            index += batch.size
        }

        val skew = lastServerNow?.let { SyncResolver.detectClockSkew(now, it) }
        val finalState = SyncState(
            lastSyncAt = if (!stoppedByFailure) now else state.lastSyncAt,
            lastError = lastError,
            pendingCount = remaining.size,
            consecutiveFailures = failures,
            clockSkew = skew ?: state.clockSkew,
        )
        return SyncOutcome(
            uploaded = uploaded,
            remaining = remaining,
            remoteRecords = remoteRecords.distinctBy { it.id },
            state = finalState,
        )
    }
}

data class SyncOutcome(
    val uploaded: List<ScanRecord>,
    val remaining: List<ScanRecord>,
    val remoteRecords: List<ScanRecord> = emptyList(),
    val state: SyncState,
)
