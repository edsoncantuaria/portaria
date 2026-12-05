package app.portaria.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.portaria.R
import app.portaria.ui.theme.PortariaTheme

@Composable
fun ListScreen(
    items: List<GuestListItem>,
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
) {
    val c = PortariaTheme.colors
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("ALL") }
    val filtered = items.filter { item ->
        val matchesQuery = query.isBlank() || item.guest.name.contains(query, ignoreCase = true) || item.guest.email.contains(query, ignoreCase = true)
        val matchesFilter = when (filter) {
            "ENTERED" -> item.entered
            "ABSENT" -> !item.entered && !item.guest.canceled && !item.duplicateLate
            "DUPLICATE" -> item.duplicateLate
            else -> true
        }
        matchesQuery && matchesFilter
    }

    Column(modifier = Modifier.fillMaxSize().background(c.asphalt)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_back).uppercase(), color = c.secondary, style = MaterialTheme.typography.labelMedium)
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.list_title),
                style = MaterialTheme.typography.headlineMedium,
                color = c.bone,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "${filtered.size}/${items.size}",
                style = MaterialTheme.typography.labelLarge,
                color = c.secondary,
                maxLines = 1,
            )
        }
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            PortariaTextField(value = query, onValueChange = { query = it }, label = stringResource(R.string.list_search_hint))
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChipLabel(stringResource(R.string.list_filter_all), filter == "ALL") { filter = "ALL" }
                FilterChipLabel(stringResource(R.string.list_filter_entered), filter == "ENTERED") { filter = "ENTERED" }
                FilterChipLabel(stringResource(R.string.list_filter_absent), filter == "ABSENT") { filter = "ABSENT" }
            }
        }
        Spacer(Modifier.height(8.dp))
        if (filtered.isEmpty()) {
            Text(stringResource(R.string.list_empty), style = MaterialTheme.typography.bodyLarge, color = c.secondary, modifier = Modifier.padding(16.dp))
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(filtered, key = { it.guest.ticketId }) { item ->
                    GuestRow(item = item, onClick = { onOpen(item.guest.ticketId) })
                    HorizontalDivider(color = c.hairline)
                }
            }
        }
    }
}

@Composable
private fun FilterChipLabel(text: String, selected: Boolean, onClick: () -> Unit) {
    val c = PortariaTheme.colors
    Box(
        modifier = Modifier
            .border(1.dp, if (selected) c.bone else c.hairline, RectangleShape)
            .background(if (selected) c.slate else c.asphalt)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .heightIn(min = 48.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text.uppercase(), style = MaterialTheme.typography.labelSmall, color = if (selected) c.bone else c.secondary)
    }
}

@Composable
private fun GuestRow(item: GuestListItem, onClick: () -> Unit) {
    val c = PortariaTheme.colors
    val stripe = when {
        item.guest.canceled -> c.invalid
        item.duplicateLate -> c.warning
        item.entered -> c.valid
        else -> c.hairline
    }
    val stateLabel = when {
        item.guest.canceled -> stringResource(R.string.list_state_canceled)
        item.duplicateLate -> stringResource(R.string.list_state_duplicate)
        item.entered -> stringResource(R.string.list_state_entered)
        else -> stringResource(R.string.list_state_absent)
    }
    // O texto usa tons de leitura; a faixa lateral (stripe) é decorativa e pode ser mais fraca.
    val stateColor = when {
        item.guest.canceled -> c.invalidText
        item.duplicateLate -> c.warning
        item.entered -> c.valid
        else -> c.secondary
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .height(IntrinsicSize.Min)
            .clickable(onClick = onClick)
            .padding(end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(4.dp).fillMaxHeight().background(stripe))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f).padding(vertical = 10.dp)) {
            Text(item.guest.name, style = MaterialTheme.typography.bodyLarge, color = c.bone, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${item.guest.ticketId} · ${item.guest.type.name}", style = MaterialTheme.typography.labelSmall, color = c.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        Text(stateLabel, style = MaterialTheme.typography.labelSmall, color = stateColor, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
