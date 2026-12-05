package app.portaria

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import app.portaria.domain.Guest
import app.portaria.domain.ReadOutcome
import app.portaria.domain.ScanDecision
import app.portaria.domain.ScanRecord
import app.portaria.domain.ScanRecordType
import app.portaria.domain.SyncStatus
import app.portaria.domain.TicketType
import app.portaria.domain.ValidationReason
import app.portaria.ui.DetailScreen
import app.portaria.ui.GuestListItem
import app.portaria.ui.ListScreen
import app.portaria.ui.LoginScreen
import app.portaria.ui.ResultOverlay
import app.portaria.ui.ScanScreen
import app.portaria.ui.ScanUiState
import app.portaria.ui.SettingsScreen
import app.portaria.ui.SyncScreen
import app.portaria.ui.theme.PortariaTheme
import app.portaria.ui.theme.PortariaThemeContent
import com.android.resources.Density
import com.android.resources.NightMode
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.Instant
import java.util.TimeZone

class ScreenshotTest {

    // 360x800dp reais: 360x800px com densidade mdpi (160dpi, fator 1.0).
    // O config anterior mantinha a densidade do Pixel 5 (440dpi, fator 2.75),
    // o que produzia layout efetivo de ~131x291dp e quebrava todas as telas.
    private val phone360x800 = DeviceConfig.PIXEL_5.copy(
        screenWidth = 360,
        screenHeight = 800,
        xdpi = 160,
        ydpi = 160,
        density = Density.MEDIUM,
        softButtons = false,
    )

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = phone360x800,
        theme = "android:Theme.Material.NoActionBar",
        maxPercentDifference = 0.0,
    )

    private val fixedInstant: Instant = Instant.parse("2026-03-14T21:42:00Z")

    @Before
    fun fixClock() {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
    }

    private fun guest(
        ticketId: String = "TCK-00042",
        name: String = "Ana Souza",
        type: TicketType = TicketType.VIP,
        email: String = "ana.souza@example.test",
        canceled: Boolean = false,
    ) = Guest(
        ticketId = ticketId,
        name = name,
        email = email,
        type = type,
        canceled = canceled,
    )

    private fun record(
        id: String = "rec-1",
        ticketId: String = "TCK-00042",
        type: ScanRecordType = ScanRecordType.ENTRY,
        outcome: ReadOutcome = ReadOutcome.VALID,
        reason: ValidationReason = ValidationReason.OK,
        syncStatus: SyncStatus = SyncStatus.SENT,
        gateId: String = "GATE-A",
        operator: String = "operador",
        note: String? = null,
    ) = ScanRecord(
        id = id,
        ticketId = ticketId,
        eventId = "EVT-DEMO-2026",
        gateId = gateId,
        operator = operator,
        timestamp = fixedInstant,
        type = type,
        outcome = outcome,
        reason = reason,
        note = note,
        syncStatus = syncStatus,
    )

    private fun items(): List<GuestListItem> = listOf(
        GuestListItem(guest = guest("TCK-00042", "Ana Souza", TicketType.VIP, "ana.souza@example.test"), entered = true, duplicateLate = false, lastEntryGate = "GATE-A", lastEntryTime = fixedInstant.toString()),
        GuestListItem(guest = guest("TCK-00043", "Bruno Lima", TicketType.PISTA, "bruno.lima@example.test"), entered = false, duplicateLate = false),
        GuestListItem(guest = guest("TCK-00044", "Carla Nunes", TicketType.STAFF, "carla.nunes@example.test"), entered = true, duplicateLate = true, lastEntryGate = "GATE-B", lastEntryTime = fixedInstant.toString()),
        GuestListItem(guest = guest("TCK-00045", "Diego Alves", TicketType.MEIA, "diego.alves@example.test", canceled = true), entered = false, duplicateLate = false),
    )

    private fun render(
        locale: String,
        dark: Boolean,
        fontScale: Float,
        name: String,
        content: @Composable () -> Unit,
    ) {
        paparazzi.unsafeUpdateConfig(
            phone360x800.copy(
                nightMode = if (dark) NightMode.NIGHT else NightMode.NOTNIGHT,
                fontScale = fontScale,
                locale = locale,
            )
        )
        paparazzi.snapshot(name = name) {
            PortariaThemeContent(darkTheme = dark) {
                content()
            }
        }
    }

    @Test
    fun screenshots() {
        val locales = listOf("pt-rBR" to "pt-BR", "en" to "en")
        val themes = listOf(true to "dark", false to "light")
        val scales = listOf(1.0f to "100", 1.5f to "150")

        for ((localeTag, localeName) in locales) {
            for ((dark, themeName) in themes) {
                for ((scale, scaleName) in scales) {
                    val suffix = "${localeName}_${themeName}_${scaleName}"

                    render(localeTag, dark, scale, "login_$suffix") {
                        LoginScreen(onLogin = { _, _, _, _ -> })
                    }

                    render(localeTag, dark, scale, "scan_$suffix") {
                        ScanScreen(
                            eventName = "Conferência Aurora 2026",
                            entered = 128,
                            total = 240,
                            pending = 7,
                            scanState = ScanUiState(),
                            onScan = {},
                            onDismissResult = {},
                            onOpenList = {},
                            onOpenSync = {},
                            onOpenSettings = {},
                            permissionGrantedOverride = true,
                            cameraContent = { mod ->
                                CameraPlaceholder(mod)
                            },
                        )
                    }

                    render(localeTag, dark, scale, "result_valid_$suffix") {
                        ResultOverlay(
                            decision = ScanDecision(
                                outcome = ReadOutcome.VALID,
                                reason = ValidationReason.OK,
                                ticketId = "TCK-00042",
                                ticketType = TicketType.VIP,
                                guestName = "Ana Souza",
                            ),
                            onDismiss = {},
                        )
                    }

                    render(localeTag, dark, scale, "result_already_used_$suffix") {
                        ResultOverlay(
                            decision = ScanDecision(
                                outcome = ReadOutcome.ALREADY_USED,
                                reason = ValidationReason.JA_USADO,
                                ticketId = "TCK-00042",
                                ticketType = TicketType.VIP,
                                guestName = "Ana Souza",
                                firstReadAt = fixedInstant,
                                firstReadGate = "PORTARIA B",
                            ),
                            onDismiss = {},
                        )
                    }

                    render(localeTag, dark, scale, "result_invalid_$suffix") {
                        ResultOverlay(
                            decision = ScanDecision(
                                outcome = ReadOutcome.INVALID,
                                reason = ValidationReason.ASSINATURA_INVALIDA,
                                ticketId = "TCK-FAKE",
                                ticketType = null,
                                guestName = null,
                            ),
                            onDismiss = {},
                        )
                    }

                    render(localeTag, dark, scale, "list_$suffix") {
                        ListScreen(
                            items = items(),
                            onBack = {},
                            onOpen = {},
                        )
                    }

                    render(localeTag, dark, scale, "detail_$suffix") {
                        DetailScreen(
                            ticketId = "TCK-00042",
                            items = items(),
                            records = listOf(
                                record("r1", "TCK-00042", ScanRecordType.ENTRY, ReadOutcome.VALID, ValidationReason.OK, SyncStatus.SENT, "GATE-A", "julia"),
                                record("r2", "TCK-00042", ScanRecordType.DUPLICATE_ATTEMPT, ReadOutcome.ALREADY_USED, ValidationReason.JA_USADO, SyncStatus.PENDING, "GATE-B", "marcos", "Tentativa duplicada"),
                            ),
                            onBack = {},
                            onManualCheckIn = { _, cb -> cb(app.portaria.domain.ManualActionResult.Rejected("reason_required")) },
                            onUndo = { _, _, cb -> cb(app.portaria.domain.ManualActionResult.Rejected("reason_required")) },
                        )
                    }

                    render(localeTag, dark, scale, "sync_$suffix") {
                        SyncScreen(
                            pending = 7,
                            lastSyncEpochMs = fixedInstant.toEpochMilli(),
                            lastError = "timeout",
                            clockSkewMinutes = 4,
                            onBack = {},
                            onSyncNow = {},
                        )
                    }

                    render(localeTag, dark, scale, "settings_$suffix") {
                        SettingsScreen(
                            sound = true,
                            vibration = true,
                            largeFont = scale > 1.0f,
                            onBack = {},
                            onSound = {},
                            onVibration = {},
                            onLargeFont = {},
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraPlaceholder(modifier: Modifier = Modifier) {
    val c = PortariaTheme.colors
    Box(
        modifier = modifier.background(Color(0xFF2B2F36)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "CAMERA PREVIEW (JVM)",
            style = androidx.compose.material3.MaterialTheme.typography.labelLarge,
            color = Color(0xFFF4F1EA),
        )
    }
}
