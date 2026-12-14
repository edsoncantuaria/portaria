package app.portaria.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.portaria.R
import app.portaria.domain.ReadOutcome
import app.portaria.domain.ScanRecord
import app.portaria.domain.ScanRecordType
import app.portaria.domain.SyncStatus
import app.portaria.ui.theme.PortariaTheme
import java.time.ZoneId

/** Linha do tempo: entradas por hora, pico e auditoria de conflitos. */
@Composable
fun HistoryScreen(
    records: List<ScanRecord>,
    guestNames: Map<String, String>,
    onBack: () -> Unit,
) {
    val c = PortariaTheme.colors
    var filter by rememberSaveable { mutableStateOf("ALL") }
    val entries = records.filter {
        it.type == ScanRecordType.ENTRY || it.type == ScanRecordType.MANUAL_ENTRY
    }
    val byHour = entries.groupBy {
        it.timestamp.atZone(ZoneId.systemDefault()).hour
    }.toSortedMap()
    val peakHour = byHour.maxByOrNull { it.value.size }?.key
    val conflicts = records.filter {
        it.syncStatus == SyncStatus.CONFLICT_DUPLICATE_LATE ||
            it.type == ScanRecordType.DUPLICATE_ATTEMPT
    }
    val filtered = when (filter) {
        "CONFLICTS" -> conflicts
        "INVALID" -> records.filter { it.type == ScanRecordType.INVALID_ATTEMPT }
        "MANUAL" -> records.filter {
            it.type == ScanRecordType.MANUAL_ENTRY || it.type == ScanRecordType.MANUAL_UNDO
        }
        else -> records
    }.sortedByDescending { it.timestamp }

    Column(modifier = Modifier.fillMaxSize().background(c.asphalt)) {
        ScreenHeader(
            title = stringResource(R.string.history_title),
            subtitle = stringResource(R.string.history_subtitle, entries.size, conflicts.size),
            onBack = onBack,
        )
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            if (byHour.isNotEmpty()) {
                SectionLabel(stringResource(R.string.history_by_hour))
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    byHour.forEach { (hour, list) ->
                        val isPeak = hour == peakHour
                        CatracaChip(
                            text = stringResource(R.string.history_hour_chip, hour, list.size) +
                                if (isPeak) stringResource(R.string.history_peak_suffix) else "",
                            selected = isPeak,
                            onClick = {},
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CatracaChip(stringResource(R.string.history_filter_all), filter == "ALL") { filter = "ALL" }
                CatracaChip(stringResource(R.string.history_filter_conflicts), filter == "CONFLICTS") { filter = "CONFLICTS" }
                CatracaChip(stringResource(R.string.history_filter_invalid), filter == "INVALID") { filter = "INVALID" }
                CatracaChip(stringResource(R.string.history_filter_manual), filter == "MANUAL") { filter = "MANUAL" }
            }
            Spacer(Modifier.height(10.dp))
        }
        if (filtered.isEmpty()) {
            EmptyBlock(
                title = stringResource(R.string.history_empty_title),
                body = stringResource(R.string.history_empty_body),
            )
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(filtered, key = { it.id }) { record ->
                    HistoryRow(record = record, guestName = record.ticketId?.let { guestNames[it] })
                    HorizontalDivider(color = c.hairline, modifier = Modifier.padding(start = 16.dp))
                }
            }
        }
    }
}

@Composable
private fun HistoryRow(record: ScanRecord, guestName: String?) {
    val c = PortariaTheme.colors
    val stripe = when {
        record.syncStatus == SyncStatus.CONFLICT_DUPLICATE_LATE -> c.warning
        record.outcome == ReadOutcome.VALID -> c.valid
        record.outcome == ReadOutcome.ALREADY_USED -> c.warning
        else -> c.invalid
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .height(IntrinsicSize.Min)
            .padding(end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(4.dp).fillMaxHeight().background(stripe))
        Spacer(Modifier.width(12.dp))
        Text(
            formatTimeHm(record.timestamp),
            style = MaterialTheme.typography.labelMedium,
            color = c.secondary,
            maxLines = 1,
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f).padding(vertical = 10.dp)) {
            Text(
                guestName ?: record.ticketId ?: stringResource(R.string.history_unknown_ticket),
                style = MaterialTheme.typography.titleMedium,
                color = c.bone,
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
                color = c.secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (record.syncStatus == SyncStatus.CONFLICT_DUPLICATE_LATE) {
                Text(
                    stringResource(R.string.history_conflict_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.warning,
                )
            }
        }
        if (record.syncStatus == SyncStatus.PENDING) {
            StateStamp(text = stringResource(R.string.history_pending), color = c.secondary)
        }
    }
}
