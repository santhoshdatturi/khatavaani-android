package khatavaani.core.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import khatavaani.core.model.SupportedLanguage
import khatavaani.core.ui.theme.KhataVaaniTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageSelector(
  selectedLanguage: SupportedLanguage,
  onLanguageSelected: (SupportedLanguage) -> Unit,
  modifier: Modifier = Modifier,
  label: String = "Preferred Language",
) {
  var expanded by remember { mutableStateOf(false) }

  ExposedDropdownMenuBox(
    expanded = expanded,
    onExpandedChange = { expanded = !expanded },
    modifier = modifier.fillMaxWidth(),
  ) {
    OutlinedTextField(
      value = "${selectedLanguage.nativeName} (${selectedLanguage.englishName})",
      onValueChange = {},
      readOnly = true,
      label = { Text(label) },
      shape = MaterialTheme.shapes.medium,
      colors = OutlinedTextFieldDefaults.colors(
        unfocusedBorderColor = KhataVaaniTheme.colors.inputBorder,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
      ),
      trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
      modifier = Modifier
        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
        .fillMaxWidth(),
    )

    ExposedDropdownMenu(
      expanded = expanded,
      onDismissRequest = { expanded = false },
      containerColor = KhataVaaniTheme.colors.card,
    ) {
      SupportedLanguage.entries.forEach { language ->
        DropdownMenuItem(
          text = {
            Text(
              text = "${language.nativeName} • ${language.englishName}",
              style = MaterialTheme.typography.bodyMedium,
            )
          },
          onClick = {
            onLanguageSelected(language)
            expanded = false
          },
        )
      }
    }
  }
}
