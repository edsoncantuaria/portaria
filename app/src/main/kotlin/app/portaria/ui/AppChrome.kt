package app.portaria.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.portaria.R
import app.portaria.ui.theme.PortariaTheme

enum class TabDestination { SCAN, LIST, REPORT, SETTINGS }

/** Barra operacional no topo, conteúdo da tela e as quatro abas fixas. */
@Composable
fun AppChrome(
    eventName: String,
    gate: String,
    entered: Int,
    total: Int,
    online: Boolean,
    pending: Int,
    tab: TabDestination,
    onMenu: () -> Unit = {},
    onSync: () -> Unit = {},
    onTab: (TabDestination) -> Unit = {},
    content: @Composable () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().background(PortariaTheme.colors.bg)) {
        TopBar(eventName, gate, entered, total, online, pending, onMenu, onSync)
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) { content() }
        TabBar(current = tab, onSelect = onTab)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TopBar(
    eventName: String,
    gate: String,
    entered: Int,
    total: Int,
    online: Boolean,
    pending: Int,
    onMenu: () -> Unit,
    onSync: () -> Unit,
) {
    val c = PortariaTheme.colors
    Column(modifier = Modifier.fillMaxWidth().background(c.surface)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val menuCd = stringResource(R.string.cd_events)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .border(1.dp, c.line, MaterialTheme.shapes.small)
                    .clickable(onClick = onMenu)
                    .semantics { contentDescription = menuCd; role = Role.Button },
                contentAlignment = Alignment.Center,
            ) {
                IconEvents(c.ink)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(eventName, style = MaterialTheme.typography.titleLarge, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(gate.uppercase(), style = MaterialTheme.typography.labelSmall, color = c.ink2, maxLines = 1)
            }
        }
        // FlowRow: com fonte grande o selo desce de linha em vez de cortar a lotação.
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.topbar_occupancy, entered, total),
                style = MaterialTheme.typography.labelMedium,
                color = c.ink,
                maxLines = 1,
                modifier = Modifier.padding(end = 8.dp),
            )
            SyncSeal(online = online, pending = pending, onClick = onSync)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
    }
}

/** Selo de sync do topo: ONLINE/OFFLINE · N PENDING, abre a tela de Sync. */
@Composable
private fun SyncSeal(online: Boolean, pending: Int, onClick: () -> Unit) {
    val c = PortariaTheme.colors
    val label = when {
        !online -> stringResource(R.string.seal_offline, pending)
        pending > 0 -> stringResource(R.string.seal_online_pending, pending)
        else -> stringResource(R.string.seal_online)
    }
    Row(
        modifier = Modifier
            .panel(if (online) c.line else c.accent, if (online) c.recess else c.accentSoft)
            .clickable(onClick = onClick)
            .semantics { role = Role.Button }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(8.dp).background(if (online) c.ink2 else c.accent, MaterialTheme.shapes.extraSmall))
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = c.ink, maxLines = 1)
    }
}

@Composable
private fun TabBar(current: TabDestination, onSelect: (TabDestination) -> Unit) {
    val c = PortariaTheme.colors
    Column(modifier = Modifier.fillMaxWidth().background(c.surface)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
        Row(modifier = Modifier.fillMaxWidth()) {
            TabDestination.entries.forEach { destination ->
                val label = stringResource(
                    when (destination) {
                        TabDestination.SCAN -> R.string.nav_scan
                        TabDestination.LIST -> R.string.nav_list
                        TabDestination.REPORT -> R.string.nav_report
                        TabDestination.SETTINGS -> R.string.nav_settings
                    }
                )
                TabItem(
                    label = label,
                    selected = current == destination,
                    modifier = Modifier.weight(1f),
                    onClick = { onSelect(destination) },
                ) { color ->
                    when (destination) {
                        TabDestination.SCAN -> IconScan(color)
                        TabDestination.LIST -> IconList(color)
                        TabDestination.REPORT -> IconReport(color)
                        TabDestination.SETTINGS -> IconSettings(color)
                    }
                }
            }
        }
    }
}

/** Filete de 2dp que marca a aba ativa (abas inferiores e sub-abas). */
@Composable
fun TabFilament(selected: Boolean) {
    val shown by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = if (rememberStillMotion()) snap() else tween(MOTION_MS),
        label = "tabFilament",
    )
    val accent: Color = PortariaTheme.colors.accent
    Box(
        Modifier
            .fillMaxWidth()
            .height(2.dp)
            .graphicsLayer {
                alpha = shown
                scaleX = 0.4f + 0.6f * shown
            }
            .background(accent)
    )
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
    val color = if (selected) c.accent else c.ink2
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .semantics { this.selected = selected; role = Role.Tab }
            .heightIn(min = 56.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TabFilament(selected)
        Spacer(Modifier.height(8.dp))
        icon(color)
        Spacer(Modifier.height(4.dp))
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1)
        Spacer(Modifier.height(8.dp))
    }
}
