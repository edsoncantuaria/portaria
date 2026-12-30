package app.portaria.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.portaria.R
import app.portaria.domain.ScanRecord
import app.portaria.domain.SyncStatus
import app.portaria.ui.theme.PortariaTheme
import java.time.Instant

/** Sync/offline: fila imutável pendente, envio manual, deriva e regra. */
@Composable
fun SyncScreen(
    pending: Int,
    lastSyncEpochMs: Long,
    lastError: String?,
    clockSkewMinutes: Long,
    onBack: () -> Unit,
    onSyncNow: () -> Unit,
    online: Boolean = true,
    pendingRecords: List<ScanRecord> = emptyList(),
    guestNames: Map<String, String> = emptyMap(),
    showBack: Boolean = true,
) {
    val c = PortariaTheme.colors
    Column(modifier = Modifier.fillMaxSize().background(c.bg)) {
        ScreenHeader(
            title = stringResource(R.string.sync_title),
            subtitle = stringResource(if (online) R.string.sync_subtitle_online else R.string.sync_subtitle_offline),
            onBack = if (showBack) onBack else null,
            trailing = {
                InfoButton(
                    title = stringResource(R.string.sync_rule_title),
                    body = stringResource(R.string.sync_rule_body),
                )
            },
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            SyncContent(pending, lastSyncEpochMs, lastError, clockSkewMinutes, onSyncNow, online, pendingRecords, guestNames)
        }
    }
}

/** Fila, envio manual e estado do sync, sem rolagem própria. */
@Composable
fun SyncContent(
    pending: Int,
    lastSyncEpochMs: Long,
    lastError: String?,
    clockSkewMinutes: Long,
    onSyncNow: () -> Unit,
    online: Boolean = true,
    pendingRecords: List<ScanRecord> = emptyList(),
    guestNames: Map<String, String> = emptyMap(),
) {
    val c = PortariaTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Column {
                SectionLabel(stringResource(R.string.sync_pending))
                Text(
                    pending.toString(),
                    style = MaterialTheme.typography.displayMedium,
                    color = c.ink,
                )
            }
            StateStamp(
                text = stringResource(if (online) R.string.sync_online_badge else R.string.sync_offline_badge),
                color = if (online) c.ink else c.accent,
            )
        }
        Spacer(Modifier.height(10.dp))
        val last = if (lastSyncEpochMs <= 0L) {
            stringResource(R.string.sync_never)
        } else {
            formatTime(Instant.ofEpochMilli(lastSyncEpochMs))
        }
        DetailLine(stringResource(R.string.sync_last), last)
        if (clockSkewMinutes != 0L) {
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .panel(c.accentDeep, c.accentSoft)
                    .padding(14.dp),
            ) {
                Text(
                    stringResource(R.string.sync_clock_skew, "${clockSkewMinutes} min"),
                    color = c.ink,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
        if (!lastError.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .panel(c.accentDeep, c.accentSoft)
                    .padding(14.dp),
            ) {
                Text(
                    stringResource(R.string.sync_error, lastError),
                    color = c.ink,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        PrimaryButton(
            text = stringResource(R.string.sync_force),
            onClick = onSyncNow,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.sync_idempotent),
            style = MaterialTheme.typography.bodyMedium,
            color = c.ink2,
        )

        Spacer(Modifier.height(24.dp))
        SectionLabel(stringResource(R.string.sync_queue))
        Spacer(Modifier.height(8.dp))
        val queue = pendingRecords.filter { it.syncStatus == SyncStatus.PENDING }.sortedBy { it.timestamp }
        if (queue.isEmpty()) {
            Text(
                stringResource(R.string.sync_queue_empty),
                style = MaterialTheme.typography.bodyLarge,
                color = c.ink2,
            )
        } else {
            queue.forEach { record ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        formatTimeHm(record.timestamp),
                        style = MaterialTheme.typography.labelMedium,
                        color = c.ink2,
                    )
                    Spacer(Modifier.padding(horizontal = 6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            record.ticketId?.let { guestNames[it] } ?: record.ticketId
                                ?: stringResource(R.string.history_unknown_ticket),
                            style = MaterialTheme.typography.titleMedium,
                            color = c.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            stringResource(
                                R.string.history_meta,
                                recordTypeLabel(record.type),
                                gateLabel(record.gateId),
                                record.operator,
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = c.ink2,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    StateStamp(text = stringResource(R.string.history_pending), color = c.ink2)
                }
                HorizontalDivider(color = c.line)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
