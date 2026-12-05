package app.portaria.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import app.portaria.domain.ManualActionResult
import app.portaria.domain.ScanRecord
import app.portaria.ui.theme.PortariaTheme

@Composable
fun DetailScreen(
    ticketId: String?,
    items: List<GuestListItem>,
    records: List<ScanRecord>,
    onBack: () -> Unit,
    onManualCheckIn: (reason: String, (ManualActionResult) -> Unit) -> Unit,
    onUndo: (reason: String, pin: String, (ManualActionResult) -> Unit) -> Unit,
) {
    val c = PortariaTheme.colors
    val item = items.firstOrNull { it.guest.ticketId == ticketId }
    var showManual by rememberSaveable { mutableStateOf(false) }
    var showUndo by rememberSaveable { mutableStateOf(false) }
    var reason by rememberSaveable { mutableStateOf("") }
    var pin by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(c.asphalt).verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_back).uppercase(), color = c.secondary, style = MaterialTheme.typography.labelMedium)
            }
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.detail_title),
                style = MaterialTheme.typography.headlineMedium,
                color = c.bone,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(16.dp))
        if (item == null) {
            Text(stringResource(R.string.list_empty), color = c.secondary, style = MaterialTheme.typography.bodyLarge)
            return@Column
        }
        Text(item.guest.name, style = MaterialTheme.typography.headlineMedium, color = c.bone)
        Spacer(Modifier.height(8.dp))
        DetailLine(stringResource(R.string.detail_ticket), item.guest.ticketId)
        DetailLine(stringResource(R.string.detail_type), item.guest.type.name)
        DetailLine(stringResource(R.string.detail_email), item.guest.email)
        val stateLabel = when {
            item.guest.canceled -> stringResource(R.string.list_state_canceled)
            item.duplicateLate -> stringResource(R.string.list_state_duplicate)
            item.entered -> stringResource(R.string.list_state_entered)
            else -> stringResource(R.string.list_state_absent)
        }
        DetailLine(stringResource(R.string.detail_status), stateLabel)
        Spacer(Modifier.height(20.dp))

        if (!item.entered && !item.guest.canceled) {
            PrimaryButton(text = stringResource(R.string.detail_manual_checkin), onClick = { showManual = true; showUndo = false; error = null }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
        }
        if (item.entered) {
            SecondaryButton(text = stringResource(R.string.detail_undo), onClick = { showUndo = true; showManual = false; error = null }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
        }

        if (showManual) {
            ActionPanel(title = stringResource(R.string.manual_title)) {
                PortariaTextField(value = reason, onValueChange = { reason = it }, label = stringResource(R.string.manual_reason_label))
                if (error != null) Text(error!!, color = c.invalidText, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(12.dp))
                PrimaryButton(text = stringResource(R.string.manual_confirm), onClick = {
                    onManualCheckIn(reason) { result ->
                        when (result) {
                            is ManualActionResult.Accepted -> { showManual = false; reason = ""; error = null }
                            is ManualActionResult.Rejected -> error = result.errorCode
                        }
                    }
                }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                SecondaryButton(text = stringResource(R.string.manual_cancel), onClick = { showManual = false; error = null }, modifier = Modifier.fillMaxWidth())
            }
        }

        if (showUndo) {
            ActionPanel(title = stringResource(R.string.undo_title)) {
                PortariaTextField(value = reason, onValueChange = { reason = it }, label = stringResource(R.string.undo_reason_label))
                Spacer(Modifier.height(8.dp))
                PortariaTextField(value = pin, onValueChange = { pin = it }, label = stringResource(R.string.undo_pin_label))
                if (error != null) Text(error!!, color = c.invalidText, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(12.dp))
                PrimaryButton(text = stringResource(R.string.undo_confirm), onClick = {
                    onUndo(reason, pin) { result ->
                        when (result) {
                            is ManualActionResult.Accepted -> { showUndo = false; reason = ""; pin = ""; error = null }
                            is ManualActionResult.Rejected -> error = result.errorCode
                        }
                    }
                }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                SecondaryButton(text = stringResource(R.string.undo_cancel), onClick = { showUndo = false; error = null }, modifier = Modifier.fillMaxWidth())
            }
        }

        Spacer(Modifier.height(20.dp))
        Text(stringResource(R.string.detail_history), style = MaterialTheme.typography.titleLarge, color = c.bone)
        Spacer(Modifier.height(8.dp))
        if (records.isEmpty()) {
            Text(stringResource(R.string.detail_no_history), style = MaterialTheme.typography.bodyMedium, color = c.secondary)
        } else {
            records.forEach { record ->
                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    Text(record.type.name, style = MaterialTheme.typography.labelLarge, color = c.bone)
                    Text("${formatTime(record.timestamp)} · ${record.gateId} · ${record.operator}", style = MaterialTheme.typography.labelSmall, color = c.secondary)
                    if (!record.note.isNullOrBlank()) {
                        Text(record.note ?: "", style = MaterialTheme.typography.bodyMedium, color = c.secondary)
                    }
                }
                HorizontalDivider(color = c.hairline)
            }
        }
    }
}

@Composable
internal fun DetailLine(label: String, value: String) {
    val c = PortariaTheme.colors
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = c.secondary)
        Text(value, style = MaterialTheme.typography.bodyLarge, color = c.bone)
    }
}

@Composable
private fun ActionPanel(title: String, content: @Composable () -> Unit) {
    val c = PortariaTheme.colors
    Column(modifier = Modifier.fillMaxWidth().border(2.dp, c.hairline, RectangleShape).background(c.slate).padding(16.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = c.bone)
        Spacer(Modifier.height(12.dp))
        content()
    }
}
