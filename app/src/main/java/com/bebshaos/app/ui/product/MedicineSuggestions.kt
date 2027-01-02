package com.bebshaos.app.ui.product

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bebshaos.app.domain.model.CatalogMedicine
import com.bebshaos.app.ui.theme.BsColors
import com.bebshaos.app.ui.theme.BsRadius
import com.bebshaos.app.util.PharmacyText

/**
 * Medicines matching the typed name, under the name field. Part of the page rather than a popup,
 * so the keyboard stays open while typing.
 */
@Composable
fun MedicineSuggestions(
    medicines: List<CatalogMedicine>,
    onPick: (CatalogMedicine) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(BsRadius.control)
    Column(modifier.fillMaxWidth().clip(shape).border(1.dp, BsColors.BorderStrong, shape)) {
        Row(Modifier.padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "তালিকা থেকে বাছুন",
                style = MaterialTheme.typography.bodySmall,
                color = BsColors.InkMuted,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss) {
                Icon(Icons.Outlined.Close, contentDescription = "তালিকা বন্ধ করুন", tint = BsColors.InkMuted)
            }
        }
        Column(Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState())) {
            medicines.forEach { medicine ->
                HorizontalDivider(color = BsColors.Border)
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button) { onPick(medicine) }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        listOfNotNull(medicine.name, medicine.strength).joinToString(" "),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = BsColors.Ink
                    )
                    Text(
                        PharmacyText.catalogMedicineLine(medicine),
                        style = MaterialTheme.typography.bodySmall,
                        color = BsColors.InkMuted
                    )
                }
            }
        }
    }
}
