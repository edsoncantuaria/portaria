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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.portaria.R
import app.portaria.data.EventInfo
import app.portaria.domain.EventCounters
import app.portaria.domain.ScanRecord
import app.portaria.domain.ScanRecordType
import app.portaria.domain.TicketType
import app.portaria.ui.theme.PortariaTheme
import java.time.ZoneId

/** Relatório do evento: ocupação, tipo, curva por hora, portarias, CSV. */
@Composable
fun ReportScreen(
    event: EventInfo?,
    counters: EventCounters?,
    records: List<ScanRecord>,
    onOpenHistory: () -> Unit,
    onExportCsv: () -> Unit,
    onExportAuditCsv: () -> Unit,
    onCloseEvent: () -> Unit,
    onReopenEvent: () -> Unit,
) {
    val c = PortariaTheme.colors
    var confirmClose by rememberSaveable { mutableStateOf(false) }
    val entered = counters?.entered ?: 0
    val total = counters?.totalGuests ?: 0
    val percent = if (total > 0) entered * 100f / total else 0f
    val entries = records.filter {
        it.type == ScanRecordType.ENTRY || it.type == ScanRecordType.MANUAL_ENTRY
    }
    val byHour = entries.groupBy {
        it.timestamp.atZone(ZoneId.systemDefault()).hour
    }.toSortedMap()
    val peakHour = byHour.maxByOrNull { it.value.size }?.key
    val maxHourCount = byHour.values.maxOfOrNull { it.size } ?: 1
    val byGate = counters?.byGate.orEmpty()

    Column(modifier = Modifier.fillMaxSize().background(c.asphalt)) {
        ScreenHeader(
            title = stringResource(R.string.report_title),
            subtitle = event?.let {
                stringResource(
                    R.string.report_subtitle,
                    it.name,
                    formatEventDate(it.startsAt, stringResource(R.string.date_pattern_short)),
                )
            },
            trailing = {
                CatracaChip(
                    text = stringResource(R.string.report_history),
                    selected = false,
                    onClick = onOpenHistory,
                )
            },
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            // Ocupação atual
            ReportCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column {
                        SectionLabel(stringResource(R.string.report_occupancy))
                        Odometer(entered = entered, total = total)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            stringResource(R.string.report_percent, percent),
                            style = MaterialTheme.typography.headlineMedium,
                            color = c.action,
                        )
                        Text(
                            stringResource(R.string.report_still_out, (total - entered).coerceAtLeast(0)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.secondary,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                OccupancyBar(fraction = if (total > 0) entered.toFloat() / total else 0f)
                if ((counters?.duplicateLate ?: 0) > 0) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        stringResource(R.string.report_duplicates, counters!!.duplicateLate),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.warning,
                    )
                }
            }
            Spacer(Modifier.height(14.dp))

            // Dentro × fora por tipo
            ReportCard {
                SectionLabel(stringResource(R.string.report_by_type))
                Spacer(Modifier.height(12.dp))
                val byType = counters?.byType.orEmpty()
                if (byType.isEmpty()) {
                    Text(stringResource(R.string.report_no_guests), style = MaterialTheme.typography.bodyMedium, color = c.secondary)
                } else {
                    TicketType.entries.forEach { type ->
                        val counter = byType[type] ?: return@forEach
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TicketTypeChip(text = type.name, color = c.bone)
                            Text(
                                stringResource(
                                    R.string.report_type_count,
                                    counter.entered,
                                    counter.total,
                                    if (counter.total > 0) counter.entered * 100 / counter.total else 0,
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = c.bone,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        OccupancyBar(
                            fraction = if (counter.total > 0) counter.entered.toFloat() / counter.total else 0f,
                        )
                        Spacer(Modifier.height(14.dp))
                    }
                }
            }
            Spacer(Modifier.height(14.dp))

            // Curva de chegada por hora
            ReportCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SectionLabel(stringResource(R.string.report_curve))
                    if (peakHour != null) {
                        Text(
                            stringResource(R.string.report_peak, peakHour),
                            style = MaterialTheme.typography.labelMedium,
                            color = c.action,
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                if (byHour.isEmpty()) {
                    Text(stringResource(R.string.report_curve_empty), style = MaterialTheme.typography.bodyMedium, color = c.secondary)
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(130.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        byHour.forEach { (hour, list) ->
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                            ) {
                                Text(
                                    list.size.toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = c.bone,
                                )
                                Spacer(Modifier.height(6.dp))
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height((14 + 72f * list.size / maxHourCount).dp)
                                        .background(if (hour == peakHour) c.action else c.bone)
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    stringResource(R.string.report_hour, hour),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.secondary,
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))

            // Portaria A × B
            ReportCard {
                SectionLabel(stringResource(R.string.report_by_gate))
                Spacer(Modifier.height(12.dp))
                if (byGate.isEmpty()) {
                    Text(stringResource(R.string.report_curve_empty), style = MaterialTheme.typography.bodyMedium, color = c.secondary)
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        byGate.entries.sortedBy { it.key }.forEach { (gate, count) ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .border(1.dp, c.hairline, RectangleShape)
                                    .padding(14.dp),
                            ) {
                                SectionLabel(gateLabel(gate))
                                Text(
                                    count.toString(),
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = c.bone,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    stringResource(
                                        R.string.report_gate_share,
                                        if (entered > 0) count * 100f / entered else 0f,
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = c.secondary,
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))

            PrimaryButton(
                text = stringResource(R.string.report_export_csv),
                onClick = onExportCsv,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            SecondaryButton(
                text = stringResource(R.string.report_export_audit),
                onClick = onExportAuditCsv,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            if (event?.closed == true) {
                SecondaryButton(
                    text = stringResource(R.string.report_reopen),
                    onClick = onReopenEvent,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                SecondaryButton(
                    text = stringResource(R.string.report_close),
                    onClick = { confirmClose = true },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (confirmClose) {
        AlertDialog(
            onDismissRequest = { confirmClose = false },
            containerColor = c.slate,
            shape = RectangleShape,
            title = {
                Text(stringResource(R.string.report_close_title), style = MaterialTheme.typography.titleLarge, color = c.bone)
            },
            text = {
                Text(
                    stringResource(R.string.report_close_body, entered, total),
                    style = MaterialTheme.typography.bodyLarge,
                    color = c.secondary,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmClose = false
                    onCloseEvent()
                }) {
                    Text(stringResource(R.string.report_close_confirm).uppercase(), color = c.action)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClose = false }) {
                    Text(stringResource(R.string.manual_cancel).uppercase(), color = c.secondary)
                }
            },
        )
    }
}

@Composable
private fun ReportCard(content: @Composable () -> Unit) {
    val c = PortariaTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, c.hairline, RectangleShape)
            .background(c.slate)
            .padding(16.dp),
    ) {
        content()
    }
}
