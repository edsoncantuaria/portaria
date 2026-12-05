package app.portaria.ui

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.portaria.R
import app.portaria.ui.theme.PortariaTheme

@Composable
fun SettingsScreen(
    sound: Boolean,
    vibration: Boolean,
    largeFont: Boolean,
    onBack: () -> Unit,
    onSound: (Boolean) -> Unit,
    onVibration: (Boolean) -> Unit,
    onLargeFont: (Boolean) -> Unit,
) {
    val c = PortariaTheme.colors
    Column(modifier = Modifier.fillMaxSize().background(c.asphalt).verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_back).uppercase(), color = c.secondary, style = MaterialTheme.typography.labelMedium)
            }
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                color = c.bone,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(20.dp))
        SettingToggle(stringResource(R.string.settings_sound), sound, onSound)
        SettingToggle(stringResource(R.string.settings_vibration), vibration, onVibration)
        SettingToggle(stringResource(R.string.settings_large_font), largeFont, onLargeFont)
        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.settings_about), style = MaterialTheme.typography.titleLarge, color = c.bone)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.settings_version, app.portaria.BuildConfig.VERSION_NAME), style = MaterialTheme.typography.bodyMedium, color = c.secondary)
    }
}

@Composable
private fun SettingToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val c = PortariaTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable { onChange(!checked) }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = c.bone)
        Box(
            modifier = Modifier
                .border(2.dp, if (checked) c.valid else c.hairline, RectangleShape)
                .background(if (checked) c.valid else c.slate)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = if (checked) stringResource(R.string.toggle_on) else stringResource(R.string.toggle_off),
                style = MaterialTheme.typography.labelLarge,
                color = if (checked) c.validOnFilled else c.secondary,
            )
        }
    }
}
