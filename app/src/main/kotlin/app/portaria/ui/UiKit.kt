package app.portaria.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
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
import app.portaria.ui.theme.PortariaTheme
import kotlin.math.max

@Composable
fun FieldLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = PortariaTheme.colors.secondary,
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
        shape = RectangleShape,
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = c.action,
            unfocusedBorderColor = c.hairline,
            focusedLabelColor = c.bone,
            unfocusedLabelColor = c.secondary,
            cursorColor = c.action,
            focusedTextColor = c.bone,
            unfocusedTextColor = c.bone,
            focusedContainerColor = c.slate,
            unfocusedContainerColor = c.slate,
        ),
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
    )
}

/** Ação primária: amarelo-sinal, a única cor de ação da Catraca. */
@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val c = PortariaTheme.colors
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RectangleShape,
        border = BorderStroke(2.dp, if (enabled) c.action else c.hairline),
        colors = ButtonDefaults.buttonColors(
            containerColor = c.action,
            contentColor = c.onAction,
            disabledContainerColor = c.slate,
            disabledContentColor = c.secondary,
        ),
        modifier = modifier.heightIn(min = 56.dp),
    ) {
        Text(text.uppercase(), style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val c = PortariaTheme.colors
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RectangleShape,
        border = BorderStroke(2.dp, c.hairline),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = c.bone,
            disabledContentColor = c.secondary,
        ),
        modifier = modifier.heightIn(min = 56.dp),
    ) {
        Text(text.uppercase(), style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = PortariaTheme.colors.secondary,
        modifier = modifier,
    )
}

/** Chip retangular de filtro/seleção; ativo ganha borda e texto amarelos. */
@Composable
fun CatracaChip(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = PortariaTheme.colors
    Box(
        modifier = modifier
            .border(1.dp, if (selected) c.action else c.hairline, RectangleShape)
            .background(if (selected) c.slate else c.asphalt)
            .clickable(onClick = onClick)
            .semantics { this.selected = selected; role = Role.Button }
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .heightIn(min = 28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) c.action else c.secondary,
            maxLines = 1,
        )
    }
}

/** Carimbo de estado (DENTRO / FORA / JÁ USADO / CANCELADO...). */
@Composable
fun StateStamp(text: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .border(1.dp, color, RectangleShape)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(text.uppercase(), style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1)
    }
}

@Composable
fun TicketTypeChip(text: String, color: Color, modifier: Modifier = Modifier) {
    StateStamp(text = text, color = color, modifier = modifier)
}

/**
 * Faixa zebrada 45° amarelo/preto: reservada exclusivamente ao offline.
 */
@Composable
fun ZebraStripe(modifier: Modifier = Modifier) {
    val c = PortariaTheme.colors
    Canvas(modifier = modifier.fillMaxWidth().height(10.dp).clipToBounds()) {
        val stripe = 14.dp.toPx()
        var x = -size.height
        var yellow = true
        while (x < size.width + size.height) {
            val path = Path().apply {
                moveTo(x, size.height)
                lineTo(x + stripe, size.height)
                lineTo(x + stripe + size.height, 0f)
                lineTo(x + size.height, 0f)
                close()
            }
            drawPath(path, color = if (yellow) c.action else c.asphalt)
            yellow = !yellow
            x += stripe
        }
    }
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
            .border(1.dp, c.hairline, RectangleShape)
            .clickable { open = true }
            .semantics { contentDescription = cd; role = Role.Button },
        contentAlignment = Alignment.Center,
    ) {
        Text("i", style = MaterialTheme.typography.titleMedium, color = c.bone)
    }
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            containerColor = c.slate,
            shape = RectangleShape,
            title = { Text(title, style = MaterialTheme.typography.titleLarge, color = c.bone) },
            text = { Text(body, style = MaterialTheme.typography.bodyLarge, color = c.secondary) },
            confirmButton = {
                TextButton(onClick = { open = false }) {
                    Text(stringResource(R.string.action_close).uppercase(), color = c.action)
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
            color = c.bone,
            maxLines = 1,
            modifier = Modifier.graphicsLayer(scaleX = scale.value, scaleY = scale.value),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.scan_counter_of, total),
            style = MaterialTheme.typography.labelLarge,
            color = c.secondary,
            modifier = Modifier.padding(bottom = 10.dp),
            maxLines = 1,
        )
    }
}

enum class TabDestination { SCAN, LIST, REPORT, SETTINGS }

/** Tab bar inferior: Escanear · Lista · Relatório · Ajustes. */
@Composable
fun CatracaTabBar(current: TabDestination, onSelect: (TabDestination) -> Unit) {
    val c = PortariaTheme.colors
    Column(modifier = Modifier.fillMaxWidth().background(c.asphalt)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.hairline))
        Row(modifier = Modifier.fillMaxWidth()) {
            TabItem(
                label = stringResource(R.string.nav_scan),
                selected = current == TabDestination.SCAN,
                modifier = Modifier.weight(1f),
                onClick = { onSelect(TabDestination.SCAN) },
            ) { color -> IconScan(color) }
            TabItem(
                label = stringResource(R.string.nav_list),
                selected = current == TabDestination.LIST,
                modifier = Modifier.weight(1f),
                onClick = { onSelect(TabDestination.LIST) },
            ) { color -> IconList(color) }
            TabItem(
                label = stringResource(R.string.nav_report),
                selected = current == TabDestination.REPORT,
                modifier = Modifier.weight(1f),
                onClick = { onSelect(TabDestination.REPORT) },
            ) { color -> IconReport(color) }
            TabItem(
                label = stringResource(R.string.nav_settings),
                selected = current == TabDestination.SETTINGS,
                modifier = Modifier.weight(1f),
                onClick = { onSelect(TabDestination.SETTINGS) },
            ) { color -> IconSettings(color) }
        }
    }
}

@Composable
private fun TabItem(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    icon: @Composable (Color) -> Unit,
) {
    val c = PortariaTheme.colors
    val color = if (selected) c.action else c.secondary
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .semantics { this.selected = selected; role = Role.Tab }
            .padding(vertical = 8.dp)
            .heightIn(min = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        icon(color)
        Spacer(Modifier.height(4.dp))
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1)
    }
}

@Composable
fun IconScan(color: Color, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier = modifier) {
        val stroke = max(size.minDimension * 0.09f, 2f)
        val arm = size.minDimension * 0.34f
        val w = size.width
        val h = size.height
        // cantos do retículo
        drawLine(color, Offset(0f, arm), Offset(0f, 0f), stroke, StrokeCap.Square)
        drawLine(color, Offset(0f, 0f), Offset(arm, 0f), stroke, StrokeCap.Square)
        drawLine(color, Offset(w - arm, 0f), Offset(w, 0f), stroke, StrokeCap.Square)
        drawLine(color, Offset(w, 0f), Offset(w, arm), stroke, StrokeCap.Square)
        drawLine(color, Offset(w, h - arm), Offset(w, h), stroke, StrokeCap.Square)
        drawLine(color, Offset(w, h), Offset(w - arm, h), stroke, StrokeCap.Square)
        drawLine(color, Offset(arm, h), Offset(0f, h), stroke, StrokeCap.Square)
        drawLine(color, Offset(0f, h), Offset(0f, h - arm), stroke, StrokeCap.Square)
        drawLine(color, Offset(0f, h / 2f), Offset(w, h / 2f), stroke, StrokeCap.Square)
    }
}

@Composable
fun IconList(color: Color, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier = modifier) {
        val stroke = max(size.minDimension * 0.09f, 2f)
        listOf(0.22f, 0.5f, 0.78f).forEach { y ->
            drawLine(color, Offset(size.width * 0.08f, size.height * y), Offset(size.width * 0.92f, size.height * y), stroke, StrokeCap.Square)
        }
    }
}

@Composable
fun IconReport(color: Color, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier = modifier) {
        val stroke = max(size.minDimension * 0.09f, 2f)
        val base = size.height * 0.92f
        drawLine(color, Offset(0f, base), Offset(size.width, base), stroke, StrokeCap.Square)
        listOf(0.18f to 0.45f, 0.5f to 0.75f, 0.82f to 0.3f).forEach { (x, top) ->
            drawLine(
                color,
                Offset(size.width * x, base),
                Offset(size.width * x, size.height * (1f - top)),
                stroke * 1.6f,
                StrokeCap.Square,
            )
        }
    }
}

@Composable
fun IconSettings(color: Color, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier = modifier) {
        val stroke = max(size.minDimension * 0.09f, 2f)
        drawCircle(color, radius = size.minDimension * 0.34f, style = Stroke(width = stroke))
        drawCircle(color, radius = size.minDimension * 0.12f, style = Stroke(width = stroke))
    }
}

@Composable
fun IconFlash(color: Color, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier = modifier) {
        val path = Path().apply {
            moveTo(size.width * 0.55f, 0f)
            lineTo(size.width * 0.2f, size.height * 0.55f)
            lineTo(size.width * 0.45f, size.height * 0.55f)
            lineTo(size.width * 0.38f, size.height)
            lineTo(size.width * 0.82f, size.height * 0.42f)
            lineTo(size.width * 0.55f, size.height * 0.42f)
            close()
        }
        drawPath(path, color)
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

@Composable
fun ResultIconValid(color: Color, modifier: Modifier = Modifier.size(56.dp)) {
    Canvas(modifier = modifier) {
        val stroke = max(size.minDimension * 0.11f, 6f)
        val path = Path().apply {
            moveTo(size.width * 0.08f, size.height * 0.55f)
            lineTo(size.width * 0.38f, size.height * 0.85f)
            lineTo(size.width * 0.94f, size.height * 0.15f)
        }
        drawPath(path = path, color = color, style = Stroke(width = stroke, cap = StrokeCap.Square, join = StrokeJoin.Miter))
    }
}

@Composable
fun ResultIconAlreadyUsed(color: Color, modifier: Modifier = Modifier.size(56.dp)) {
    Canvas(modifier = modifier) {
        val stroke = max(size.minDimension * 0.1f, 6f)
        val r = size.minDimension * 0.42f
        val c = Offset(size.width / 2f, size.height / 2f)
        drawCircle(color = color, radius = r, style = Stroke(width = stroke))
        drawLine(color, Offset(c.x, c.y - r * 0.55f), Offset(c.x, c.y + stroke * 0.2f), strokeWidth = stroke, cap = StrokeCap.Square)
        drawLine(color, Offset(c.x, c.y), Offset(c.x + r * 0.45f, c.y), strokeWidth = stroke, cap = StrokeCap.Square)
    }
}

@Composable
fun ResultIconInvalid(color: Color, modifier: Modifier = Modifier.size(56.dp)) {
    Canvas(modifier = modifier) {
        val stroke = max(size.minDimension * 0.11f, 6f)
        val pad = size.minDimension * 0.14f
        drawLine(color, Offset(pad, pad), Offset(size.width - pad, size.height - pad), strokeWidth = stroke, cap = StrokeCap.Square)
        drawLine(color, Offset(size.width - pad, pad), Offset(pad, size.height - pad), strokeWidth = stroke, cap = StrokeCap.Square)
    }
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
            Text(title, style = MaterialTheme.typography.titleMedium, color = c.bone)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = c.secondary)
        }
        Box(
            modifier = Modifier
                .border(1.dp, if (active) c.action else c.hairline, RectangleShape)
                .background(c.slate)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                value.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = if (active) c.action else c.secondary,
                maxLines = 1,
            )
        }
    }
}

/** Título de tela com voltar opcional, no padrão Catraca. */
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
                    .border(1.dp, c.hairline, RectangleShape)
                    .clickable(onClick = onBack)
                    .semantics { contentDescription = cd; role = Role.Button },
                contentAlignment = Alignment.Center,
            ) {
                Text("←", style = MaterialTheme.typography.titleMedium, color = c.bone)
            }
            Spacer(Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title.uppercase(),
                style = MaterialTheme.typography.titleLarge,
                color = c.bone,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = c.secondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailing()
    }
}

/** Selo de sync do topo: ONLINE/OFFLINE · N PEND. */
@Composable
fun SyncSeal(online: Boolean, pending: Int, onClick: () -> Unit) {
    val c = PortariaTheme.colors
    val label = when {
        !online -> stringResource(R.string.seal_offline, pending)
        pending > 0 -> stringResource(R.string.seal_online_pending, pending)
        else -> stringResource(R.string.seal_online)
    }
    Box(
        modifier = Modifier
            .border(1.dp, c.hairline, RectangleShape)
            .background(c.slate)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .heightIn(min = 32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).background(if (online) c.bone else c.action))
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = c.bone, maxLines = 1)
        }
    }
}

/** Barra de ocupação amarela sobre trilho grafite. */
@Composable
fun OccupancyBar(fraction: Float, modifier: Modifier = Modifier) {
    val c = PortariaTheme.colors
    Box(modifier = modifier.fillMaxWidth().height(8.dp).background(c.hairline)) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(8.dp)
                .background(c.action)
        )
    }
}
