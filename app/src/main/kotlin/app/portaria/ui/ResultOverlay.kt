package app.portaria.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.portaria.R
import app.portaria.domain.ReadOutcome
import app.portaria.domain.ScanDecision
import app.portaria.domain.ValidationReason
import app.portaria.ui.theme.PortariaTheme

/**
 * Carimbo de veredito: bate na tela (scale 1,06 → 1), palavra gigante,
 * fecha sozinho em 2,5s (barra de progresso) ou no toque / botão de próximo.
 */
@Composable
fun ResultOverlay(
    decision: ScanDecision,
    onDismiss: () -> Unit,
    gateId: String = "GATE-A",
    online: Boolean = true,
    soundEnabled: Boolean = true,
    vibrationEnabled: Boolean = true,
) {
    val c = PortariaTheme.colors
    val context = LocalContext.current
    val reduced = rememberStillMotion()
    val (labelRes, color, iconColor) = when (decision.outcome) {
        ReadOutcome.VALID -> Triple(R.string.result_valid, c.valid, c.validOnFilled)
        ReadOutcome.ALREADY_USED -> Triple(R.string.result_already_used, c.warning, c.bg)
        ReadOutcome.INVALID -> Triple(R.string.result_invalid, c.invalid, c.bg)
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
        verdictFeedback(context, decision.outcome, soundEnabled, vibrationEnabled)
    }

    val stampScale = remember(decision) { Animatable(if (reduced) 1f else 1.06f) }
    LaunchedEffect(decision) {
        if (!reduced) stampScale.animateTo(1f, tween(MOTION_MS))
    }
    val progress = remember(decision) { Animatable(1f) }
    LaunchedEffect(decision) {
        progress.animateTo(0f, tween(2500, easing = LinearEasing))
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
            .background(c.bg)
            .clickable(onClick = onDismiss)
            .semantics { contentDescription = a11y },
    ) {
        Column(modifier = Modifier.fillMaxSize().enterTransition(decision)) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer(scaleX = stampScale.value, scaleY = stampScale.value)
                        .background(color)
                        .padding(horizontal = 20.dp, vertical = 22.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            when (decision.outcome) {
                                ReadOutcome.VALID -> ResultIconValid(color = iconColor)
                                ReadOutcome.ALREADY_USED -> ResultIconAlreadyUsed(color = iconColor)
                                ReadOutcome.INVALID -> ResultIconInvalid(color = iconColor)
                            }
                            Text(
                                text = if (decision.firstReadAt != null) {
                                    stringResource(
                                        R.string.result_time_gate,
                                        formatTimeHm(decision.firstReadAt),
                                        gateLabel(gateId),
                                    )
                                } else {
                                    gateLabel(gateId).uppercase()
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = iconColor,
                                maxLines = 1,
                            )
                        }
                        StatusHeadline(text = stringResource(labelRes), color = iconColor)
                    }
                }
                Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (ticketTypeName.isNotBlank()) {
                            TicketTypeChip(text = ticketTypeName, color = c.ink)
                            Spacer(Modifier.width(10.dp))
                        }
                        if (ticketId.isNotBlank()) {
                            Text(ticketId, style = MaterialTheme.typography.labelMedium, color = c.ink2)
                        }
                    }
                    if (guestName.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            guestName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = c.ink,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    val detail = when (decision.outcome) {
                        ReadOutcome.VALID -> stringResource(
                            if (online) R.string.result_valid_detail_online else R.string.result_valid_detail_offline,
                            gateLabel(gateId),
                        )
                        ReadOutcome.ALREADY_USED -> if (decision.firstReadAt != null) {
                            stringResource(
                                R.string.result_first_read_detail,
                                formatTimeHm(decision.firstReadAt),
                                gateLabel(decision.firstReadGate ?: gateId),
                            )
                        } else {
                            reasonText
                        }
                        ReadOutcome.INVALID -> reasonText
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .panel(c.line, c.surface)
                            .padding(14.dp),
                    ) {
                        Text(detail, style = MaterialTheme.typography.bodyLarge, color = c.ink)
                    }
                }
            }
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                PrimaryButton(
                    text = stringResource(R.string.result_next),
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth().height(4.dp).background(c.line)) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .graphicsLayer {
                                scaleX = progress.value.coerceIn(0f, 1f)
                                transformOrigin = TransformOrigin(0f, 0.5f)
                            }
                            .background(c.accent)
                    )
                }
            }
        }
    }
}

/** Flash compacto do Modo Expresso (só válido): faixa verde no topo. */
@Composable
fun ExpressFlash(
    decision: ScanDecision,
    gateId: String = "GATE-A",
    soundEnabled: Boolean = true,
    vibrationEnabled: Boolean = true,
) {
    val c = PortariaTheme.colors
    val context = LocalContext.current
    LaunchedEffect(decision) {
        verdictFeedback(context, decision.outcome, soundEnabled, vibrationEnabled)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.valid)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ResultIconValid(color = c.validOnFilled, modifier = Modifier.width(34.dp).height(34.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                stringResource(R.string.result_valid),
                style = MaterialTheme.typography.titleLarge,
                color = c.validOnFilled,
                maxLines = 1,
            )
            val name = decision.guestName.orEmpty()
            if (name.isNotBlank()) {
                Text(name, style = MaterialTheme.typography.bodyMedium, color = c.validOnFilled, maxLines = 1)
            }
        }
        Text(
            gateLabel(gateId).uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = c.validOnFilled,
            maxLines = 1,
        )
    }
}
