package com.bebshaos.app.ui.components

import com.bebshaos.app.ui.theme.bsTextFieldColors
import androidx.compose.ui.text.style.TextOverflow
import com.bebshaos.app.ui.theme.BsType
import com.bebshaos.app.ui.theme.BsTone
import com.bebshaos.app.ui.theme.BsBadge
import com.bebshaos.app.ui.theme.BsChip
import com.bebshaos.app.ui.theme.BsCard
import com.bebshaos.app.ui.theme.BsColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bebshaos.app.ui.theme.EmeraldPrimary
import com.bebshaos.app.ui.theme.ErrorRed
import com.bebshaos.app.ui.theme.GoldAccent
import com.bebshaos.app.ui.theme.Slate500
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

/** "৳ 1,250.50" — two decimals only when there is a fraction. */
fun formatTaka(amount: BigDecimal): String {
    val scaled = amount.setScale(2, RoundingMode.HALF_UP)
    val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
        minimumFractionDigits = if (scaled.stripTrailingZeros().scale() > 0) 2 else 0
        maximumFractionDigits = 2
    }
    return "৳ ${formatter.format(scaled)}"
}

/** "2026-11-28T10:00:00.000Z" → "2026-11-28". */
fun formatIsoDate(iso: String?): String = iso?.take(10).orEmpty()

/** Bangla label for the statuses the backend returns. */
fun statusLabel(status: String): String = when (status.uppercase()) {
    "COMPLETED" -> "সম্পন্ন"
    "PENDING" -> "পেন্ডিং"
    "CANCELLED" -> "বাতিল"
    "REFUNDED" -> "ফেরত"
    "RETURNED" -> "ফেরত"
    "PARTIALLY_RETURNED" -> "আংশিক ফেরত"
    "PAID" -> "পরিশোধিত"
    "FAILED" -> "ব্যর্থ"
    "ACTIVE" -> "সক্রিয়"
    "ARCHIVED", "DISCONTINUED", "INACTIVE" -> "আর্কাইভ"
    "TRIALING", "TRIAL" -> "ট্রায়াল"
    "PAST_DUE" -> "মেয়াদোত্তীর্ণ"
    "POSTED" -> "পোস্টেড"
    "REVERSED" -> "রিভার্সড"
    else -> status
}

@Composable
fun StatusPill(status: String, modifier: Modifier = Modifier) {
    val tone = when (status.uppercase()) {
        "COMPLETED", "PAID", "ACTIVE", "POSTED" -> BsTone.Success
        "PENDING", "TRIALING", "TRIAL", "PARTIALLY_RETURNED" -> BsTone.Warning
        "CANCELLED", "FAILED", "REVERSED", "PAST_DUE" -> BsTone.Danger
        else -> BsTone.Neutral
    }
    BsBadge(statusLabel(status), modifier, tone)
}

/**
 * Top bar + snackbar scaffold used by the parity screens. A non-null [message] is shown once,
 * then [onMessageShown] clears it in the ViewModel.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageScaffold(
    title: String,
    onNavigateBack: () -> Unit,
    message: String? = null,
    onMessageShown: () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(message) {
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            onMessageShown()
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BsColors.Canvas, scrolledContainerColor = BsColors.Canvas),
                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "ফিরে যান")
                    }
                },
                actions = actions
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = floatingActionButton,
        content = content
    )
}

@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    BsCard(modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (title != null) Text(title, style = MaterialTheme.typography.titleMedium)
            this@BsCard.content()
        }
    }
}

@Composable
fun LabelValueRow(label: String, value: String, valueColor: Color = Color.Unspecified, bold: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = BsColors.InkSecondary, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(
            value,
            color = valueColor,
            style = BsType.Amount,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold
        )
    }
}

@Composable
fun <T> ChoiceChips(
    options: List<T>,
    selected: T?,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { option ->
            BsChip(label = label(option), selected = option == selected, onClick = { onSelect(option) })
        }
    }
}

/** Chips that wrap onto new lines; any number of them can be on. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChoiceChipsMulti(options: List<String>, selected: List<String>, onToggle: (String) -> Unit, modifier: Modifier = Modifier) {
    FlowRow(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option -> BsChip(label = option, selected = option in selected, onClick = { onToggle(option) }) }
    }
}

@Composable
fun FormField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    numeric: Boolean = false,
    singleLine: Boolean = true
) {
    OutlinedTextField(
        colors = bsTextFieldColors(),
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = singleLine,
        keyboardOptions = if (numeric) KeyboardOptions(keyboardType = KeyboardType.Decimal) else KeyboardOptions.Default,
        modifier = modifier.fillMaxWidth()
    )
}

/**
 * Confirmation for an irreversible action. With [reasonLabel] set, a reason box is shown and
 * [onConfirm] receives its text; [reasonRequired] blocks confirming with an empty reason.
 */
@Composable
fun ConfirmActionDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    reasonLabel: String? = null,
    reasonRequired: Boolean = false,
    isWorking: Boolean = false
) {
    var reason by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { if (!isWorking) onDismiss() },
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(message)
                if (reasonLabel != null) {
                    FormField(value = reason, onValueChange = { reason = it }, label = reasonLabel, singleLine = false)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(reason.trim()) },
                enabled = !isWorking && (!reasonRequired || reason.isNotBlank())
            ) { Text(if (isWorking) "অপেক্ষা করুন..." else confirmLabel, color = ErrorRed) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isWorking) { Text("না") }
        }
    )
}

/** Centered loader / error / empty helper for a whole screen body. */
@Composable
fun ScreenStateBox(
    isLoading: Boolean,
    errorMessage: String?,
    isEmpty: Boolean,
    emptyMessage: String,
    padding: PaddingValues,
    onRetry: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize().padding(padding)) {
        when {
            isLoading && isEmpty -> FullScreenLoading()
            errorMessage != null && isEmpty -> Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ErrorBanner(errorMessage = formatUserFriendlyError(errorMessage))
                TextButton(onClick = onRetry) { Text("আবার চেষ্টা করুন") }
            }
            isEmpty -> EmptyStateView(message = emptyMessage)
            else -> content()
        }
    }
}
