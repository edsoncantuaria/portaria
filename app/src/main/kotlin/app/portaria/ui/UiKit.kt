package app.portaria.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
fun PortariaTextField(value: String, onValueChange: (String) -> Unit, label: String, modifier: Modifier = Modifier) {
    val c = PortariaTheme.colors
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        shape = RectangleShape,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = c.bone,
            unfocusedBorderColor = c.hairline,
            focusedLabelColor = c.bone,
            unfocusedLabelColor = c.secondary,
            cursorColor = c.bone,
            focusedTextColor = c.bone,
            unfocusedTextColor = c.bone,
            focusedContainerColor = c.slate,
            unfocusedContainerColor = c.slate,
        ),
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
    )
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val c = PortariaTheme.colors
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RectangleShape,
        border = BorderStroke(2.dp, c.valid),
        colors = ButtonDefaults.buttonColors(containerColor = c.valid, contentColor = c.validOnFilled, disabledContainerColor = c.slate, disabledContentColor = c.secondary),
        modifier = modifier.heightIn(min = 56.dp),
    ) {
        Text(text.uppercase(), style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = PortariaTheme.colors
    OutlinedButton(
        onClick = onClick,
        shape = RectangleShape,
        border = BorderStroke(2.dp, c.hairline),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = c.bone),
        modifier = modifier.heightIn(min = 56.dp),
    ) {
        Text(text.uppercase(), style = MaterialTheme.typography.labelLarge)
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
            val candidate = base.copy(fontSize = size.sp, lineHeight = (size * 1.06f).sp)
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
            style = base.copy(fontSize = chosen, lineHeight = (chosen.value * 1.06f).sp),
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
fun TicketTypeChip(text: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .border(1.dp, color, RectangleShape)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(text.uppercase(), style = MaterialTheme.typography.labelMedium, color = color)
    }
}

@Composable
fun ResultIconValid(color: Color, modifier: Modifier = Modifier.size(72.dp)) {
    Canvas(modifier = modifier) {
        val stroke = max(size.minDimension * 0.08f, 6f)
        drawRect(color = color, style = Stroke(width = stroke))
        val path = Path().apply {
            moveTo(size.width * 0.24f, size.height * 0.52f)
            lineTo(size.width * 0.42f, size.height * 0.70f)
            lineTo(size.width * 0.76f, size.height * 0.32f)
        }
        drawPath(path = path, color = color, style = Stroke(width = stroke, cap = StrokeCap.Square, join = StrokeJoin.Miter))
    }
}

@Composable
fun ResultIconAlreadyUsed(color: Color, modifier: Modifier = Modifier.size(72.dp)) {
    Canvas(modifier = modifier) {
        val stroke = max(size.minDimension * 0.08f, 6f)
        val r = size.minDimension * 0.34f
        val c = Offset(size.width / 2f, size.height / 2f)
        drawCircle(color = color, radius = r, style = Stroke(width = stroke))
        drawLine(color, Offset(c.x, c.y - r * 0.55f), Offset(c.x, c.y + stroke * 0.2f), strokeWidth = stroke, cap = StrokeCap.Square)
        drawLine(color, Offset(c.x, c.y), Offset(c.x + r * 0.45f, c.y), strokeWidth = stroke, cap = StrokeCap.Square)
    }
}

@Composable
fun ResultIconInvalid(color: Color, modifier: Modifier = Modifier.size(72.dp)) {
    Canvas(modifier = modifier) {
        val stroke = max(size.minDimension * 0.08f, 6f)
        val pad = size.minDimension * 0.22f
        drawRect(color = color, style = Stroke(width = stroke))
        drawLine(color, Offset(pad, pad), Offset(size.width - pad, size.height - pad), strokeWidth = stroke, cap = StrokeCap.Square)
        drawLine(color, Offset(size.width - pad, pad), Offset(pad, size.height - pad), strokeWidth = stroke, cap = StrokeCap.Square)
    }
}
