package app.portaria.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.portaria.R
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
