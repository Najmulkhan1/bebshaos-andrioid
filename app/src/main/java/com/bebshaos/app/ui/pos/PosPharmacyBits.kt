package com.bebshaos.app.ui.pos

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bebshaos.app.domain.model.MetalRate
import com.bebshaos.app.domain.model.Product
import com.bebshaos.app.domain.model.ProductPack
import com.bebshaos.app.util.Jewellery
import com.bebshaos.app.util.PharmacyText
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip
import com.bebshaos.app.ui.theme.BsColors
import com.bebshaos.app.ui.theme.BsRadius

private val Teal = BsColors.Info
private val Muted = BsColors.InkMuted

/** Medicine line with an Rx badge, metal and weight, and the shelf location. Shows nothing for products without them. */
@Composable
fun PharmacyInfoLines(product: Product, modifier: Modifier = Modifier) {
    val medicine = PharmacyText.medicineLine(product)
    val shelf = PharmacyText.shelfLabel(product)
    val metal = Jewellery.line(product)
    if (medicine.isEmpty() && metal.isEmpty() && !product.requiresPrescription && shelf.isEmpty()) return
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        if (metal.isNotEmpty()) {
            Text(metal, fontSize = 11.5.sp, color = Teal, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (medicine.isNotEmpty() || product.requiresPrescription) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (product.requiresPrescription) RxBadge()
                if (medicine.isNotEmpty()) {
                    Text(medicine, fontSize = 11.5.sp, color = Teal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        if (shelf.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Place, contentDescription = "তাক", tint = Muted, modifier = Modifier.size(13.dp))
                Text(" $shelf", fontSize = 11.5.sp, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun RxBadge() {
    Box(
        modifier = Modifier
            .background(BsColors.DangerSubtle, RoundedCornerShape(4.dp))
            .padding(horizontal = 4.dp, vertical = 1.dp)
    ) {
        Text("Rx", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = BsColors.Danger)
    }
}

/** "+ পাতা (10)" buttons; each adds that many base units. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PackAddButtons(packs: List<ProductPack>, onAdd: (Int) -> Unit, modifier: Modifier = Modifier, prefix: String = "+") {
    if (packs.isEmpty()) return
    FlowRow(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        packs.forEach { pack ->
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(BsRadius.sm))
                    .border(1.dp, BsColors.BorderStrong, RoundedCornerShape(BsRadius.sm))
                    .background(BsColors.Surface, RoundedCornerShape(BsRadius.sm))
                    .clickable { onAdd(pack.factor) }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text("$prefix ${pack.name} (${pack.factor})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = BsColors.Ink)
            }
        }
    }
}

/** Shown when a medicine is out of stock: search the same generic for other brands. */
@Composable
fun OtherBrandsLink(product: Product, onSearch: (String) -> Unit) {
    val generic = product.genericName?.takeIf { it.isNotBlank() } ?: return
    Text(
        "একই জেনেরিকের অন্য ব্র্যান্ড দেখুন",
        fontSize = 11.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = BsColors.Brand,
        modifier = Modifier.clickable { onSearch(generic) }.padding(vertical = 4.dp)
    )
}

/** The rates the POS is selling at, and a warning when they weren't saved today. */
@Composable
fun MetalRateLine(rates: List<MetalRate>, modifier: Modifier = Modifier) {
    val stale = Jewellery.isStale(rates)
    val list = rates.joinToString(" · ") { "${Jewellery.metalLabel(it.metal, it.purity)} ৳${Jewellery.plain(it.rate)}" }
    val lead = when {
        rates.isEmpty() -> "সোনার রেট দেওয়া নেই। মেনু থেকে \"সোনা-রুপার রেট\" এ রেট দিন।"
        stale -> "আজকের রেট দেওয়া হয়নি, আগের রেট চলছে: "
        else -> "আজকের রেট / ভরি: "
    }
    Text(
        lead + list,
        fontSize = 12.sp,
        fontWeight = if (stale) FontWeight.SemiBold else FontWeight.Normal,
        color = if (stale) BsColors.Warning else Muted,
        modifier = modifier.padding(vertical = 4.dp)
    )
}
