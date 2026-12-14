package app.portaria.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.portaria.R
import app.portaria.data.EventInfo
import app.portaria.domain.EventCounters
import app.portaria.domain.TicketType
import app.portaria.ui.theme.PortariaTheme

/** Meus eventos: ativo em andamento + encerrados reais do aparelho. */
@Composable
fun EventsScreen(
    events: List<EventInfo>,
    activeEventId: String,
    counters: EventCounters?,
    gateId: String,
    operatorName: String,
    onBack: () -> Unit,
    onOpenScanner: (EventInfo) -> Unit,
    onOpenReport: (EventInfo) -> Unit,
    onNewEvent: () -> Unit,
) {
    val c = PortariaTheme.colors
    val active = events.firstOrNull { it.eventId == activeEventId }
    val others = events.filter { it.eventId != activeEventId }
    val openOthers = others.filter { !it.closed }
    val closed = others.filter { it.closed }

    Column(modifier = Modifier.fillMaxSize().background(c.asphalt)) {
        ScreenHeader(
            title = stringResource(R.string.events_title),
            subtitle = stringResource(R.string.events_subtitle, gateLabel(gateId), operatorName),
            onBack = onBack,
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.events_active_section).uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = c.action,
                )
                CatracaChip(text = stringResource(R.string.events_new), selected = false, onClick = onNewEvent)
            }
            Spacer(Modifier.height(12.dp))
            if (active == null) {
                EmptyBlock(
                    title = stringResource(R.string.events_empty_title),
                    body = stringResource(R.string.events_empty_body),
                )
            } else {
                ActiveEventCard(
                    event = active,
                    counters = counters,
                    onOpenScanner = { onOpenScanner(active) },
                    onOpenReport = { onOpenReport(active) },
                )
            }

            if (openOthers.isNotEmpty()) {
                Spacer(Modifier.height(24.dp))
                SectionLabel(stringResource(R.string.events_open_section))
                Spacer(Modifier.height(10.dp))
                openOthers.forEach { event ->
                    EventRow(event = event, onClick = { onOpenScanner(event) })
                    Spacer(Modifier.height(10.dp))
                }
            }
            if (closed.isNotEmpty()) {
                Spacer(Modifier.height(24.dp))
                SectionLabel(stringResource(R.string.events_closed_section))
                Spacer(Modifier.height(10.dp))
                closed.forEach { event ->
                    EventRow(event = event, onClick = { onOpenReport(event) })
                    Spacer(Modifier.height(10.dp))
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ActiveEventCard(
    event: EventInfo,
    counters: EventCounters?,
    onOpenScanner: () -> Unit,
    onOpenReport: () -> Unit,
) {
    val c = PortariaTheme.colors
    val entered = counters?.entered ?: 0
    val total = counters?.totalGuests ?: 0
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(2.dp, c.action, RectangleShape)
            .background(c.slate)
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StateStamp(
                text = stringResource(if (event.closed) R.string.events_closed_badge else R.string.events_active_badge),
                color = c.bone,
            )
            Text(event.eventId, style = MaterialTheme.typography.labelSmall, color = c.secondary)
        }
        Spacer(Modifier.height(12.dp))
        Text(event.name, style = MaterialTheme.typography.titleLarge, color = c.bone, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(
                R.string.events_meta,
                formatEventDate(event.startsAt, stringResource(R.string.date_pattern_long)),
                event.venue,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = c.secondary,
        )
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Column {
                SectionLabel(stringResource(R.string.events_entries))
                Odometer(entered = entered, total = total)
            }
            val quotas = TicketType.entries
                .filter { event.quotaFor(it) > 0 }
                .joinToString(" · ") { "${it.name} ${event.quotaFor(it)}" }
            if (quotas.isNotBlank()) {
                Text(quotas, style = MaterialTheme.typography.labelSmall, color = c.secondary)
            }
        }
        Spacer(Modifier.height(12.dp))
        OccupancyBar(fraction = if (total > 0) entered.toFloat() / total else 0f)
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            PrimaryButton(
                text = stringResource(R.string.events_open_scanner),
                onClick = onOpenScanner,
                modifier = Modifier.weight(1f),
            )
            SecondaryButton(
                text = stringResource(R.string.events_open_report),
                onClick = onOpenReport,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun EventRow(event: EventInfo, onClick: () -> Unit) {
    val c = PortariaTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, c.hairline, RectangleShape)
            .background(c.slate)
            .clickable(onClick = onClick)
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StateStamp(
                text = stringResource(if (event.closed) R.string.events_closed_badge else R.string.events_open_badge),
                color = c.secondary,
            )
            Text(event.eventId, style = MaterialTheme.typography.labelSmall, color = c.secondary)
        }
        Spacer(Modifier.height(10.dp))
        Text(event.name, style = MaterialTheme.typography.titleMedium, color = c.bone, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(
                R.string.events_meta,
                formatEventDate(event.startsAt, stringResource(R.string.date_pattern_long)),
                event.venue,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = c.secondary,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(if (event.closed) R.string.events_open_report_arrow else R.string.events_open_scanner_arrow),
            style = MaterialTheme.typography.labelMedium,
            color = c.action,
        )
    }
}
