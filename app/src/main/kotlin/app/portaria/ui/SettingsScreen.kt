package app.portaria.ui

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.portaria.R
import app.portaria.data.EventInfo
import app.portaria.ui.theme.PortariaTheme

@Composable
fun SettingsScreen(
    sound: Boolean,
    vibration: Boolean,
    largeFont: Boolean,
    onBack: () -> Unit,
    onSound: (Boolean) -> Unit,
    onVibration: (Boolean) -> Unit,
    onLargeFont: (Boolean) -> Unit,
    darkTheme: Boolean = true,
    onDarkTheme: (Boolean) -> Unit = {},
    expressMode: Boolean = false,
    onExpressMode: (Boolean) -> Unit = {},
    gateId: String = "GATE-A",
    operatorName: String = "",
    onGate: (String) -> Unit = {},
    onChangeTeamPin: (current: String, new: String, done: (Boolean) -> Unit) -> Unit = { _, _, done -> done(false) },
    onLogout: () -> Unit = {},
    showBack: Boolean = false,
    language: String = "en",
    onLanguage: (String) -> Unit = {},
    activeEvent: EventInfo? = null,
    onOpenEvents: () -> Unit = {},
    onNewEvent: () -> Unit = {},
    onImportCsv: () -> Unit = {},
    onExportCsv: () -> Unit = {},
    onExportAuditCsv: () -> Unit = {},
    syncContent: @Composable () -> Unit = {},
) {
    val c = PortariaTheme.colors
    var showPinDialog by rememberSaveable { mutableStateOf(false) }
    var confirmLogout by rememberSaveable { mutableStateOf(false) }
    var tab by rememberSaveable { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize().background(c.bg)) {
        ScreenHeader(
            title = stringResource(R.string.settings_title),
            subtitle = stringResource(R.string.settings_subtitle, gateLabel(gateId), operatorName),
            onBack = if (showBack) onBack else null,
        )
        SubTabs(
            labels = listOf(
                stringResource(R.string.settings_tab_operation),
                stringResource(R.string.settings_tab_event),
                stringResource(R.string.settings_tab_sync),
            ),
            selected = tab,
            onSelect = { tab = it },
        )
        // A rolagem é recriada por sub-aba: uma área, uma posição.
        key(tab) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .enterTransition(tab)
                    .padding(horizontal = 16.dp),
            ) {
                Spacer(Modifier.height(14.dp))
                if (tab == 1) {
                    EventAndCsvTab(activeEvent, onOpenEvents, onNewEvent, onImportCsv, onExportCsv, onExportAuditCsv)
                } else if (tab == 2) {
                    syncContent()
                } else {
                    SettingsCard {
                        SettingRow(
                            title = stringResource(R.string.settings_theme),
                            subtitle = stringResource(R.string.settings_theme_body),
                            value = stringResource(if (darkTheme) R.string.settings_theme_dark else R.string.settings_theme_light),
                            active = darkTheme,
                            onClick = { onDarkTheme(!darkTheme) },
                        )
                        HorizontalDivider(color = c.line)
                        SettingRow(
                            title = stringResource(R.string.settings_sound),
                            subtitle = stringResource(R.string.settings_sound_body),
                            value = stringResource(if (sound) R.string.toggle_on_short else R.string.toggle_off_short),
                            active = sound,
                            onClick = { onSound(!sound) },
                        )
                        HorizontalDivider(color = c.line)
                        SettingRow(
                            title = stringResource(R.string.settings_vibration),
                            subtitle = stringResource(R.string.settings_vibration_body),
                            value = stringResource(if (vibration) R.string.toggle_on_short else R.string.toggle_off_short),
                            active = vibration,
                            onClick = { onVibration(!vibration) },
                        )
                        HorizontalDivider(color = c.line)
                        SettingRow(
                            title = stringResource(R.string.settings_express),
                            subtitle = stringResource(R.string.settings_express_body),
                            value = stringResource(if (expressMode) R.string.toggle_on_short else R.string.toggle_off_short),
                            active = expressMode,
                            onClick = { onExpressMode(!expressMode) },
                        )
                        HorizontalDivider(color = c.line)
                        SettingRow(
                            title = stringResource(R.string.settings_large_font),
                            subtitle = stringResource(R.string.settings_large_font_body),
                            value = stringResource(if (largeFont) R.string.toggle_on_short else R.string.toggle_off_short),
                            active = largeFont,
                            onClick = { onLargeFont(!largeFont) },
                        )
                    }
                    Spacer(Modifier.height(14.dp))

                    SettingsCard {
                        SectionLabel(stringResource(R.string.settings_language))
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf(
                                "en" to R.string.settings_language_en,
                                "pt" to R.string.settings_language_pt,
                                "es" to R.string.settings_language_es,
                            ).forEach { (code, label) ->
                                SelectChip(stringResource(label), language == code, Modifier.weight(1f)) { onLanguage(code) }
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))

                    SettingsCard {
                        SectionLabel(stringResource(R.string.settings_my_gate))
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            GateChoiceButton(
                                label = gateLabel("GATE-A"),
                                selected = gateId == "GATE-A",
                                modifier = Modifier.weight(1f),
                            ) { onGate("GATE-A") }
                            GateChoiceButton(
                                label = gateLabel("GATE-B"),
                                selected = gateId == "GATE-B",
                                modifier = Modifier.weight(1f),
                            ) { onGate("GATE-B") }
                        }
                    }
                    Spacer(Modifier.height(14.dp))

                    SettingsCard {
                        SectionLabel(stringResource(R.string.settings_security))
                        Spacer(Modifier.height(12.dp))
                        SecondaryButton(
                            text = stringResource(R.string.settings_change_pin),
                            onClick = { showPinDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(10.dp))
                        SecondaryButton(
                            text = stringResource(R.string.settings_logout),
                            onClick = { confirmLogout = true },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Spacer(Modifier.height(14.dp))

                    SettingsCard {
                        Text(
                            stringResource(R.string.settings_about).uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            color = c.accent,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            stringResource(R.string.settings_about_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = c.ink,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            stringResource(R.string.settings_about_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.ink2,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            stringResource(R.string.settings_version, app.portaria.BuildConfig.VERSION_NAME),
                            style = MaterialTheme.typography.labelSmall,
                            color = c.ink2,
                        )
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showPinDialog) {
        ChangePinDialog(
            onDismiss = { showPinDialog = false },
            onChangeTeamPin = onChangeTeamPin,
        )
    }
    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            containerColor = c.surface,
            shape = MaterialTheme.shapes.small,
            title = {
                Text(stringResource(R.string.settings_logout_title), style = MaterialTheme.typography.titleLarge, color = c.ink)
            },
            text = {
                Text(
                    stringResource(R.string.settings_logout_body),
                    style = MaterialTheme.typography.bodyLarge,
                    color = c.ink2,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmLogout = false
                    onLogout()
                }) {
                    Text(stringResource(R.string.settings_logout).uppercase(), color = c.accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmLogout = false }) {
                    Text(stringResource(R.string.manual_cancel).uppercase(), color = c.ink2)
                }
            },
        )
    }
}

@Composable
private fun EventAndCsvTab(
    event: EventInfo?,
    onOpenEvents: () -> Unit,
    onNewEvent: () -> Unit,
    onImportCsv: () -> Unit,
    onExportCsv: () -> Unit,
    onExportAuditCsv: () -> Unit,
) {
    val c = PortariaTheme.colors
    PrimaryButton(stringResource(R.string.events_new), onNewEvent, Modifier.fillMaxWidth())
    Spacer(Modifier.height(14.dp))
    SettingsCard {
        SectionLabel(stringResource(R.string.events_active_section))
        Spacer(Modifier.height(8.dp))
        Text(
            event?.name ?: stringResource(R.string.events_empty_title),
            style = MaterialTheme.typography.titleLarge,
            color = c.ink,
        )
        Spacer(Modifier.height(12.dp))
        SecondaryButton(stringResource(R.string.settings_all_events), onOpenEvents, Modifier.fillMaxWidth())
    }
    Spacer(Modifier.height(14.dp))
    SettingsCard {
        SectionLabel(stringResource(R.string.settings_csv))
        Spacer(Modifier.height(12.dp))
        SecondaryButton(stringResource(R.string.import_csv_cta), onImportCsv, Modifier.fillMaxWidth(), enabled = event?.closed == false)
        Spacer(Modifier.height(10.dp))
        SecondaryButton(stringResource(R.string.report_export_csv), onExportCsv, Modifier.fillMaxWidth(), enabled = event != null)
        Spacer(Modifier.height(10.dp))
        SecondaryButton(stringResource(R.string.report_export_audit), onExportAuditCsv, Modifier.fillMaxWidth(), enabled = event != null)
        Spacer(Modifier.height(10.dp))
        Text(stringResource(R.string.settings_csv_integrity), style = MaterialTheme.typography.bodyMedium, color = c.ink2)
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    val c = PortariaTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .panel(c.line, c.surface)
            .padding(16.dp),
    ) {
        content()
    }
}

@Composable
private fun GateChoiceButton(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = PortariaTheme.colors
    Box(
        modifier = modifier
            .panel(if (selected) c.accent else c.line, c.bg)
            .clickable(onClick = onClick)
            .padding(vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) c.accent else c.ink2,
            modifier = Modifier
                .padding(horizontal = 8.dp),
        )
    }
}

@Composable
private fun ChangePinDialog(
    onDismiss: () -> Unit,
    onChangeTeamPin: (String, String, (Boolean) -> Unit) -> Unit,
) {
    val c = PortariaTheme.colors
    var current by rememberSaveable { mutableStateOf("") }
    var newPin by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    val okText = stringResource(R.string.settings_change_pin_ok)
    val errText = stringResource(R.string.settings_change_pin_error)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surface,
        shape = MaterialTheme.shapes.small,
        title = {
            Text(stringResource(R.string.settings_change_pin), style = MaterialTheme.typography.titleLarge, color = c.ink)
        },
        text = {
            Column {
                PortariaTextField(
                    value = current,
                    onValueChange = { current = it.filter { ch -> ch.isDigit() }.take(4) },
                    label = stringResource(R.string.settings_pin_current),
                    keyboardType = KeyboardType.NumberPassword,
                    password = true,
                )
                Spacer(Modifier.height(12.dp))
                PortariaTextField(
                    value = newPin,
                    onValueChange = { newPin = it.filter { ch -> ch.isDigit() }.take(4) },
                    label = stringResource(R.string.settings_pin_new),
                    keyboardType = KeyboardType.NumberPassword,
                    password = true,
                )
                if (message != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(message!!, style = MaterialTheme.typography.bodyMedium, color = c.ink)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onChangeTeamPin(current, newPin) { ok -> message = if (ok) okText else errText }
            }) {
                Text(stringResource(R.string.manual_confirm).uppercase(), color = c.accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close).uppercase(), color = c.ink2)
            }
        },
    )
}
