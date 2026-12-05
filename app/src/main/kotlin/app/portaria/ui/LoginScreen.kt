package app.portaria.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.portaria.R
import app.portaria.ui.theme.PortariaTheme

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
