package app.portaria

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.portaria.data.DemoLoginResult
import app.portaria.data.SimulatedRemote
import app.portaria.domain.EntryStateResolver
import app.portaria.domain.ManualActionResult
import app.portaria.domain.ReadOutcome
import app.portaria.domain.ScanDecision
import app.portaria.domain.ValidationReason
import app.portaria.ui.GuestListItem
import app.portaria.ui.DetailScreen
import app.portaria.ui.FieldLabel
import app.portaria.ui.ListScreen
import app.portaria.ui.MainViewModel
import app.portaria.ui.PortariaTextField
import app.portaria.ui.PrimaryButton
import app.portaria.ui.ScanScreen
import app.portaria.ui.SettingsScreen
import app.portaria.ui.SyncScreen
import app.portaria.ui.theme.PortariaTheme
import app.portaria.ui.theme.PortariaThemeContent
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels {
        MainViewModel.factory((application as PortariaApp).container.repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val settings by viewModel.settings.collectAsState()
            PortariaThemeContent(darkTheme = true) {
                PortariaRoot(viewModel)
            }
        }
    }
}

private enum class Screen { LOGIN, SCAN, LIST, SYNC, SETTINGS, DETAIL }

@Composable
fun PortariaRoot(vm: MainViewModel) {
    val settings by vm.settings.collectAsState()
    val counters by vm.counters.collectAsState()
    val pending by vm.pendingCount.collectAsState()
    val scanState by vm.scanState.collectAsState()
    val items by vm.guestItems.collectAsState()
    val records by vm.records.collectAsState()

    var screen by rememberSaveable { mutableStateOf(Screen.LOGIN) }
    var selectedTicketId by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(settings.loggedIn) {
        if (settings.loggedIn && screen == Screen.LOGIN) screen = Screen.SCAN
    }

    val colors = PortariaTheme.colors
    Surface(modifier = Modifier.fillMaxSize(), color = colors.asphalt) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (screen) {
                Screen.LOGIN -> LoginScreen(
                    onLogin = { pin, operator, gate, report ->
                        vm.login(pin, operator, gate) { ok -> report(ok) }
                    }
                )
                Screen.SCAN -> ScanScreen(
                    eventName = SimulatedRemote.EVENT_NAME,
                    entered = counters?.entered ?: 0,
                    total = counters?.totalGuests ?: 0,
                    pending = pending,
                    scanState = scanState,
                    onScan = { vm.onQrScanned(it) },
                    onDismissResult = { vm.dismissResult() },
                    onOpenList = { screen = Screen.LIST },
                    onOpenSync = { screen = Screen.SYNC },
                    onOpenSettings = { screen = Screen.SETTINGS },
                )
                Screen.LIST -> ListScreen(
                    items = items,
                    onBack = { screen = Screen.SCAN },
                    onOpen = { ticketId -> selectedTicketId = ticketId; screen = Screen.DETAIL },
                )
                Screen.DETAIL -> DetailScreen(
                    ticketId = selectedTicketId,
                    items = items,
                    records = records.filter { it.ticketId == selectedTicketId },
                    onBack = { screen = Screen.LIST },
                    onManualCheckIn = { reason, done -> selectedTicketId?.let { vm.manualCheckIn(it, reason, done) } },
                    onUndo = { reason, pin, done -> selectedTicketId?.let { vm.undoEntry(it, reason, pin, done) } },
                )
                Screen.SYNC -> SyncScreen(
                    pending = pending,
                    lastSyncEpochMs = settings.lastSyncEpochMs,
                    lastError = settings.lastSyncError,
                    clockSkewMinutes = settings.clockSkewMinutes,
                    onBack = { screen = Screen.SCAN },
                    onSyncNow = { vm.syncNow() },
                )
                Screen.SETTINGS -> SettingsScreen(
                    sound = settings.soundEnabled,
                    vibration = settings.vibrationEnabled,
                    largeFont = settings.largeFont,
                    onBack = { screen = Screen.SCAN },
                    onSound = vm::setSound,
                    onVibration = vm::setVibration,
                    onLargeFont = vm::setLargeFont,
                )
            }
        }
    }
}

@Composable
private fun LoginScreen(onLogin: (String, String, String, (Boolean) -> Unit) -> Unit) {
    val colors = PortariaTheme.colors
    var pin by rememberSaveable { mutableStateOf("") }
    var operator by rememberSaveable { mutableStateOf("") }
    var gate by rememberSaveable { mutableStateOf("GATE-A") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val errRequired = stringResource(R.string.login_error_required)
    val errInvalid = stringResource(R.string.login_error_invalid)
    val errOperator = stringResource(R.string.select_error_operator)

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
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
