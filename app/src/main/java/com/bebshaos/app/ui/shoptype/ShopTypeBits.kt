package com.bebshaos.app.ui.shoptype

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.bebshaos.app.domain.model.Branch
import com.bebshaos.app.domain.repository.SalesRepository
import com.bebshaos.app.ui.theme.BsTextField
import com.bebshaos.app.util.Jewellery
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.UUID

/** Typed litres or taka, Bangla digits and commas included; null when blank, wrong or negative. */
internal fun typedNumber(text: String, scale: Int = 3): BigDecimal? =
    Jewellery.number(text.replace(",", ""))?.takeIf { it.signum() >= 0 }?.setScale(scale, RoundingMode.HALF_UP)

internal fun litres(value: BigDecimal): String = "${Jewellery.plain(value)} লিটার"

/** False for items made offline that the server does not know yet. */
internal fun isOnServer(id: String): Boolean = runCatching { UUID.fromString(id) }.isSuccess

/** The branches the server knows; the first one returned is the one to start with. */
internal suspend fun SalesRepository.serverBranches(organizationId: String): Result<List<Branch>> =
    getBranches(organizationId).mapCatching { all ->
        all.filter { isOnServer(it.id) }.sortedByDescending { it.isDefault }
            .ifEmpty { throw Exception("শাখার তথ্য আনা যায়নি। ইন্টারনেট সংযোগ দেখুন।") }
    }

@Composable
internal fun NumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "0",
    error: String? = null,
    helper: String? = null
) = BsTextField(
    value = value,
    onValueChange = onValueChange,
    label = label,
    placeholder = placeholder,
    error = error,
    helper = helper,
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    modifier = modifier
)
