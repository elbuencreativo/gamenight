package com.gamenight.mobile.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.unit.dp
import com.gamenight.design.Neon
import com.gamenight.shared.tools.suggestNames
import com.gamenight.shared.tools.capitalizeFirst
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization

/**
 * Campo de nombre con sugerencias de nombres usados antes: aparecen al enfocar el campo, se filtran con lo
 * escrito y no repiten los nombres que ya están en otros campos. Tocar una sugerencia la escribe.
 */
@Composable
fun NameField(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    saved: List<String>,
    inUse: List<String>,
    modifier: Modifier = Modifier,
    label: String = "Nombre (opcional)",
    maxLength: Int = 20,
) {
    var focused by remember { mutableStateOf(false) }
    Column(modifier) {
        OutlinedTextField(value, { onChange(capitalizeFirst(it.take(maxLength))) }, Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
            label = { Text(label) }, placeholder = { Text(placeholder) }, singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words))
        val suggestions = if (focused) suggestNames(saved, value, inUse) else emptyList()
        if (suggestions.isNotEmpty()) LazyRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(suggestions) { name ->
                AssistChip(onClick = { onChange(name) }, label = { Text(name) },
                    colors = AssistChipDefaults.assistChipColors(labelColor = Neon.ChampagneLight))
            }
        }
    }
}
