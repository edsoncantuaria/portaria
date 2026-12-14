package app.portaria.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.portaria.R
import app.portaria.domain.CsvImport
import app.portaria.domain.ImportedGuest
import app.portaria.domain.TicketType
import app.portaria.ui.theme.PortariaTheme
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Criar evento em 3 passos: dados, cotas e importação CSV. */
@Composable
fun NewEventScreen(
    onBack: () -> Unit,
    onCreate: (
        name: String,
        venue: String,
        startsAt: Instant,
        quotas: Map<TicketType, Int>,
        guests: List<ImportedGuest>,
    ) -> Unit,
) {
    val c = PortariaTheme.colors
    var step by rememberSaveable { mutableIntStateOf(1) }
    var name by rememberSaveable { mutableStateOf("") }
    var venue by rememberSaveable { mutableStateOf("") }
    val datePattern = stringResource(R.string.date_pattern_input)
    var dateText by rememberSaveable {
        mutableStateOf(LocalDate.now().format(DateTimeFormatter.ofPattern(datePattern)))
    }
    var timeText by rememberSaveable { mutableStateOf("19:00") }
    var quotaVip by rememberSaveable { mutableStateOf("40") }
    var quotaPista by rememberSaveable { mutableStateOf("160") }
    var quotaStaff by rememberSaveable { mutableStateOf("40") }
    var quotaMeia by rememberSaveable { mutableStateOf("0") }
    var csvText by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    val errName = stringResource(R.string.new_event_error_name)
    val errDate = stringResource(R.string.new_event_error_date)
    val errQuota = stringResource(R.string.new_event_error_quota)
    val imported = remember(csvText) { CsvImport.parse(csvText) }

    fun parseStartsAt(): Instant? {
        return try {
            val date = LocalDate.parse(dateText.trim(), DateTimeFormatter.ofPattern(datePattern))
            val time = LocalTime.parse(timeText.trim(), DateTimeFormatter.ofPattern("HH:mm"))
            date.atTime(time).atZone(ZoneId.systemDefault()).toInstant()
        } catch (_: Exception) {
            null
        }
    }

    fun quotas(): Map<TicketType, Int>? {
        val values = listOf(quotaVip, quotaPista, quotaStaff, quotaMeia)
            .map { it.trim().toIntOrNull() }
        if (values.any { it == null || it < 0 }) return null
        return mapOf(
            TicketType.VIP to values[0]!!,
            TicketType.PISTA to values[1]!!,
            TicketType.STAFF to values[2]!!,
            TicketType.MEIA to values[3]!!,
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(c.asphalt)) {
        ScreenHeader(
            title = stringResource(R.string.new_event_title),
            subtitle = stringResource(R.string.new_event_step, step),
            onBack = onBack,
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                repeat(3) { index ->
                    Box(
                        Modifier
                            .weight(1f)
                            .height(4.dp)
                            .background(if (index < step) c.action else c.hairline)
                    )
                }
            }
            Spacer(Modifier.height(20.dp))

            when (step) {
                1 -> {
                    Text(stringResource(R.string.new_event_step1), style = MaterialTheme.typography.titleLarge, color = c.bone)
                    Spacer(Modifier.height(16.dp))
                    FieldLabel(stringResource(R.string.new_event_name))
                    PortariaTextField(value = name, onValueChange = { name = it }, label = stringResource(R.string.new_event_name_hint))
                    Spacer(Modifier.height(14.dp))
                    FieldLabel(stringResource(R.string.new_event_venue))
                    PortariaTextField(value = venue, onValueChange = { venue = it }, label = stringResource(R.string.new_event_venue_hint))
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            FieldLabel(stringResource(R.string.new_event_date))
                            PortariaTextField(
                                value = dateText,
                                onValueChange = { dateText = it },
                                label = stringResource(R.string.new_event_date_hint),
                                keyboardType = KeyboardType.Number,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            FieldLabel(stringResource(R.string.new_event_time))
                            PortariaTextField(
                                value = timeText,
                                onValueChange = { timeText = it },
                                label = stringResource(R.string.new_event_time_hint),
                                keyboardType = KeyboardType.Number,
                            )
                        }
                    }
                }
                2 -> {
                    Text(stringResource(R.string.new_event_step2), style = MaterialTheme.typography.titleLarge, color = c.bone)
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.new_event_quota_body), style = MaterialTheme.typography.bodyMedium, color = c.secondary)
                    Spacer(Modifier.height(16.dp))
                    QuotaField(TicketType.VIP.name, quotaVip) { quotaVip = it }
                    QuotaField(TicketType.PISTA.name, quotaPista) { quotaPista = it }
                    QuotaField(TicketType.STAFF.name, quotaStaff) { quotaStaff = it }
                    QuotaField(TicketType.MEIA.name, quotaMeia) { quotaMeia = it }
                    val totalQuota = quotas()?.values?.sum()
                    if (totalQuota != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            stringResource(R.string.new_event_quota_total, totalQuota),
                            style = MaterialTheme.typography.labelMedium,
                            color = c.bone,
                        )
                    }
                }
                else -> {
                    Text(stringResource(R.string.new_event_step3), style = MaterialTheme.typography.titleLarge, color = c.bone)
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.new_event_csv_body), style = MaterialTheme.typography.bodyMedium, color = c.secondary)
                    Spacer(Modifier.height(16.dp))
                    PortariaTextField(
                        value = csvText,
                        onValueChange = { csvText = it },
                        label = stringResource(R.string.new_event_csv_hint),
                        singleLine = false,
                        minLines = 6,
                    )
                    Spacer(Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, c.hairline, RectangleShape)
                            .background(c.slate)
                            .padding(14.dp),
                    ) {
                        Column {
                            Text(
                                stringResource(R.string.new_event_csv_preview, imported.guests.size),
                                style = MaterialTheme.typography.titleMedium,
                                color = c.bone,
                            )
                            val byType = imported.guests.groupingBy { it.type }.eachCount()
                            val summary = TicketType.entries
                                .mapNotNull { type -> byType[type]?.let { "${type.name} $it" } }
                                .joinToString(" · ")
                            if (summary.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(summary, style = MaterialTheme.typography.labelSmall, color = c.secondary)
                            }
                            if (imported.errors.isNotEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    stringResource(
                                        R.string.new_event_csv_errors,
                                        imported.errors.joinToString(", "),
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = c.invalidText,
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                stringResource(R.string.new_event_csv_walkin),
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.secondary,
                            )
                        }
                    }
                }
            }

            if (error != null) {
                Spacer(Modifier.height(14.dp))
                Text(error!!, style = MaterialTheme.typography.bodyMedium, color = c.invalidText)
            }
            Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                if (step > 1) {
                    SecondaryButton(
                        text = stringResource(R.string.action_back),
                        onClick = { step -= 1; error = null },
                        modifier = Modifier.weight(1f),
                    )
                }
                PrimaryButton(
                    text = stringResource(if (step < 3) R.string.new_event_next else R.string.new_event_create),
                    onClick = {
                        when (step) {
                            1 -> {
                                error = when {
                                    name.isBlank() -> errName
                                    parseStartsAt() == null -> errDate
                                    else -> null
                                }
                                if (error == null) step = 2
                            }
                            2 -> {
                                error = if (quotas() == null) errQuota else null
                                if (error == null) step = 3
                            }
                            else -> {
                                val startsAt = parseStartsAt()
                                val quotaMap = quotas()
                                if (startsAt != null && quotaMap != null) {
                                    onCreate(name.trim(), venue.trim(), startsAt, quotaMap, imported.guests)
                                } else {
                                    error = errDate
                                }
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun QuotaField(label: String, value: String, onChange: (String) -> Unit) {
    Column(modifier = Modifier.padding(bottom = 14.dp)) {
        FieldLabel(label)
        PortariaTextField(
            value = value,
            onValueChange = { onChange(it.filter { ch -> ch.isDigit() }.take(5)) },
            label = label,
            keyboardType = KeyboardType.Number,
        )
    }
}

/** Walk-in: adicionar convidado na porta e registrar a entrada. */
@Composable
fun WalkInScreen(
    onBack: () -> Unit,
    onAdd: (name: String, type: TicketType, done: (Boolean) -> Unit) -> Unit,
) {
    val c = PortariaTheme.colors
    var name by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf(TicketType.PISTA.name) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val errName = stringResource(R.string.walkin_error_name)

    Column(modifier = Modifier.fillMaxSize().background(c.asphalt)) {
        ScreenHeader(
            title = stringResource(R.string.walkin_title),
            subtitle = stringResource(R.string.walkin_subtitle),
            onBack = onBack,
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            FieldLabel(stringResource(R.string.walkin_name))
            PortariaTextField(value = name, onValueChange = { name = it }, label = stringResource(R.string.walkin_name_hint))
            Spacer(Modifier.height(18.dp))
            FieldLabel(stringResource(R.string.detail_type))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TicketType.entries.forEach { ticketType ->
                    CatracaChip(ticketType.name, type == ticketType.name) { type = ticketType.name }
                }
            }
            if (error != null) {
                Spacer(Modifier.height(14.dp))
                Text(error!!, style = MaterialTheme.typography.bodyMedium, color = c.invalidText)
            }
            Spacer(Modifier.height(24.dp))
            PrimaryButton(
                text = stringResource(R.string.walkin_confirm),
                onClick = {
                    if (name.isBlank()) {
                        error = errName
                    } else {
                        onAdd(name.trim(), TicketType.valueOf(type)) { ok ->
                            if (ok) onBack() else error = errName
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.walkin_body),
                style = MaterialTheme.typography.bodyMedium,
                color = c.secondary,
            )
        }
    }
}
