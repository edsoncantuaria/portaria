package app.portaria.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

// Família única: grade 24×24, traço de 1,75dp, pontas e junções arredondadas.

@Composable
private fun LineIcon(modifier: Modifier, draw: DrawScope.(u: Float, stroke: Stroke) -> Unit) {
    Canvas(modifier = modifier) {
        draw(
            size.minDimension / 24f,
            Stroke(width = 1.75.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

/** Desenha uma polilinha com coordenadas na grade 24×24. */
private fun DrawScope.stroke(color: Color, u: Float, style: Stroke, vararg points: Pair<Float, Float>) {
    val path = Path()
    points.forEachIndexed { index, (x, y) ->
        if (index == 0) path.moveTo(x * u, y * u) else path.lineTo(x * u, y * u)
    }
    drawPath(path, color, style = style)
}

@Composable
fun IconScan(color: Color, modifier: Modifier = Modifier.size(22.dp)) = LineIcon(modifier) { u, s ->
    stroke(color, u, s, 3f to 8f, 3f to 3f, 8f to 3f)
    stroke(color, u, s, 16f to 3f, 21f to 3f, 21f to 8f)
    stroke(color, u, s, 21f to 16f, 21f to 21f, 16f to 21f)
    stroke(color, u, s, 8f to 21f, 3f to 21f, 3f to 16f)
    stroke(color, u, s, 3f to 12f, 21f to 12f)
}

@Composable
fun IconList(color: Color, modifier: Modifier = Modifier.size(22.dp)) = LineIcon(modifier) { u, s ->
    listOf(6f, 12f, 18f).forEach { y ->
        stroke(color, u, s, 4f to y, 4.1f to y)
        stroke(color, u, s, 9f to y, 21f to y)
    }
}

@Composable
fun IconReport(color: Color, modifier: Modifier = Modifier.size(22.dp)) = LineIcon(modifier) { u, s ->
    stroke(color, u, s, 3f to 21f, 21f to 21f)
    stroke(color, u, s, 6f to 17f, 6f to 11f)
    stroke(color, u, s, 12f to 17f, 12f to 4f)
    stroke(color, u, s, 18f to 17f, 18f to 8f)
}

@Composable
fun IconSettings(color: Color, modifier: Modifier = Modifier.size(22.dp)) = LineIcon(modifier) { u, s ->
    listOf(6f to 15f, 12f to 8f, 18f to 13f).forEach { (y, knob) ->
        stroke(color, u, s, 3f to y, (knob - 2.5f) to y)
        stroke(color, u, s, (knob + 2.5f) to y, 21f to y)
        drawCircle(color, radius = 2.5f * u, center = Offset(knob * u, y * u), style = s)
    }
}

@Composable
fun IconFlash(color: Color, modifier: Modifier = Modifier.size(22.dp)) = LineIcon(modifier) { u, s ->
    stroke(color, u, s, 13f to 2f, 5f to 14f, 11f to 14f, 10f to 22f, 19f to 10f, 13f to 10f, 13f to 2f)
}

@Composable
fun IconEvents(color: Color, modifier: Modifier = Modifier.size(22.dp)) = LineIcon(modifier) { u, s ->
    drawRoundRect(color, Offset(3f * u, 5f * u), Size(18f * u, 16f * u), CornerRadius(2f * u), style = s)
    stroke(color, u, s, 3f to 10f, 21f to 10f)
    stroke(color, u, s, 8f to 3f, 8f to 7f)
    stroke(color, u, s, 16f to 3f, 16f to 7f)
}

@Composable
fun IconBack(color: Color, modifier: Modifier = Modifier.size(22.dp)) = LineIcon(modifier) { u, s ->
    stroke(color, u, s, 20f to 12f, 4f to 12f)
    stroke(color, u, s, 10f to 6f, 4f to 12f, 10f to 18f)
}

@Composable
fun IconInfo(color: Color, modifier: Modifier = Modifier.size(22.dp)) = LineIcon(modifier) { u, s ->
    drawCircle(color, radius = 9f * u, center = Offset(12f * u, 12f * u), style = s)
    stroke(color, u, s, 12f to 11f, 12f to 16.5f)
    stroke(color, u, s, 12f to 7.5f, 12f to 7.6f)
}

@Composable
fun IconBackspace(color: Color, modifier: Modifier = Modifier.size(22.dp)) = LineIcon(modifier) { u, s ->
    stroke(color, u, s, 8f to 5f, 21f to 5f, 21f to 19f, 8f to 19f, 2f to 12f, 8f to 5f)
    stroke(color, u, s, 11f to 9f, 17f to 15f)
    stroke(color, u, s, 17f to 9f, 11f to 15f)
}

// Ícones de veredito: mais pesados para leitura a 1 metro.

private fun DrawScope.verdictStroke() =
    Stroke(width = size.minDimension * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)

@Composable
fun ResultIconValid(color: Color, modifier: Modifier = Modifier.size(56.dp)) {
    Canvas(modifier = modifier) {
        stroke(color, size.minDimension / 24f, verdictStroke(), 3f to 13f, 9f to 19f, 21f to 5f)
    }
}

@Composable
fun ResultIconAlreadyUsed(color: Color, modifier: Modifier = Modifier.size(56.dp)) {
    Canvas(modifier = modifier) {
        val u = size.minDimension / 24f
        val s = verdictStroke()
        drawCircle(color, radius = 10f * u, center = Offset(12f * u, 12f * u), style = s)
        stroke(color, u, s, 12f to 7f, 12f to 12f, 16f to 12f)
    }
}

@Composable
fun ResultIconInvalid(color: Color, modifier: Modifier = Modifier.size(56.dp)) {
    Canvas(modifier = modifier) {
        val u = size.minDimension / 24f
        val s = verdictStroke()
        stroke(color, u, s, 5f to 5f, 19f to 19f)
        stroke(color, u, s, 19f to 5f, 5f to 19f)
    }
}
