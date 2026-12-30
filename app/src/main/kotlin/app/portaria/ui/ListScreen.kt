package app.portaria.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import app.portaria.domain.GuestSearch
import app.portaria.domain.ReadOutcome
import app.portaria.domain.TicketType
import app.portaria.ui.theme.PortariaTheme
import java.time.Instant

@Composable
fun ListScreen(
    items: List<GuestListItem>,
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
    gateId: String = "GATE-A",
    enteredCount: Int = items.count { it.entered },
    onWalkIn: () -> Unit = {},
    onImportCsv: () -> Unit = {},
    showBack: Boolean = false,
) {
    val c = PortariaTheme.colors
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("ALL") }
    var typeFilter by rememberSaveable { mutableStateOf("ALL") }
    val presentTypes = TicketType.entries.filter { type -> items.any { it.guest.type == type } }
    val filtered = items.filter { item ->
        val matchesQuery = GuestSearch.matches(item.guest, query) ||
            GuestSearch.normalize(item.guest.ticketId).contains(GuestSearch.normalize(query))
        val matchesFilter = when (filter) {
            "ENTERED" -> item.entered
            "ABSENT" -> !item.entered && !item.guest.canceled && !item.duplicateLate
            "DUPLICATE" -> item.duplicateLate
            "CANCELED" -> item.guest.canceled
            else -> true
        }
        val matchesType = typeFilter == "ALL" || item.guest.type.name == typeFilter
        matchesQuery && matchesFilter && matchesType
    }

    Column(modifier = Modifier.fillMaxSize().background(c.bg)) {
        ScreenHeader(
            title = stringResource(R.string.list_title),
            subtitle = stringResource(
                R.string.list_subtitle,
                enteredCount,
                items.size,
                filtered.size,
                gateLabel(gateId),
            ),
            onBack = if (showBack) onBack else null,
            trailing = {
                SelectChip(text = stringResource(R.string.list_walk_in), selected = false, onClick = onWalkIn)
            },
        )
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            PortariaTextField(
                value = query,
                onValueChange = { query = it },
                label = stringResource(R.string.list_search_hint),
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SelectChip(stringResource(R.string.list_filter_all), filter == "ALL") { filter = "ALL" }
                SelectChip(stringResource(R.string.list_filter_entered), filter == "ENTERED") { filter = "ENTERED" }
                SelectChip(stringResource(R.string.list_filter_absent), filter == "ABSENT") { filter = "ABSENT" }
                SelectChip(stringResource(R.string.list_filter_duplicate), filter == "DUPLICATE") { filter = "DUPLICATE" }
                SelectChip(stringResource(R.string.list_filter_canceled), filter == "CANCELED") { filter = "CANCELED" }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SectionLabel(stringResource(R.string.list_filter_type))
                SelectChip(stringResource(R.string.list_filter_all), typeFilter == "ALL") { typeFilter = "ALL" }
                presentTypes.forEach { type ->
                    SelectChip(type.name, typeFilter == type.name) { typeFilter = type.name }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        if (items.isEmpty()) {
            EmptyBlock(
                title = stringResource(R.string.list_empty_title),
                body = stringResource(R.string.list_empty_body),
                actions = listOf(
                    EmptyAction(stringResource(R.string.list_walk_in_cta), onWalkIn),
                    EmptyAction(stringResource(R.string.import_csv_cta), onImportCsv),
                ),
            )
        } else if (filtered.isEmpty()) {
            EmptyBlock(
                title = stringResource(R.string.list_empty),
                body = stringResource(R.string.list_empty_search_body),
            )
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(filtered, key = { it.guest.ticketId }) { item ->
                    GuestRow(item = item, onClick = { onOpen(item.guest.ticketId) })
                    HorizontalDivider(color = c.line, modifier = Modifier.padding(start = 16.dp))
                }
            }
        }
    }
}

@Composable
private fun GuestRow(item: GuestListItem, onClick: () -> Unit) {
    val c = PortariaTheme.colors
    val stripe = when {
        item.guest.canceled -> c.invalid
        item.duplicateLate -> c.warning
        item.entered -> c.valid
        else -> c.line
    }
    val stateLabel = when {
        item.guest.canceled -> stringResource(R.string.list_state_canceled)
        item.duplicateLate -> stringResource(R.string.list_state_duplicate)
        item.entered -> stringResource(R.string.list_state_entered)
        else -> stringResource(R.string.list_state_absent)
    }
    val stateColor = when {
        item.guest.canceled -> c.invalidText
        item.duplicateLate -> c.warning
        item.entered -> c.valid
        else -> c.ink2
    }
    val entryTime = item.lastEntryTime?.let { raw ->
        try {
            formatTimeHm(Instant.parse(raw))
        } catch (_: Exception) {
            null
        }
    }
    val meta = when {
        item.entered && entryTime != null && item.lastEntryGate != null ->
            stringResource(R.string.list_meta_entered, item.guest.ticketId, entryTime, gateLabel(item.lastEntryGate))
        item.guest.email.isNotBlank() ->
            stringResource(R.string.list_meta_email, item.guest.ticketId, item.guest.email)
        else -> item.guest.ticketId
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .height(IntrinsicSize.Min)
            .clickable(onClick = onClick)
            .padding(end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(4.dp).fillMaxHeight().background(stripe))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f).padding(vertical = 10.dp)) {
            Text(item.guest.name, style = MaterialTheme.typography.titleMedium, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(meta, style = MaterialTheme.typography.labelSmall, color = c.ink2, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            TicketTypeChip(text = item.guest.type.name, color = c.ink)
            StateStamp(
                text = stateLabel,
                color = stateColor,
                verdict = when {
                    item.guest.canceled -> ReadOutcome.INVALID
                    item.duplicateLate -> ReadOutcome.ALREADY_USED
                    item.entered -> ReadOutcome.VALID
                    else -> null
                },
            )
        }
    }
}
