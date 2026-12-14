package app.portaria.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.portaria.R
import app.portaria.domain.ManualActionResult
import app.portaria.domain.ScanRecord
import app.portaria.domain.ScanRecordType
import app.portaria.ui.theme.PortariaTheme

@Composable
fun DetailScreen(
    ticketId: String?,
    items: List<GuestListItem>,
    records: List<ScanRecord>,
    onBack: () -> Unit,
    onManualCheckIn: (reason: String, (ManualActionResult) -> Unit) -> Unit,
    onUndo: (reason: String, pin: String, (ManualActionResult) -> Unit) -> Unit,
    ticketCode: String? = null,
    onLoadTicketCode: () -> Unit = {},
    eventClosed: Boolean = false,
) {
    val c = PortariaTheme.colors
    val item = items.firstOrNull { it.guest.ticketId == ticketId }
    var showManual by rememberSaveable { mutableStateOf(false) }
    var showUndo by rememberSaveable { mutableStateOf(false) }
    var reason by rememberSaveable { mutableStateOf("") }
    var pin by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var copied by rememberSaveable { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(ticketId) {
        if (ticketId != null) onLoadTicketCode()
    }

    val errReason = stringResource(R.string.manual_error_reason)
    val errPin = stringResource(R.string.undo_error_pin)
    val errAlready = stringResource(R.string.manual_error_already)
    val errNotEntered = stringResource(R.string.undo_error_not_entered)
    fun errorText(code: String): String = when (code.uppercase()) {
        "REASON_REQUIRED" -> errReason
        "SUPERVISOR_PIN_INVALID" -> errPin
        "ALREADY_ENTERED" -> errAlready
        "NOT_ENTERED" -> errNotEntered
        else -> code
    }

    Column(modifier = Modifier.fillMaxSize().background(c.asphalt)) {
        ScreenHeader(
            title = stringResource(R.string.detail_title),
            subtitle = item?.guest?.ticketId,
            onBack = onBack,
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            if (item == null) {
                Text(stringResource(R.string.list_empty), color = c.secondary, style = MaterialTheme.typography.bodyLarge)
                return@Column
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TicketTypeChip(text = item.guest.type.name, color = c.bone)
                Spacer(Modifier.width(10.dp))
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
                    else -> c.secondary
                }
                StateStamp(text = stateLabel, color = stateColor)
            }
            Spacer(Modifier.height(12.dp))
            Text(
                item.guest.name,
                style = MaterialTheme.typography.headlineMedium,
                color = c.bone,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(14.dp))
            DetailLine(stringResource(R.string.detail_ticket), item.guest.ticketId)
            if (item.guest.email.isNotBlank()) {
                DetailLine(stringResource(R.string.detail_email), item.guest.email)
            }
            if (ticketCode != null) {
                Spacer(Modifier.height(10.dp))
                SectionLabel(stringResource(R.string.detail_code))
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, c.hairline, RectangleShape)
                        .background(c.slate)
                        .clickable {
                            clipboard.setText(AnnotatedString(ticketCode))
                            copied = true
                        }
                        .padding(14.dp),
                ) {
                    Column {
                        Text(
                            ticketCode,
                            style = MaterialTheme.typography.labelMedium,
                            color = c.bone,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            stringResource(if (copied) R.string.detail_code_copied else R.string.detail_code_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (copied) c.action else c.secondary,
                        )
                    }
                }
            }
            Spacer(Modifier.height(20.dp))

            if (!eventClosed && !item.entered && !item.guest.canceled) {
                PrimaryButton(
                    text = stringResource(R.string.detail_manual_checkin),
                    onClick = { showManual = true; showUndo = false; error = null },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
            }
            if (!eventClosed && item.entered) {
                SecondaryButton(
                    text = stringResource(R.string.detail_undo),
                    onClick = { showUndo = true; showManual = false; error = null },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
            }

            if (showManual) {
                ActionPanel(title = stringResource(R.string.manual_title)) {
                    PortariaTextField(value = reason, onValueChange = { reason = it }, label = stringResource(R.string.manual_reason_label))
                    if (error != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(error!!, color = c.invalidText, style = MaterialTheme.typography.bodyMedium)
                    }
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton(
                        text = stringResource(R.string.manual_confirm),
                        onClick = {
                            onManualCheckIn(reason) { result ->
                                when (result) {
                                    is ManualActionResult.Accepted -> { showManual = false; reason = ""; error = null }
                                    is ManualActionResult.Rejected -> error = errorText(result.errorCode)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    SecondaryButton(
                        text = stringResource(R.string.manual_cancel),
                        onClick = { showManual = false; error = null },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (showUndo) {
                ActionPanel(title = stringResource(R.string.undo_title)) {
                    PortariaTextField(value = reason, onValueChange = { reason = it }, label = stringResource(R.string.undo_reason_label))
                    Spacer(Modifier.height(10.dp))
                    PortariaTextField(
                        value = pin,
                        onValueChange = { pin = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = stringResource(R.string.undo_pin_label),
                        keyboardType = KeyboardType.NumberPassword,
                        password = true,
                    )
                    if (error != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(error!!, color = c.invalidText, style = MaterialTheme.typography.bodyMedium)
                    }
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton(
                        text = stringResource(R.string.undo_confirm),
                        onClick = {
                            onUndo(reason, pin) { result ->
                                when (result) {
                                    is ManualActionResult.Accepted -> { showUndo = false; reason = ""; pin = ""; error = null }
                                    is ManualActionResult.Rejected -> error = errorText(result.errorCode)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    SecondaryButton(
                        text = stringResource(R.string.undo_cancel),
                        onClick = { showUndo = false; error = null },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(stringResource(R.string.detail_history), style = MaterialTheme.typography.titleLarge, color = c.bone)
            Spacer(Modifier.height(8.dp))
            if (records.isEmpty()) {
                Text(stringResource(R.string.detail_no_history), style = MaterialTheme.typography.bodyMedium, color = c.secondary)
            } else {
                records.sortedByDescending { it.timestamp }.forEach { record ->
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                        Text(
                            recordTypeLabel(record.type),
                            style = MaterialTheme.typography.titleMedium,
                            color = c.bone,
                        )
                        Text(
                            stringResource(
                                R.string.detail_record_meta,
                                formatTime(record.timestamp),
                                gateLabel(record.gateId),
                                record.operator,
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = c.secondary,
                        )
                        if (!record.note.isNullOrBlank()) {
                            Text(record.note ?: "", style = MaterialTheme.typography.bodyMedium, color = c.secondary)
                        }
                    }
                    HorizontalDivider(color = c.hairline)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun recordTypeLabel(type: ScanRecordType): String = stringResource(
    when (type) {
        ScanRecordType.ENTRY -> R.string.record_entry
        ScanRecordType.DUPLICATE_ATTEMPT -> R.string.record_duplicate
        ScanRecordType.INVALID_ATTEMPT -> R.string.record_invalid
        ScanRecordType.MANUAL_ENTRY -> R.string.record_manual
        ScanRecordType.MANUAL_UNDO -> R.string.record_undo
    }
)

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
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, c.hairline, RectangleShape)
            .background(c.slate)
            .padding(16.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = c.bone)
        Spacer(Modifier.height(12.dp))
        content()
    }
    Spacer(Modifier.height(12.dp))
}
