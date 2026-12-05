package app.portaria.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import app.portaria.R
import app.portaria.domain.ManualActionResult
import app.portaria.domain.ReadOutcome
import app.portaria.domain.ScanDecision
import app.portaria.domain.ScanRecord
import app.portaria.domain.ValidationReason
import app.portaria.ui.theme.PortariaTheme
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun ScanScreen(
    eventName: String,
    entered: Int,
    total: Int,
    pending: Int,
    scanState: ScanUiState,
    onScan: (String) -> Unit,
    onDismissResult: () -> Unit,
    onOpenList: () -> Unit,
    onOpenSync: () -> Unit,
    onOpenSettings: () -> Unit,
    permissionGrantedOverride: Boolean? = null,
    cameraContent: (@Composable (Modifier) -> Unit)? = null,
) {
    if (permissionGrantedOverride != null) {
        ScanScreenContent(
            eventName = eventName,
            entered = entered,
            total = total,
            pending = pending,
            scanState = scanState,
            onScan = onScan,
            onDismissResult = onDismissResult,
            onOpenList = onOpenList,
            onOpenSync = onOpenSync,
            onOpenSettings = onOpenSettings,
            hasCameraPermission = permissionGrantedOverride,
            onRequestPermission = {},
            cameraContent = cameraContent,
        )
        return
    }

    var hasCameraPermission by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPermission = granted
    }
    LaunchedEffect(Unit) {
        permissionLauncher.launch(Manifest.permission.CAMERA)
    }
    ScanScreenContent(
        eventName = eventName,
        entered = entered,
        total = total,
        pending = pending,
        scanState = scanState,
        onScan = onScan,
        onDismissResult = onDismissResult,
        onOpenList = onOpenList,
        onOpenSync = onOpenSync,
        onOpenSettings = onOpenSettings,
        hasCameraPermission = hasCameraPermission,
        onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
        cameraContent = cameraContent,
    )
}

@Composable
private fun ScanScreenContent(
    eventName: String,
    entered: Int,
    total: Int,
    pending: Int,
    scanState: ScanUiState,
    onScan: (String) -> Unit,
    onDismissResult: () -> Unit,
    onOpenList: () -> Unit,
    onOpenSync: () -> Unit,
    onOpenSettings: () -> Unit,
    hasCameraPermission: Boolean,
    onRequestPermission: () -> Unit,
    cameraContent: (@Composable (Modifier) -> Unit)?,
) {
    val c = PortariaTheme.colors
    var showManual by rememberSaveable { mutableStateOf(false) }
    var manualQr by rememberSaveable { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().background(c.asphalt).verticalScroll(rememberScrollState())) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(eventName.uppercase(), style = MaterialTheme.typography.titleLarge, color = c.bone, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(stringResource(R.string.scan_counter, entered, total), style = MaterialTheme.typography.headlineLarge, color = c.bone, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            TextButton(onClick = onOpenSettings, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.nav_settings).uppercase(), color = c.secondary, style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
        }
        Row(modifier = Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            val syncLabel = if (pending > 0) stringResource(R.string.scan_sync_offline, pending) else stringResource(R.string.scan_sync_synced)
            StatusStamp(text = syncLabel, color = if (pending > 0) c.warning else c.valid, onClick = onOpenSync)
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
                .padding(16.dp)
                .border(2.dp, c.hairline, RectangleShape)
                .background(c.slate),
            contentAlignment = Alignment.Center,
        ) {
            if (hasCameraPermission) {
                if (cameraContent != null) {
                    cameraContent(Modifier.fillMaxSize())
                } else {
                    CameraScanner(
                        onQr = onScan,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                ScanFrame(modifier = Modifier.matchParentSize())
            } else {
                CameraPermissionBlock(onRequest = onRequestPermission)
            }
        }

        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SecondaryButton(text = stringResource(R.string.scan_button_search), onClick = { showManual = !showManual }, modifier = Modifier.fillMaxWidth())
            if (showManual) {
                PortariaTextField(value = manualQr, onValueChange = { manualQr = it }, label = stringResource(R.string.scan_manual_search_hint))
                PrimaryButton(text = stringResource(R.string.scan_title), onClick = { if (manualQr.isNotBlank()) onScan(manualQr.trim()) }, modifier = Modifier.fillMaxWidth())
            }
            SecondaryButton(text = stringResource(R.string.nav_list), onClick = onOpenList, modifier = Modifier.fillMaxWidth())
        }
    }

    if (scanState.showResult && scanState.lastDecision != null) {
        ResultOverlay(decision = scanState.lastDecision, onDismiss = onDismissResult)
    }
}

@Composable
private fun StatusStamp(text: String, color: androidx.compose.ui.graphics.Color, onClick: () -> Unit) {
    val c = PortariaTheme.colors
    Box(
        modifier = Modifier
            .border(1.dp, color, RectangleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(text.uppercase(), style = MaterialTheme.typography.labelMedium, color = color)
    }
}

@Composable
private fun ScanFrame(modifier: Modifier = Modifier) {
    val c = PortariaTheme.colors
    val cd = stringResource(R.string.cd_scan_frame)
    Box(modifier = modifier.semantics { contentDescription = cd }) {
        val corner = 28.dp
        val stroke = 3.dp
        // top-left
        Box(Modifier.align(Alignment.TopStart).padding(24.dp).size(corner, stroke).background(c.bone))
        Box(Modifier.align(Alignment.TopStart).padding(24.dp).size(stroke, corner).background(c.bone))
        // top-right
        Box(Modifier.align(Alignment.TopEnd).padding(24.dp).size(corner, stroke).background(c.bone))
        Box(Modifier.align(Alignment.TopEnd).padding(24.dp).size(stroke, corner).background(c.bone))
        // bottom-left
        Box(Modifier.align(Alignment.BottomStart).padding(24.dp).size(corner, stroke).background(c.bone))
        Box(Modifier.align(Alignment.BottomStart).padding(24.dp).size(stroke, corner).background(c.bone))
        // bottom-right
        Box(Modifier.align(Alignment.BottomEnd).padding(24.dp).size(corner, stroke).background(c.bone))
        Box(Modifier.align(Alignment.BottomEnd).padding(24.dp).size(stroke, corner).background(c.bone))
    }
}

@Composable
private fun CameraPermissionBlock(onRequest: () -> Unit) {
    val c = PortariaTheme.colors
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start,
    ) {
        Text(stringResource(R.string.scan_camera_permission_title), style = MaterialTheme.typography.headlineMedium, color = c.bone)
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.scan_camera_permission_body), style = MaterialTheme.typography.bodyLarge, color = c.secondary)
        Spacer(Modifier.height(20.dp))
        PrimaryButton(text = stringResource(R.string.scan_camera_permission_button), onClick = onRequest)
    }
}

@Composable
fun ResultOverlay(decision: ScanDecision, onDismiss: () -> Unit) {
    val c = PortariaTheme.colors
    val context = LocalContext.current
    val (labelRes, color, iconColor) = when (decision.outcome) {
        ReadOutcome.VALID -> Triple(R.string.result_valid, c.valid, c.validOnFilled)
        ReadOutcome.ALREADY_USED -> Triple(R.string.result_already_used, c.warning, c.asphalt)
        ReadOutcome.INVALID -> Triple(R.string.result_invalid, c.invalid, c.asphalt)
    }
    val reasonText = when (decision.reason) {
        ValidationReason.FORMATO_INVALIDO -> stringResource(R.string.result_reason_format)
        ValidationReason.ASSINATURA_INVALIDA -> stringResource(R.string.result_reason_signature)
        ValidationReason.EVENTO_ERRADO -> stringResource(R.string.result_reason_wrong_event)
        ValidationReason.TIPO_DESCONHECIDO -> stringResource(R.string.result_reason_unknown_type)
        ValidationReason.CANCELADO -> stringResource(R.string.result_reason_canceled)
        ValidationReason.FORA_DA_JANELA -> stringResource(R.string.result_reason_window)
        ValidationReason.JA_USADO -> stringResource(R.string.result_reason_already_used)
        ValidationReason.OK -> stringResource(R.string.result_valid)
    }

    LaunchedEffect(decision) {
        vibrateForResult(context, decision.outcome)
    }

    val guestName = decision.guestName.orEmpty()
    val ticketTypeName = decision.ticketType?.name.orEmpty()
    val ticketId = decision.ticketId.orEmpty()
    val a11y = when (decision.outcome) {
        ReadOutcome.VALID -> stringResource(R.string.a11y_valid, guestName, ticketTypeName)
        ReadOutcome.ALREADY_USED -> stringResource(
            R.string.a11y_already_used,
            guestName,
            ticketTypeName,
            formatTimeHm(decision.firstReadAt),
            decision.firstReadGate.orEmpty(),
        )
        ReadOutcome.INVALID -> stringResource(R.string.a11y_invalid, reasonText)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.asphalt)
            .clickable(onClick = onDismiss)
            .semantics { contentDescription = a11y },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(color)
                    .padding(horizontal = 20.dp, vertical = 24.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    when (decision.outcome) {
                        ReadOutcome.VALID -> ResultIconValid(color = iconColor)
                        ReadOutcome.ALREADY_USED -> ResultIconAlreadyUsed(color = iconColor)
                        ReadOutcome.INVALID -> ResultIconInvalid(color = iconColor)
                    }
                    StatusHeadline(
                        text = stringResource(labelRes),
                        color = iconColor,
                    )
                }
            }
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                if (guestName.isNotBlank()) {
                    Text(guestName, style = MaterialTheme.typography.headlineMedium, color = c.bone)
                    Spacer(Modifier.height(12.dp))
                }
                if (ticketTypeName.isNotBlank()) {
                    TicketTypeChip(text = ticketTypeName, color = c.secondary)
                    Spacer(Modifier.height(12.dp))
                }
                if (ticketId.isNotBlank()) {
                    Text(ticketId, style = MaterialTheme.typography.labelMedium, color = c.secondary)
                    Spacer(Modifier.height(12.dp))
                }
                if (decision.outcome == ReadOutcome.ALREADY_USED && decision.firstReadAt != null) {
                    Text(
                        stringResource(R.string.result_first_read, formatTimeHm(decision.firstReadAt), decision.firstReadGate.orEmpty()),
                        style = MaterialTheme.typography.bodyLarge,
                        color = c.warning,
                    )
                    Spacer(Modifier.height(12.dp))
                }
                if (decision.outcome == ReadOutcome.INVALID) {
                    Text(reasonText, style = MaterialTheme.typography.bodyLarge, color = c.invalidText)
                    Spacer(Modifier.height(12.dp))
                }
                Spacer(Modifier.height(24.dp))
                Text(stringResource(R.string.result_tap_to_close), style = MaterialTheme.typography.bodyMedium, color = c.secondary)
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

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
private fun DetailLine(label: String, value: String) {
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

@Composable
fun SyncScreen(
    pending: Int,
    lastSyncEpochMs: Long,
    lastError: String?,
    clockSkewMinutes: Long,
    onBack: () -> Unit,
    onSyncNow: () -> Unit,
) {
    val c = PortariaTheme.colors
    Column(modifier = Modifier.fillMaxSize().background(c.asphalt).verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_back).uppercase(), color = c.secondary, style = MaterialTheme.typography.labelMedium)
            }
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.sync_title),
                style = MaterialTheme.typography.headlineMedium,
                color = c.bone,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(20.dp))
        DetailLine(stringResource(R.string.sync_pending), pending.toString())
        val last = if (lastSyncEpochMs <= 0L) stringResource(R.string.sync_never) else formatTime(Instant.ofEpochMilli(lastSyncEpochMs))
        DetailLine(stringResource(R.string.sync_last), last)
        if (clockSkewMinutes != 0L) {
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.sync_clock_skew, "${clockSkewMinutes} min"), color = c.warning, style = MaterialTheme.typography.bodyMedium)
        }
        if (!lastError.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.sync_error, lastError), color = c.invalidText, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(24.dp))
        PrimaryButton(text = stringResource(R.string.sync_force), onClick = onSyncNow, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
fun SettingsScreen(
    sound: Boolean,
    vibration: Boolean,
    largeFont: Boolean,
    onBack: () -> Unit,
    onSound: (Boolean) -> Unit,
    onVibration: (Boolean) -> Unit,
    onLargeFont: (Boolean) -> Unit,
) {
    val c = PortariaTheme.colors
    Column(modifier = Modifier.fillMaxSize().background(c.asphalt).verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_back).uppercase(), color = c.secondary, style = MaterialTheme.typography.labelMedium)
            }
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                color = c.bone,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(20.dp))
        SettingToggle(stringResource(R.string.settings_sound), sound, onSound)
        SettingToggle(stringResource(R.string.settings_vibration), vibration, onVibration)
        SettingToggle(stringResource(R.string.settings_large_font), largeFont, onLargeFont)
        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.settings_about), style = MaterialTheme.typography.titleLarge, color = c.bone)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.settings_version, app.portaria.BuildConfig.VERSION_NAME), style = MaterialTheme.typography.bodyMedium, color = c.secondary)
    }
}

@Composable
private fun SettingToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val c = PortariaTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable { onChange(!checked) }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = c.bone)
        Box(
            modifier = Modifier
                .border(2.dp, if (checked) c.valid else c.hairline, RectangleShape)
                .background(if (checked) c.valid else c.slate)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = if (checked) stringResource(R.string.toggle_on) else stringResource(R.string.toggle_off),
                style = MaterialTheme.typography.labelLarge,
                color = if (checked) c.validOnFilled else c.secondary,
            )
        }
    }
}

fun formatTime(instant: Instant?): String {
    if (instant == null) return ""
    val fmt = DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault())
    return fmt.format(instant)
}

fun formatTimeHm(instant: Instant?): String {
    if (instant == null) return ""
    val fmt = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault())
    return fmt.format(instant)
}

fun vibrateForResult(context: Context, outcome: ReadOutcome) {
    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
        vm.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }
    val effect = when (outcome) {
        ReadOutcome.VALID -> VibrationEffect.createOneShot(120, VibrationEffect.DEFAULT_AMPLITUDE)
        ReadOutcome.ALREADY_USED -> VibrationEffect.createWaveform(longArrayOf(0, 120, 80, 120), -1)
        ReadOutcome.INVALID -> VibrationEffect.createOneShot(450, VibrationEffect.DEFAULT_AMPLITUDE)
    }
    vibrator.vibrate(effect)
}

@Composable
fun LoginScreen(onLogin: (String, String, String, (Boolean) -> Unit) -> Unit) {
    val colors = PortariaTheme.colors
    var pin by rememberSaveable { mutableStateOf("") }
    var operator by rememberSaveable { mutableStateOf("") }
    var gate by rememberSaveable { mutableStateOf("GATE-A") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val errRequired = stringResource(R.string.login_error_required)
    val errInvalid = stringResource(R.string.login_error_invalid)
    val errOperator = stringResource(R.string.select_error_operator)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.asphalt)
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(stringResource(R.string.login_title), style = MaterialTheme.typography.displayMedium, color = colors.bone)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.login_subtitle), style = MaterialTheme.typography.bodyLarge, color = colors.secondary)
        Spacer(Modifier.height(32.dp))
        FieldLabel(stringResource(R.string.login_pin_label))
        PortariaTextField(value = pin, onValueChange = { pin = it }, label = stringResource(R.string.login_pin_label))
        Spacer(Modifier.height(16.dp))
        FieldLabel(stringResource(R.string.select_operator_label))
        PortariaTextField(value = operator, onValueChange = { operator = it }, label = stringResource(R.string.select_operator_hint))
        Spacer(Modifier.height(16.dp))
        FieldLabel(stringResource(R.string.select_gate_label))
        PortariaTextField(value = gate, onValueChange = { gate = it }, label = stringResource(R.string.select_gate_label))
        if (error != null) {
            Spacer(Modifier.height(12.dp))
            Text(error!!, color = colors.invalidText, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(24.dp))
        PrimaryButton(text = stringResource(R.string.login_button), onClick = {
            when {
                pin.isBlank() -> error = errRequired
                operator.isBlank() -> error = errOperator
                else -> onLogin(pin, operator.trim(), gate.trim().ifBlank { "GATE-A" }) { ok ->
                    error = if (ok) null else errInvalid
                }
            }
        }, modifier = Modifier.fillMaxWidth())
    }
}
