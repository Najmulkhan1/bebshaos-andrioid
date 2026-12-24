package com.bebshaos.app.ui.components

import com.bebshaos.app.ui.theme.bsTextFieldColors
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.bebshaos.app.domain.model.BusinessTypes

/** Picks the business type of a new store (খুচরা দোকান, ফার্মেসি, ...). */
@Composable
fun BusinessTypePicker(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    var expanded by remember { mutableStateOf(false) }
    val label = BusinessTypes.options.firstOrNull { it.first == value }?.second ?: BusinessTypes.options.first().second
    Box(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            colors = bsTextFieldColors(),
            value = label,
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            label = { Text("ব্যবসার ধরন") },
            trailingIcon = { Icon(Icons.Outlined.ArrowDropDown, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        // Transparent layer so a tap anywhere on the read-only field opens the menu.
        Box(modifier = Modifier.matchParentSize().clickable(enabled = enabled) { expanded = true })
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            BusinessTypes.options.forEach { (key, text) ->
                DropdownMenuItem(text = { Text(text) }, onClick = { onValueChange(key); expanded = false })
            }
        }
    }
}
