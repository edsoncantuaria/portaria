package app.portaria.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.portaria.R
import app.portaria.domain.EventCounters
import app.portaria.domain.ReadOutcome
import app.portaria.domain.TicketType
import app.portaria.ui.theme.PortariaTheme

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
    counters: EventCounters? = null,
    recent: List<RecentEntry> = emptyList(),
    expressMode: Boolean = false,
    onExpressMode: (Boolean) -> Unit = {},
    gateId: String = "GATE-A",
    online: Boolean = true,
    eventClosed: Boolean = false,
    soundEnabled: Boolean = true,
    vibrationEnabled: Boolean = true,
    onOpenHistory: () -> Unit = {},
    permissionGrantedOverride: Boolean? = null,
    cameraContent: (@Composable (Modifier) -> Unit)? = null,
) {
    if (permissionGrantedOverride != null) {
        ScanScreenContent(
            entered = entered,
            total = total,
            scanState = scanState,
            onScan = onScan,
            onDismissResult = onDismissResult,
            onOpenList = onOpenList,
            counters = counters,
            recent = recent,
            expressMode = expressMode,
            onExpressMode = onExpressMode,
            gateId = gateId,
            online = online,
            eventClosed = eventClosed,
            soundEnabled = soundEnabled,
            vibrationEnabled = vibrationEnabled,
            onOpenHistory = onOpenHistory,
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
        entered = entered,
        total = total,
        scanState = scanState,
        onScan = onScan,
        onDismissResult = onDismissResult,
        onOpenList = onOpenList,
        counters = counters,
        recent = recent,
        expressMode = expressMode,
        onExpressMode = onExpressMode,
        gateId = gateId,
        online = online,
        eventClosed = eventClosed,
        soundEnabled = soundEnabled,
        vibrationEnabled = vibrationEnabled,
        onOpenHistory = onOpenHistory,
        hasCameraPermission = hasCameraPermission,
        onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
        cameraContent = cameraContent,
    )
}

@Composable
private fun ScanScreenContent(
    entered: Int,
    total: Int,
    scanState: ScanUiState,
    onScan: (String) -> Unit,
    onDismissResult: () -> Unit,
    onOpenList: () -> Unit,
    counters: EventCounters?,
    recent: List<RecentEntry>,
    expressMode: Boolean,
    onExpressMode: (Boolean) -> Unit,
    gateId: String,
    online: Boolean,
    eventClosed: Boolean,
    soundEnabled: Boolean,
    vibrationEnabled: Boolean,
    onOpenHistory: () -> Unit,
    hasCameraPermission: Boolean,
    onRequestPermission: () -> Unit,
    cameraContent: (@Composable (Modifier) -> Unit)?,
) {
    val c = PortariaTheme.colors
    var showManual by rememberSaveable { mutableStateOf(false) }
    var manualQr by rememberSaveable { mutableStateOf("") }
    var torchOn by rememberSaveable { mutableStateOf(false) }
    var torchAvailable by remember { mutableStateOf(false) }
    var cameraError by rememberSaveable { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().background(c.asphalt)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            if (scanState.showResult && scanState.expressFlash && scanState.lastDecision != null) {
                ExpressFlash(
                    decision = scanState.lastDecision,
                    gateId = gateId,
                    soundEnabled = soundEnabled,
                    vibrationEnabled = vibrationEnabled,
                )
            }
            // Odômetro + faltam + por tipo
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Odometer(entered = entered, total = total)
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        stringResource(R.string.scan_remaining, (total - entered).coerceAtLeast(0)),
                        style = MaterialTheme.typography.titleMedium,
                        color = c.bone,
                        maxLines = 1,
                    )
                    val byType = counters?.byType.orEmpty()
                    val summary = listOf(TicketType.VIP, TicketType.PISTA, TicketType.STAFF, TicketType.MEIA)
                        .mapNotNull { type -> byType[type]?.let { "${type.name} ${it.entered}/${it.total}" } }
                        .joinToString(" · ")
                    if (summary.isNotBlank()) {
                        Text(
                            summary,
                            style = MaterialTheme.typography.labelSmall,
                            color = c.secondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = androidx.compose.ui.text.style.TextAlign.End,
                        )
                    }
                }
            }

            if (eventClosed) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .border(1.dp, c.warning, RectangleShape)
                        .background(c.slate)
                        .padding(14.dp),
                ) {
                    Text(
                        stringResource(R.string.scan_event_closed),
                        style = MaterialTheme.typography.bodyLarge,
                        color = c.bone,
                    )
                }
                Spacer(Modifier.height(12.dp))
            }

            // Padrão × Expresso + info + lanterna
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.border(1.dp, c.hairline, RectangleShape),
                ) {
                    ModeSegment(
                        text = stringResource(R.string.scan_mode_standard),
                        selected = !expressMode,
                    ) { onExpressMode(false) }
                    ModeSegment(
                        text = stringResource(R.string.scan_mode_express),
                        selected = expressMode,
                    ) { onExpressMode(true) }
                }
                Spacer(Modifier.weight(1f))
                InfoButton(
                    title = stringResource(R.string.scan_mode_info_title),
                    body = stringResource(R.string.scan_mode_info_body),
                )
                Spacer(Modifier.width(8.dp))
                val flashCd = stringResource(R.string.cd_flash)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .border(1.dp, if (torchOn) c.action else c.hairline, RectangleShape)
                        .background(if (torchOn) c.slate else c.asphalt)
                        .clickable(enabled = torchAvailable && hasCameraPermission) { torchOn = !torchOn }
                        .semantics { contentDescription = flashCd; role = Role.Button },
                    contentAlignment = Alignment.Center,
                ) {
                    IconFlash(color = if (torchOn) c.action else c.bone)
                }
            }
            Spacer(Modifier.height(12.dp))

            // Viewfinder
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .background(c.slate),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    eventClosed -> {
                        Text(
                            stringResource(R.string.scan_event_closed_short).uppercase(),
                            style = MaterialTheme.typography.headlineMedium,
                            color = c.secondary,
                        )
                    }
                    hasCameraPermission && !cameraError -> {
                        if (cameraContent != null) {
                            cameraContent(Modifier.fillMaxSize())
                        } else {
                            CameraScanner(
                                onQr = onScan,
                                modifier = Modifier.fillMaxSize(),
                                torchOn = torchOn,
                                onTorchAvailable = { torchAvailable = it },
                                onCameraError = { cameraError = true },
                            )
                        }
                        ScanFrame(modifier = Modifier.matchParentSize())
                    }
                    cameraError -> CameraErrorBlock(onRetry = { cameraError = false })
                    else -> CameraPermissionBlock(onRequest = onRequestPermission)
                }
            }

            // Código manual (sem câmera / QR danificado)
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                Text(
                    stringResource(R.string.scan_manual_code).uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = c.secondary,
                    modifier = Modifier
                        .clickable { showManual = !showManual }
                        .padding(8.dp)
                        .heightIn(min = 32.dp),
                )
            }
            if (showManual) {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    PortariaTextField(
                        value = manualQr,
                        onValueChange = { manualQr = it },
                        label = stringResource(R.string.scan_manual_code_hint),
                    )
                    Spacer(Modifier.height(10.dp))
                    SecondaryButton(
                        text = stringResource(R.string.scan_manual_code_button),
                        onClick = { if (manualQr.isNotBlank()) onScan(manualQr.trim()) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }

            // Fita de recentes
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SectionLabel(stringResource(R.string.scan_recent_tape))
                Text(
                    stringResource(R.string.scan_recent_history).uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = c.action,
                    modifier = Modifier
                        .clickable(onClick = onOpenHistory)
                        .padding(8.dp)
                        .heightIn(min = 32.dp),
                )
            }
            if (recent.isEmpty()) {
                Text(
                    stringResource(R.string.scan_recent_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.secondary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            } else {
                recent.take(4).forEach { entry ->
                    RecentRow(entry)
                    HorizontalDivider(color = c.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                }
            }

            Spacer(Modifier.height(14.dp))
            PrimaryButton(
                text = stringResource(R.string.scan_button_search),
                onClick = onOpenList,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            )
            Spacer(Modifier.height(16.dp))
        }

        if (scanState.showResult && !scanState.expressFlash && scanState.lastDecision != null) {
            ResultOverlay(
                decision = scanState.lastDecision,
                onDismiss = onDismissResult,
                gateId = gateId,
                online = online,
                soundEnabled = soundEnabled,
                vibrationEnabled = vibrationEnabled,
            )
        }
    }
}

@Composable
private fun ModeSegment(text: String, selected: Boolean, onClick: () -> Unit) {
    val c = PortariaTheme.colors
    Box(
        modifier = Modifier
            .background(if (selected) c.slate else c.asphalt)
            .clickable(onClick = onClick)
            .semantics { role = Role.Button }
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .heightIn(min = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) c.bone else c.secondary,
            maxLines = 1,
        )
    }
}

@Composable
private fun RecentRow(entry: RecentEntry) {
    val c = PortariaTheme.colors
    val stripe = when (entry.outcome) {
        ReadOutcome.VALID -> c.valid
        ReadOutcome.ALREADY_USED -> c.warning
        ReadOutcome.INVALID -> c.invalid
    }
    val stamp = when (entry.outcome) {
        ReadOutcome.VALID -> stringResource(R.string.tape_valid)
        ReadOutcome.ALREADY_USED -> stringResource(R.string.tape_used)
        ReadOutcome.INVALID -> stringResource(R.string.tape_invalid)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(4.dp).fillMaxHeight().background(stripe))
        Spacer(Modifier.width(12.dp))
        Text(
            formatTimeHm(entry.timestamp),
            style = MaterialTheme.typography.labelMedium,
            color = c.secondary,
            maxLines = 1,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            entry.guestName,
            style = MaterialTheme.typography.bodyLarge,
            color = c.bone,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(vertical = 12.dp),
        )
        if (entry.ticketType != null) {
            TicketTypeChip(text = entry.ticketType.name, color = c.secondary)
            Spacer(Modifier.width(8.dp))
        }
        StateStamp(text = stamp, color = stripe)
    }
}

@Composable
private fun ScanFrame(modifier: Modifier = Modifier) {
    val c = PortariaTheme.colors
    val reduced = rememberReducedMotion()
    val cd = stringResource(R.string.cd_scan_frame)
    Box(modifier = modifier.semantics { contentDescription = cd }) {
        val corner = 34.dp
        val stroke = 4.dp
        val inset = 36.dp
        Box(Modifier.align(Alignment.TopStart).padding(start = inset, top = 28.dp).size(corner, stroke).background(c.bone))
        Box(Modifier.align(Alignment.TopStart).padding(start = inset, top = 28.dp).size(stroke, corner).background(c.bone))
        Box(Modifier.align(Alignment.TopEnd).padding(end = inset, top = 28.dp).size(corner, stroke).background(c.bone))
        Box(Modifier.align(Alignment.TopEnd).padding(end = inset, top = 28.dp).size(stroke, corner).background(c.bone))
        Box(Modifier.align(Alignment.BottomStart).padding(start = inset, bottom = 28.dp).size(corner, stroke).background(c.bone))
        Box(Modifier.align(Alignment.BottomStart).padding(start = inset, bottom = 28.dp).size(stroke, corner).background(c.bone))
        Box(Modifier.align(Alignment.BottomEnd).padding(end = inset, bottom = 28.dp).size(corner, stroke).background(c.bone))
        Box(Modifier.align(Alignment.BottomEnd).padding(end = inset, bottom = 28.dp).size(stroke, corner).background(c.bone))
        // Linha de leitura amarela varrendo o retículo.
        val transition = rememberInfiniteTransition(label = "SCANLINE")
        val fraction by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1800, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "SCANLINE-FRACTION",
        )
        val lineOffset = if (reduced) 120.dp else (36 + fraction * 200).dp
        Box(
            Modifier
                .align(Alignment.TopStart)
                .offset(x = inset, y = lineOffset)
                .fillMaxWidth(0.78f)
                .height(2.dp)
                .background(c.action)
        )
    }
}

@Composable
private fun CameraPermissionBlock(onRequest: () -> Unit) {
    val c = PortariaTheme.colors
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(stringResource(R.string.scan_camera_permission_title), style = MaterialTheme.typography.headlineMedium, color = c.bone)
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.scan_camera_permission_body), style = MaterialTheme.typography.bodyLarge, color = c.secondary)
        Spacer(Modifier.height(20.dp))
        PrimaryButton(text = stringResource(R.string.scan_camera_permission_button), onClick = onRequest)
    }
}

@Composable
private fun CameraErrorBlock(onRetry: () -> Unit) {
    val c = PortariaTheme.colors
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(stringResource(R.string.scan_camera_error_title), style = MaterialTheme.typography.headlineMedium, color = c.bone)
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.scan_camera_error_body), style = MaterialTheme.typography.bodyLarge, color = c.secondary)
        Spacer(Modifier.height(20.dp))
        PrimaryButton(text = stringResource(R.string.scan_camera_error_retry), onClick = onRetry)
    }
}
