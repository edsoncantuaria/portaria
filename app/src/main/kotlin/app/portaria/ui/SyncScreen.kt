package app.portaria.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.portaria.R
import app.portaria.ui.theme.PortariaTheme
import java.time.Instant

@Composable
fun SyncScreen(
    pending: Int,
    lastSyncEpochMs: Long,
    lastError: String?,
    clockSkewMinutes: Long,
    onBack: () -> Unit,
    onSyncNow: () -> Unit,
) {
    val c = PortariaTheme.colors
    Column(modifier = Modifier.fillMaxSize().background(c.asphalt).verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_back).uppercase(), color = c.secondary, style = MaterialTheme.typography.labelMedium)
            }
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.sync_title),
                style = MaterialTheme.typography.headlineMedium,
                color = c.bone,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(20.dp))
        DetailLine(stringResource(R.string.sync_pending), pending.toString())
        val last = if (lastSyncEpochMs <= 0L) stringResource(R.string.sync_never) else formatTime(Instant.ofEpochMilli(lastSyncEpochMs))
        DetailLine(stringResource(R.string.sync_last), last)
        if (clockSkewMinutes != 0L) {
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.sync_clock_skew, "${clockSkewMinutes} min"), color = c.warning, style = MaterialTheme.typography.bodyMedium)
        }
        if (!lastError.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.sync_error, lastError), color = c.invalidText, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(24.dp))
        PrimaryButton(text = stringResource(R.string.sync_force), onClick = onSyncNow, modifier = Modifier.fillMaxWidth())
    }
}
