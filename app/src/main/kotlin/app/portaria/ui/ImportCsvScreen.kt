package app.portaria.ui

import androidx.compose.foundation.background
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.portaria.R
import app.portaria.domain.CsvImport
import app.portaria.domain.CsvImportResult
import app.portaria.domain.ImportedGuest
import app.portaria.domain.TicketType
import app.portaria.ui.theme.PortariaTheme

/** Campo para colar o CSV com prévia e linhas rejeitadas. */
@Composable
fun CsvPasteBlock(text: String, parsed: CsvImportResult, onText: (String) -> Unit) {
    val c = PortariaTheme.colors
    Text(stringResource(R.string.new_event_csv_body), style = MaterialTheme.typography.bodyMedium, color = c.ink2)
    Spacer(Modifier.height(16.dp))
    PortariaTextField(
        value = text,
        onValueChange = onText,
        label = stringResource(R.string.new_event_csv_hint),
        singleLine = false,
        minLines = 6,
    )
    Spacer(Modifier.height(14.dp))
    Column(modifier = Modifier.fillMaxWidth().panel(c.line, c.surface).padding(14.dp)) {
        Text(
            stringResource(R.string.new_event_csv_preview, parsed.guests.size),
            style = MaterialTheme.typography.titleMedium,
            color = c.ink,
        )
        val byType = parsed.guests.groupingBy { it.type }.eachCount()
        val summary = TicketType.entries
            .mapNotNull { type -> byType[type]?.let { "${type.name} $it" } }
            .joinToString(" · ")
        if (summary.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(summary, style = MaterialTheme.typography.labelSmall, color = c.ink2)
        }
        if (parsed.errors.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.new_event_csv_errors, parsed.errors.joinToString(", ")),
                style = MaterialTheme.typography.bodyMedium,
                color = c.invalidText,
            )
        }
    }
}

/** Importa convidados para o evento ativo. */
@Composable
fun ImportCsvScreen(
    eventClosed: Boolean,
    onBack: () -> Unit,
    onImport: (guests: List<ImportedGuest>, done: (Int) -> Unit) -> Unit,
) {
    val c = PortariaTheme.colors
    var csvText by rememberSaveable { mutableStateOf("") }
    var nothingNew by rememberSaveable { mutableStateOf(false) }
    val parsed = remember(csvText) { CsvImport.parse(csvText) }

    Column(modifier = Modifier.fillMaxSize().background(c.bg)) {
        ScreenHeader(title = stringResource(R.string.import_csv_title), onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            CsvPasteBlock(csvText, parsed) { csvText = it; nothingNew = false }
            if (nothingNew || eventClosed) {
                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(if (eventClosed) R.string.scan_event_closed else R.string.import_csv_nothing_new),
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.ink,
                )
            }
            Spacer(Modifier.height(24.dp))
            PrimaryButton(
                text = stringResource(R.string.import_csv_confirm, parsed.guests.size),
                onClick = {
                    onImport(parsed.guests) { added -> if (added > 0) onBack() else nothingNew = true }
                },
                enabled = parsed.guests.isNotEmpty() && !eventClosed,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}
