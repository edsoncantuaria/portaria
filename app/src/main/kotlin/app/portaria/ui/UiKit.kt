package app.portaria.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import app.portaria.ui.theme.PortariaTheme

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
