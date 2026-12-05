package app.portaria.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.portaria.R
import app.portaria.domain.ReadOutcome
import app.portaria.domain.ScanDecision
import app.portaria.domain.ValidationReason
import app.portaria.ui.theme.PortariaTheme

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
