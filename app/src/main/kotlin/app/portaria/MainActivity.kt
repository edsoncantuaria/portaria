package app.portaria

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.lifecycleScope
import app.portaria.ui.AppChrome
import app.portaria.ui.DetailScreen
import app.portaria.ui.EventsScreen
import app.portaria.ui.HistoryScreen
import app.portaria.ui.ImportCsvScreen
import app.portaria.ui.ListScreen
import app.portaria.ui.LoginScreen
import app.portaria.ui.MainViewModel
import app.portaria.ui.NewEventScreen
import app.portaria.ui.ReportScreen
import app.portaria.ui.ScanScreen
import app.portaria.ui.SettingsScreen
import app.portaria.ui.SyncContent
import app.portaria.ui.SyncScreen
import app.portaria.ui.TabDestination
import app.portaria.ui.WalkInScreen
import app.portaria.ui.enterTransition
import app.portaria.ui.gateLabel
import app.portaria.ui.rememberOnline
import app.portaria.ui.shareCsv
import app.portaria.ui.theme.PortariaTheme
import app.portaria.ui.theme.PortariaThemeContent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels {
        MainViewModel.factory((application as PortariaApp).container.repository)
    }

    private lateinit var appliedLanguage: String

    override fun attachBaseContext(newBase: Context) {
        // Os recursos precisam do idioma antes do primeiro frame; a leitura é de um arquivo pequeno.
        appliedLanguage = runBlocking { languageFlow(newBase).first() }
        super.attachBaseContext(newBase.withAppLanguage(appliedLanguage))
    }

    private fun languageFlow(context: Context) =
        (context.applicationContext as PortariaApp).container.settings.flow.map { it.language }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lifecycleScope.launch {
            languageFlow(this@MainActivity).first { it != appliedLanguage }
            recreate()
        }
        setContent {
            val settings by viewModel.settings.collectAsState()
            PortariaThemeContent(darkTheme = settings.darkTheme, largeFont = settings.largeFont) {
                PortariaRoot(viewModel)
            }
        }
    }
}

private enum class Screen {
    LOGIN, SCAN, LIST, REPORT, SETTINGS,
    DETAIL, SYNC, EVENTS, NEW_EVENT, HISTORY, WALK_IN, IMPORT_CSV,
}

@Composable
fun PortariaRoot(vm: MainViewModel) {
    val settings by vm.settings.collectAsState()
    val counters by vm.counters.collectAsState()
    val pending by vm.pendingCount.collectAsState()
    val scanState by vm.scanState.collectAsState()
    val items by vm.guestItems.collectAsState()
    val records by vm.records.collectAsState()
    val events by vm.events.collectAsState()
    val activeEvent by vm.activeEvent.collectAsState()
    val recent by vm.recentEntries.collectAsState()
    val online = rememberOnline()
    val context = LocalContext.current
    val csvFileName = stringResource(R.string.csv_file_name)
    val csvAuditFileName = stringResource(R.string.csv_audit_file_name)
    val scope = rememberCoroutineScope()

    val exportGuests: () -> Unit = { scope.launch { shareCsv(context, csvFileName, vm.exportCsv()) } }
    val exportAudit: () -> Unit = { scope.launch { shareCsv(context, csvAuditFileName, vm.exportAuditCsv()) } }

    var screen by rememberSaveable { mutableStateOf(Screen.LOGIN) }
    var selectedTicketId by rememberSaveable { mutableStateOf<String?>(null) }
    var ticketCode by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(settings.loggedIn) {
        if (settings.loggedIn && screen == Screen.LOGIN) screen = Screen.SCAN
        if (!settings.loggedIn) screen = Screen.LOGIN
    }

    val tab = when (screen) {
        Screen.SCAN -> TabDestination.SCAN
        Screen.LIST, Screen.DETAIL, Screen.WALK_IN, Screen.IMPORT_CSV -> TabDestination.LIST
        Screen.REPORT, Screen.HISTORY -> TabDestination.REPORT
        Screen.SETTINGS -> TabDestination.SETTINGS
        else -> TabDestination.SCAN
    }

    BackHandler(enabled = screen !in listOf(Screen.LOGIN, Screen.SCAN)) {
        screen = when (screen) {
            Screen.DETAIL, Screen.WALK_IN, Screen.IMPORT_CSV -> Screen.LIST
            Screen.HISTORY -> Screen.REPORT
            Screen.NEW_EVENT -> Screen.EVENTS
            else -> Screen.SCAN
        }
    }

    val content: @Composable () -> Unit = {
                when (screen) {
                    Screen.LOGIN -> LoginScreen(
                        onLogin = { pin, operator, gate, report ->
                            vm.login(pin, operator, gate) { ok -> report(ok) }
                        },
                        onResetPin = { supervisorPin, done -> vm.resetTeamPin(supervisorPin, done) },
                    )
                    Screen.SCAN -> ScanScreen(
                        eventName = activeEvent?.name ?: "",
                        entered = counters?.entered ?: 0,
                        total = counters?.totalGuests ?: 0,
                        pending = pending,
                        scanState = scanState,
                        onScan = { vm.onQrScanned(it) },
                        onDismissResult = { vm.dismissResult() },
                        onOpenList = { screen = Screen.LIST },
                        onOpenSync = { screen = Screen.SYNC },
                        onOpenSettings = { screen = Screen.SETTINGS },
                        counters = counters,
                        recent = recent,
                        expressMode = settings.expressMode,
                        onExpressMode = { vm.setExpressMode(it) },
                        gateId = settings.gateId,
                        online = online,
                        eventClosed = activeEvent?.closed == true,
                        soundEnabled = settings.soundEnabled,
                        vibrationEnabled = settings.vibrationEnabled,
                        onOpenHistory = { screen = Screen.HISTORY },
                    )
                    Screen.LIST -> ListScreen(
                        items = items,
                        onBack = { screen = Screen.SCAN },
                        onOpen = { ticketId ->
                            selectedTicketId = ticketId
                            ticketCode = null
                            screen = Screen.DETAIL
                        },
                        gateId = settings.gateId,
                        enteredCount = counters?.entered ?: 0,
                        onWalkIn = { screen = Screen.WALK_IN },
                        onImportCsv = { screen = Screen.IMPORT_CSV },
                    )
                    Screen.DETAIL -> DetailScreen(
                        ticketId = selectedTicketId,
                        items = items,
                        records = records.filter { it.ticketId == selectedTicketId },
                        onBack = { screen = Screen.LIST },
                        onManualCheckIn = { reason, done ->
                            selectedTicketId?.let { vm.manualCheckIn(it, reason, done) }
                        },
                        onUndo = { reason, pin, done ->
                            selectedTicketId?.let { vm.undoEntry(it, reason, pin, done) }
                        },
                        ticketCode = ticketCode,
                        onLoadTicketCode = {
                            val guest = items.firstOrNull { it.guest.ticketId == selectedTicketId }?.guest
                            if (guest != null) vm.ticketCode(guest) { ticketCode = it }
                        },
                        eventClosed = activeEvent?.closed == true,
                    )
                    Screen.WALK_IN -> WalkInScreen(
                        onBack = { screen = Screen.LIST },
                        onAdd = { name, type, done ->
                            vm.addWalkIn(name, type) { guest -> done(guest != null) }
                        },
                    )
                    Screen.IMPORT_CSV -> ImportCsvScreen(
                        eventClosed = activeEvent?.closed == true,
                        onBack = { screen = Screen.LIST },
                        onImport = { guests, done -> vm.importGuests(guests, done) },
                    )
                    Screen.REPORT -> ReportScreen(
                        event = activeEvent,
                        counters = counters,
                        records = records,
                        onOpenHistory = { screen = Screen.HISTORY },
                        onExportCsv = exportGuests,
                        onExportAuditCsv = exportAudit,
                        onCloseEvent = {
                            activeEvent?.let { vm.setEventClosed(it.eventId, true) }
                            screen = Screen.EVENTS
                        },
                        onReopenEvent = {
                            activeEvent?.let { vm.setEventClosed(it.eventId, false) }
                        },
                    )
                    Screen.HISTORY -> HistoryScreen(
                        records = records,
                        guestNames = items.associate { it.guest.ticketId to it.guest.name },
                        onBack = { screen = Screen.REPORT },
                    )
                    Screen.SYNC -> SyncScreen(
                        pending = pending,
                        lastSyncEpochMs = settings.lastSyncEpochMs,
                        lastError = settings.lastSyncError,
                        clockSkewMinutes = settings.clockSkewMinutes,
                        onBack = { screen = Screen.SCAN },
                        onSyncNow = { vm.syncNow() },
                        online = online,
                        pendingRecords = records,
                        guestNames = items.associate { it.guest.ticketId to it.guest.name },
                    )
                    Screen.EVENTS -> EventsScreen(
                        events = events,
                        activeEventId = settings.eventId,
                        counters = counters,
                        gateId = settings.gateId,
                        operatorName = settings.operatorName,
                        onBack = { screen = Screen.SCAN },
                        onOpenScanner = { event ->
                            vm.switchEvent(event.eventId) { screen = Screen.SCAN }
                        },
                        onOpenReport = { event ->
                            vm.switchEvent(event.eventId) { screen = Screen.REPORT }
                        },
                        onNewEvent = { screen = Screen.NEW_EVENT },
                    )
                    Screen.NEW_EVENT -> NewEventScreen(
                        onBack = { screen = Screen.EVENTS },
                        onCreate = { name, venue, startsAt, quotas, guests ->
                            vm.createEvent(name, venue, startsAt, quotas, guests) {
                                screen = Screen.SCAN
                            }
                        },
                    )
                    Screen.SETTINGS -> SettingsScreen(
                        sound = settings.soundEnabled,
                        vibration = settings.vibrationEnabled,
                        largeFont = settings.largeFont,
                        onBack = { screen = Screen.SCAN },
                        onSound = vm::setSound,
                        onVibration = vm::setVibration,
                        onLargeFont = vm::setLargeFont,
                        darkTheme = settings.darkTheme,
                        onDarkTheme = { vm.setDarkTheme(it) },
                        expressMode = settings.expressMode,
                        onExpressMode = { vm.setExpressMode(it) },
                        gateId = settings.gateId,
                        operatorName = settings.operatorName,
                        onGate = { vm.setGate(it) },
                        onChangeTeamPin = { current, new, done -> vm.changeTeamPin(current, new, done) },
                        onLogout = { vm.logout() },
                        language = settings.language,
                        onLanguage = { vm.setLanguage(it) },
                        activeEvent = activeEvent,
                        onOpenEvents = { screen = Screen.EVENTS },
                        onNewEvent = { screen = Screen.NEW_EVENT },
                        onImportCsv = { screen = Screen.IMPORT_CSV },
                        onExportCsv = exportGuests,
                        onExportAuditCsv = exportAudit,
                        syncContent = {
                            SyncContent(
                                pending = pending,
                                lastSyncEpochMs = settings.lastSyncEpochMs,
                                lastError = settings.lastSyncError,
                                clockSkewMinutes = settings.clockSkewMinutes,
                                onSyncNow = { vm.syncNow() },
                                online = online,
                                pendingRecords = records,
                                guestNames = items.associate { it.guest.ticketId to it.guest.name },
                            )
                        },
                    )
                }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = PortariaTheme.colors.bg) {
        if (screen == Screen.LOGIN) {
            content()
        } else {
            AppChrome(
                eventName = activeEvent?.name ?: stringResource(R.string.app_name),
                gate = gateLabel(settings.gateId),
                entered = counters?.entered ?: 0,
                total = counters?.totalGuests ?: 0,
                online = online,
                pending = pending,
                tab = tab,
                onMenu = { screen = Screen.EVENTS },
                onSync = { screen = Screen.SYNC },
                onTab = { destination ->
                    screen = when (destination) {
                        TabDestination.SCAN -> Screen.SCAN
                        TabDestination.LIST -> Screen.LIST
                        TabDestination.REPORT -> Screen.REPORT
                        TabDestination.SETTINGS -> Screen.SETTINGS
                    }
                },
            ) {
                Box(modifier = Modifier.fillMaxSize().enterTransition(screen)) { content() }
            }
        }
    }
}
