package app.portaria.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.portaria.R
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.style.TextAlign
import app.portaria.domain.ReadOutcome
import app.portaria.ui.theme.PortariaTheme

@Composable
fun FieldLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = PortariaTheme.colors.ink2,
        modifier = Modifier.padding(bottom = 6.dp),
    )
}

@Composable
fun PortariaTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    password: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
) {
    val c = PortariaTheme.colors
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = singleLine,
        minLines = minLines,
        shape = MaterialTheme.shapes.small,
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = c.accent,
            unfocusedBorderColor = c.line,
            focusedLabelColor = c.ink,
            unfocusedLabelColor = c.ink2,
            cursorColor = c.accent,
            focusedTextColor = c.ink,
            unfocusedTextColor = c.ink,
            focusedContainerColor = c.surface,
            unfocusedContainerColor = c.surface,
        ),
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
    )
}

/** Fundo + borda no raio da régua. */
@Composable
fun Modifier.panel(border: Color, fill: Color, width: Dp = 1.dp): Modifier {
    val shape = MaterialTheme.shapes.small
    return background(fill, shape).border(width, border, shape)
}

/** Ação primária, na única cor de ação do tema. */
@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val c = PortariaTheme.colors
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(2.dp, if (enabled) c.accent else c.line),
        colors = ButtonDefaults.buttonColors(
            containerColor = c.accent,
            contentColor = c.onAccent,
            disabledContainerColor = c.surface,
            disabledContentColor = c.ink2,
        ),
        modifier = modifier.heightIn(min = 56.dp),
    ) {
        Text(text.uppercase(), style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val c = PortariaTheme.colors
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(2.dp, c.line),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = c.ink,
            disabledContentColor = c.ink2,
        ),
        modifier = modifier.heightIn(min = 56.dp),
    ) {
        Text(text.uppercase(), style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = PortariaTheme.colors.ink2,
        modifier = modifier,
    )
}

/** Chip de filtro/seleção; ativo ganha borda e texto na cor de ação. */
@Composable
fun SelectChip(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = PortariaTheme.colors
    Box(
        modifier = modifier
            .panel(if (selected) c.accent else c.line, if (selected) c.accentSoft else c.bg)
            .clickable(onClick = onClick)
            .semantics { this.selected = selected; role = Role.Button }
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .heightIn(min = 28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) c.accent else c.ink2,
            maxLines = 1,
        )
    }
}

/** Carimbo de estado; estados de veredito levam ícone além da palavra e da cor. */
@Composable
fun StateStamp(text: String, color: Color, modifier: Modifier = Modifier, verdict: ReadOutcome? = null) {
    Row(
        modifier = modifier
            .border(1.dp, color, MaterialTheme.shapes.extraSmall)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (verdict != null) {
            val icon = Modifier.size(10.dp)
            when (verdict) {
                ReadOutcome.VALID -> ResultIconValid(color, icon)
                ReadOutcome.ALREADY_USED -> ResultIconAlreadyUsed(color, icon)
                ReadOutcome.INVALID -> ResultIconInvalid(color, icon)
            }
            Spacer(Modifier.width(6.dp))
        }
        Text(text.uppercase(), style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1)
    }
}

@Composable
fun TicketTypeChip(text: String, color: Color, modifier: Modifier = Modifier) {
    StateStamp(text = text, color = color, modifier = modifier)
}

/** Botão ⓘ que abre explicação curta em diálogo (nunca texto longo inline). */
@Composable
fun InfoButton(title: String, body: String, modifier: Modifier = Modifier) {
    val c = PortariaTheme.colors
    var open by remember { mutableStateOf(false) }
    val cd = stringResource(R.string.cd_info)
    Box(
        modifier = modifier
            .size(48.dp)
            .border(1.dp, c.line, MaterialTheme.shapes.small)
            .clickable { open = true }
            .semantics { contentDescription = cd; role = Role.Button },
        contentAlignment = Alignment.Center,
    ) {
        IconInfo(c.ink)
    }
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            containerColor = c.surface,
            shape = MaterialTheme.shapes.small,
            title = { Text(title, style = MaterialTheme.typography.titleLarge, color = c.ink) },
            text = { Text(body, style = MaterialTheme.typography.bodyLarge, color = c.ink2) },
            confirmButton = {
                TextButton(onClick = { open = false }) {
                    Text(stringResource(R.string.action_close).uppercase(), color = c.accent)
                }
            },
        )
    }
}

/** Contador odômetro: número gigante que pulsa curto ao registrar entrada. */
@Composable
fun Odometer(entered: Int, total: Int, modifier: Modifier = Modifier) {
    val c = PortariaTheme.colors
    val reduced = rememberReducedMotion()
    var previous by remember { mutableIntStateOf(entered) }
    val scale = remember { Animatable(1f) }
    LaunchedEffect(entered) {
        if (entered != previous) {
            previous = entered
            if (!reduced) {
                scale.snapTo(1.12f)
                scale.animateTo(1f, tween(220))
            }
        }
    }
    Row(modifier = modifier, verticalAlignment = Alignment.Bottom) {
        Text(
            text = entered.toString(),
            style = MaterialTheme.typography.displayMedium,
            color = c.ink,
            maxLines = 1,
            modifier = Modifier.graphicsLayer(scaleX = scale.value, scaleY = scale.value),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.scan_counter_of, total),
            style = MaterialTheme.typography.labelLarge,
            color = c.ink2,
            modifier = Modifier.padding(bottom = 10.dp),
            maxLines = 1,
        )
    }
}

@Composable
fun StatusHeadline(
    text: String,
    color: Color,
    maxFontSize: TextUnit = 72.sp,
    minFontSize: TextUnit = 24.sp,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val maxWidthPx = constraints.maxWidth.coerceAtLeast(1)
        val measurer = rememberTextMeasurer()
        val base = MaterialTheme.typography.displayLarge.copy(color = color)
        val words = remember(text) { text.trim().split(' ').map { it.trim() }.filter { it.isNotEmpty() } }
        var chosen = minFontSize
        var size = maxFontSize.value
        val min = minFontSize.value
        while (size >= min) {
            val candidate = base.copy(fontSize = size.sp, lineHeight = (size * 1.02f).sp)
            val widestWord = words.maxOfOrNull { word ->
                measurer.measure(AnnotatedString(word), style = candidate, softWrap = false, maxLines = 1).size.width
            } ?: 0
            if (widestWord > maxWidthPx) {
                size -= 2f
                continue
            }
            val result = measurer.measure(
                text = AnnotatedString(text),
                style = candidate,
                constraints = Constraints(maxWidth = maxWidthPx),
                maxLines = 2,
                softWrap = true,
                overflow = TextOverflow.Clip,
            )
            val fits = !result.hasVisualOverflow && result.lineCount <= 2
            val midWordBreak = hasMidWordBreak(result, text)
            if (fits && !midWordBreak) {
                chosen = size.sp
                break
            }
            size -= 2f
        }
        Text(
            text = text,
            style = base.copy(fontSize = chosen, lineHeight = (chosen.value * 1.02f).sp),
            maxLines = 2,
            softWrap = true,
            overflow = TextOverflow.Clip,
        )
    }
}

private fun hasMidWordBreak(result: androidx.compose.ui.text.TextLayoutResult, text: String): Boolean {
    for (line in 0 until result.lineCount - 1) {
        val end = result.getLineEnd(line, visibleEnd = true)
        if (end <= 0 || end >= text.length) continue
        val before = text[end - 1]
        val after = text[end]
        if (!before.isWhitespace() && !after.isWhitespace()) return true
    }
    return false
}

/** Linha de ajuste com valor em caixa (ESCURO / ATIVO / DESLIG.). */
@Composable
fun SettingRow(
    title: String,
    subtitle: String,
    value: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val c = PortariaTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp)
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = c.ink)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = c.ink2)
        }
        Box(
            modifier = Modifier
                .panel(if (active) c.accent else c.line, c.surface)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                value.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = if (active) c.accent else c.ink2,
                maxLines = 1,
            )
        }
    }
}

/** Título de tela com voltar opcional. */
@Composable
fun ScreenHeader(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {},
) {
    val c = PortariaTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            val cd = stringResource(R.string.cd_back)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .border(1.dp, c.line, MaterialTheme.shapes.small)
                    .clickable(onClick = onBack)
                    .semantics { contentDescription = cd; role = Role.Button },
                contentAlignment = Alignment.Center,
            ) {
                IconBack(c.ink)
            }
            Spacer(Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.headlineMedium,
                color = c.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = c.ink2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailing()
    }
}

/** Barra de ocupação sobre trilho neutro. */
@Composable
fun OccupancyBar(fraction: Float, modifier: Modifier = Modifier) {
    val c = PortariaTheme.colors
    Box(modifier = modifier.fillMaxWidth().height(8.dp).background(c.line)) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(8.dp)
                .background(c.accent)
        )
    }
}

/** Sub-abas com filete de 2dp, para telas que agrupam assuntos. */
@Composable
fun SubTabs(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val c = PortariaTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            labels.forEachIndexed { index, label ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelect(index) }
                        .semantics { this.selected = selected == index; role = Role.Tab }
                        .heightIn(min = 48.dp),
                    verticalArrangement = Arrangement.Bottom,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        label.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected == index) c.ink else c.ink2,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp),
                    )
                    TabFilament(selected == index)
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
    }
}

data class EmptyAction(val label: String, val onClick: () -> Unit)

/** Estado vazio com o próximo passo logo abaixo. */
@Composable
fun EmptyBlock(title: String, body: String, actions: List<EmptyAction> = emptyList()) {
    val c = PortariaTheme.colors
    Column(modifier = Modifier.fillMaxWidth().padding(24.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = c.ink)
        Spacer(Modifier.height(8.dp))
        Text(body, style = MaterialTheme.typography.bodyLarge, color = c.ink2)
        actions.forEachIndexed { index, action ->
            Spacer(Modifier.height(if (index == 0) 20.dp else 8.dp))
            if (index == 0) {
                PrimaryButton(action.label, action.onClick, Modifier.fillMaxWidth())
            } else {
                SecondaryButton(action.label, action.onClick, Modifier.fillMaxWidth())
            }
        }
    }
}
