package app.portaria.ui

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.portaria.R
import app.portaria.ui.theme.PortariaTheme

@Composable
fun LoginScreen(
    onLogin: (String, String, String, (Boolean) -> Unit) -> Unit,
    onResetPin: (supervisorPin: String, (Boolean) -> Unit) -> Unit = { _, done -> done(false) },
) {
    val c = PortariaTheme.colors
    var pin by rememberSaveable { mutableStateOf("") }
    var operator by rememberSaveable { mutableStateOf("") }
    var gate by rememberSaveable { mutableStateOf("GATE-A") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var showForgot by rememberSaveable { mutableStateOf(false) }
    val errRequired = stringResource(R.string.login_error_required)
    val errInvalid = stringResource(R.string.login_error_invalid)
    val errOperator = stringResource(R.string.select_error_operator)

    fun submit() {
        when {
            pin.length < 4 -> error = errRequired
            operator.isBlank() -> error = errOperator
            else -> onLogin(pin, operator.trim(), gate) { ok ->
                error = if (ok) null else errInvalid
                if (!ok) pin = ""
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(R.drawable.ic_barix_mark),
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                colorFilter = ColorFilter.tint(c.accent),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.login_title), style = MaterialTheme.typography.titleLarge, color = c.ink)
                Text(
                    stringResource(R.string.login_access).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = c.ink2,
                )
            }
            InfoButton(
                title = stringResource(R.string.login_info_title),
                body = stringResource(R.string.login_info_body),
            )
        }
        Spacer(Modifier.height(28.dp))
        Text(stringResource(R.string.login_headline), style = MaterialTheme.typography.headlineLarge, color = c.ink)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.login_subtitle), style = MaterialTheme.typography.bodyLarge, color = c.ink2)
        Spacer(Modifier.height(24.dp))

        FieldLabel(stringResource(R.string.login_gate_active))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            GateChoice(
                label = gateLabel("GATE-A"),
                selected = gate == "GATE-A",
                modifier = Modifier.weight(1f),
            ) { gate = "GATE-A" }
            GateChoice(
                label = gateLabel("GATE-B"),
                selected = gate == "GATE-B",
                modifier = Modifier.weight(1f),
            ) { gate = "GATE-B" }
        }
        Spacer(Modifier.height(18.dp))
        FieldLabel(stringResource(R.string.select_operator_label))
        PortariaTextField(
            value = operator,
            onValueChange = { operator = it },
            label = stringResource(R.string.select_operator_hint),
        )
        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FieldLabel(stringResource(R.string.login_pin_label))
            Text(
                stringResource(R.string.login_pin_count, pin.length),
                style = MaterialTheme.typography.labelMedium,
                color = c.ink2,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            repeat(4) { index ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .border(1.dp, if (index < pin.length) c.accent else c.line, MaterialTheme.shapes.small)
                        .background(c.surface),
                    contentAlignment = Alignment.Center,
                ) {
                    if (index < pin.length) {
                        Box(Modifier.size(12.dp).background(c.ink))
                    }
                }
            }
        }
        if (error != null) {
            Spacer(Modifier.height(12.dp))
            Text(error!!, color = c.invalidText, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(18.dp))
        PinKeypad(
            onDigit = { digit ->
                if (pin.length < 4) {
                    pin += digit
                    error = null
                }
            },
            onBackspace = { if (pin.isNotEmpty()) pin = pin.dropLast(1) },
            onForgot = { showForgot = true },
        )
        Spacer(Modifier.height(18.dp))
        PrimaryButton(
            text = stringResource(R.string.login_button),
            onClick = { submit() },
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (showForgot) {
        ForgotPinDialog(
            onDismiss = { showForgot = false },
            onResetPin = onResetPin,
        )
    }
}

@Composable
private fun GateChoice(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = PortariaTheme.colors
    Box(
        modifier = modifier
            .heightIn(min = 56.dp)
            .panel(if (selected) c.accent else c.line, c.surface)
            .clickable(onClick = onClick)
            .semantics { role = Role.Button },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) c.accent else c.ink2,
        )
    }
}

@Composable
private fun PinKeypad(onDigit: (String) -> Unit, onBackspace: () -> Unit, onForgot: () -> Unit) {
    val c = PortariaTheme.colors
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { digit ->
                    KeypadKey(text = digit, modifier = Modifier.weight(1f)) { onDigit(digit) }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            KeypadKey(
                text = stringResource(R.string.login_forgot_short),
                modifier = Modifier.weight(1f),
                textColor = c.accent,
                small = true,
            ) { onForgot() }
            KeypadKey(text = "0", modifier = Modifier.weight(1f)) { onDigit("0") }
            KeypadKey(
                text = "",
                modifier = Modifier.weight(1f),
                contentDescription = stringResource(R.string.cd_backspace),
                icon = { IconBackspace(c.ink) },
            ) { onBackspace() }
        }
    }
}

@Composable
private fun KeypadKey(
    text: String,
    modifier: Modifier = Modifier,
    textColor: androidx.compose.ui.graphics.Color? = null,
    small: Boolean = false,
    contentDescription: String? = null,
    icon: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    val c = PortariaTheme.colors
    Box(
        modifier = modifier
            .heightIn(min = 60.dp)
            .panel(c.line, c.surface)
            .clickable(onClick = onClick)
            .semantics {
                role = Role.Button
                if (contentDescription != null) this.contentDescription = contentDescription
            },
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) icon() else Text(
            text,
            style = if (small) MaterialTheme.typography.labelMedium else MaterialTheme.typography.titleLarge,
            color = textColor ?: c.ink,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ForgotPinDialog(
    onDismiss: () -> Unit,
    onResetPin: (String, (Boolean) -> Unit) -> Unit,
) {
    val c = PortariaTheme.colors
    var supervisorPin by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    val okText = stringResource(R.string.login_forgot_reset_ok)
    val errText = stringResource(R.string.undo_error_pin)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surface,
        shape = MaterialTheme.shapes.small,
        title = {
            Text(stringResource(R.string.login_forgot_title), style = MaterialTheme.typography.titleLarge, color = c.ink)
        },
        text = {
            Column {
                Text(
                    stringResource(R.string.login_forgot_body),
                    style = MaterialTheme.typography.bodyLarge,
                    color = c.ink2,
                )
                Spacer(Modifier.height(16.dp))
                PortariaTextField(
                    value = supervisorPin,
                    onValueChange = { supervisorPin = it.filter { ch -> ch.isDigit() }.take(4) },
                    label = stringResource(R.string.undo_pin_label),
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword,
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
                onResetPin(supervisorPin) { ok -> message = if (ok) okText else errText }
            }) {
                Text(stringResource(R.string.login_forgot_reset).uppercase(), color = c.accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close).uppercase(), color = c.ink2)
            }
        },
    )
}
