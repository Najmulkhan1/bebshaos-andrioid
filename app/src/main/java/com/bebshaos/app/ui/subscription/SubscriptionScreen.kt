package com.bebshaos.app.ui.subscription

import androidx.compose.foundation.shape.RoundedCornerShape
import com.bebshaos.app.ui.theme.BsRadius
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bebshaos.app.domain.model.ManualPaymentProvider
import com.bebshaos.app.domain.model.BillingCycle
import com.bebshaos.app.ui.components.ChoiceChips
import com.bebshaos.app.ui.components.ConfirmActionDialog
import com.bebshaos.app.ui.components.FormField
import com.bebshaos.app.ui.components.LabelValueRow
import com.bebshaos.app.ui.components.ManageScaffold
import com.bebshaos.app.ui.components.SectionCard
import com.bebshaos.app.ui.components.StatusPill
import com.bebshaos.app.ui.components.formatIsoDate
import com.bebshaos.app.ui.components.formatTaka
import com.bebshaos.app.ui.theme.ErrorRed

private fun cycleLabel(cycle: String?): String =
    BillingCycle.entries.firstOrNull { it.apiValue.equals(cycle, true) }?.label ?: cycle.orEmpty()

@Composable
fun SubscriptionScreen(
    viewModel: SubscriptionViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Open the hosted PerPay checkout in the browser; the app never handles card or wallet details.
    LaunchedEffect(state.checkoutUrl) {
        val url = state.checkoutUrl ?: return@LaunchedEffect
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: ActivityNotFoundException) {
            // No browser: the message below still tells the user what happened.
        }
        viewModel.onCheckoutOpened()
    }
    // Coming back from the browser: refresh so a paid invoice shows up.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.loadUsage() }

    ManageScaffold(
        title = "বিলিং ও প্ল্যান",
        onNavigateBack = onNavigateBack,
        message = state.message,
        onMessageShown = viewModel::consumeMessage,
        actions = { IconButton(onClick = viewModel::loadUsage) { Icon(Icons.Outlined.Refresh, contentDescription = "রিফ্রেশ") } }
    ) { padding ->
        Column(
            modifier = modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.isLoading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            state.errorMessage?.let { Text(it, color = ErrorRed, fontSize = 13.sp) }

            state.subscription?.let { sub ->
                SectionCard(title = "বর্তমান প্ল্যান") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(sub.planName ?: sub.planCode ?: "—", fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                        StatusPill(sub.status)
                    }
                    sub.billingCycle?.let { LabelValueRow("মেয়াদ", cycleLabel(it)) }
                    sub.currentPeriodEnd?.let { LabelValueRow("মেয়াদ শেষ", formatIsoDate(it)) }
                    sub.trialEnd?.let { LabelValueRow("ট্রায়াল শেষ", formatIsoDate(it)) }
                    if (sub.cancelAtPeriodEnd) Text("মেয়াদ শেষে বন্ধ হবে", color = ErrorRed, fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (state.canReactivate) {
                            OutlinedButton(shape = RoundedCornerShape(BsRadius.control), onClick = viewModel::reactivate, enabled = !state.isWorking) { Text("আবার চালু করুন") }
                        }
                        if (state.canCancel) {
                            TextButton(onClick = viewModel::showCancelDialog, enabled = !state.isWorking) {
                                Text("সাবস্ক্রিপশন বাতিল", color = ErrorRed)
                            }
                        }
                    }
                }
            }

            if (state.usage.isNotEmpty()) {
                SectionCard(title = "ব্যবহার") {
                    state.usage.forEach { m ->
                        LabelValueRow(m.label, if (m.limit != null) "${m.used} / ${m.limit}" else "${m.used} / সীমাহীন",
                            valueColor = if (m.isAtLimit) ErrorRed else androidx.compose.ui.graphics.Color.Unspecified)
                        if (m.limit != null) LinearProgressIndicator(progress = { m.fraction }, modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            if (state.pendingInvoices.isNotEmpty()) {
                SectionCard(title = "বকেয়া ইনভয়েস") {
                    state.pendingInvoices.forEach { inv ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(inv.invoiceNumber, fontWeight = FontWeight.SemiBold)
                                    Text("${inv.planName.orEmpty()} • ${formatTaka(inv.amount)}", fontSize = 12.sp)
                                    inv.transactionId?.let { Text("জমা দেওয়া TxnID: $it (যাচাই চলছে)", fontSize = 11.5.sp) }
                                }
                                StatusPill(inv.status)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(shape = RoundedCornerShape(BsRadius.control), onClick = { viewModel.payInvoiceWithPerPay(inv) }, enabled = !state.isWorking) { Text("PerPay দিয়ে দিন") }
                                OutlinedButton(shape = RoundedCornerShape(BsRadius.control), onClick = { viewModel.startManualInvoicePayment(inv) }, enabled = !state.isWorking) {
                                    Text("TxnID দিন")
                                }
                            }
                        }
                    }
                }
            }

            SectionCard(title = "প্ল্যান বদলান") {
                ChoiceChips(BillingCycle.entries, state.cycle, { it.label }, viewModel::selectCycle)
                if (state.plans.isEmpty()) Text("কোনো প্ল্যান পাওয়া যায়নি", fontSize = 13.sp)
                state.plans.forEach { plan ->
                    val current = viewModel.isCurrentPlan(plan)
                    Column(modifier = Modifier.padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(plan.name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Text(if (plan.isFree) "ফ্রি" else formatTaka(plan.priceFor(state.cycle)), fontWeight = FontWeight.SemiBold)
                        }
                        Text(
                            listOfNotNull(
                                plan.maxBranches?.let { "শাখা $it" },
                                plan.maxStaff?.let { "কর্মী $it" },
                                plan.maxProducts?.let { "পণ্য $it" },
                                plan.maxTransactions?.let { "মাসে বিল $it" },
                                plan.maxVehicles?.let { "গাড়ি (পরিবহন) $it" }
                            ).joinToString(" • ").ifBlank { plan.description.orEmpty() },
                            fontSize = 12.sp
                        )
                        if (current) {
                            Text("✓ আপনার বর্তমান প্ল্যান", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        } else if (!plan.isFree) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(shape = RoundedCornerShape(BsRadius.control), onClick = { viewModel.payPlanWithPerPay(plan) }, enabled = !state.isWorking) { Text("PerPay দিয়ে কিনুন") }
                                OutlinedButton(shape = RoundedCornerShape(BsRadius.control), onClick = { viewModel.startManualPlanPayment(plan) }, enabled = !state.isWorking) {
                                    Text("ম্যানুয়াল")
                                }
                            }
                        }
                    }
                }
                Text(
                    "PerPay-তে পেমেন্ট ব্রাউজারে নিরাপদ পেজে হয়। ম্যানুয়ালি টাকা পাঠালে শুধু ট্রানজেকশন আইডি জমা দিন, যাচাইয়ের পর প্ল্যান চালু হবে।",
                    fontSize = 12.sp
                )
            }

            if (state.invoices.isNotEmpty()) {
                SectionCard(title = "ইনভয়েস ইতিহাস") {
                    state.invoices.forEach { inv ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(inv.invoiceNumber, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                Text("${formatIsoDate(inv.paidAt ?: inv.createdAt)} • ${cycleLabel(inv.billingCycle)}", fontSize = 11.5.sp)
                            }
                            Text(formatTaka(inv.amount), fontSize = 13.sp)
                            StatusPill(inv.status, modifier = Modifier.padding(start = 6.dp))
                        }
                    }
                }
            }
        }
    }

    state.manualTarget?.let { target ->
        val title = when (target) {
            is ManualPaymentTarget.Plan -> "${target.plan.name} (${target.cycle.label}) — ${formatTaka(target.plan.priceFor(target.cycle))}"
            is ManualPaymentTarget.Invoice -> "${target.invoice.invoiceNumber} — ${formatTaka(target.invoice.amount)}"
        }
        AlertDialog(
            onDismissRequest = { if (!state.isWorking) viewModel.dismissManualPayment() },
            title = { Text("ম্যানুয়াল পেমেন্ট", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(title, fontWeight = FontWeight.SemiBold)
                    Text("কোথায় টাকা পাঠিয়েছেন", fontSize = 13.sp)
                    ChoiceChips(ManualPaymentProvider.entries, state.manualProvider, { it.label }, viewModel::onManualProviderChange)
                    FormField(state.manualTransactionId, viewModel::onManualTransactionIdChange, "ট্রানজেকশন আইডি *")
                    Text("জমা দেওয়ার পর ইনভয়েস PENDING থাকবে। যাচাই হলে প্ল্যান চালু হবে।", fontSize = 12.sp)
                    state.manualError?.let { Text(it, color = ErrorRed, fontSize = 13.sp) }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::submitManualPayment, enabled = !state.isWorking) {
                    Text(if (state.isWorking) "জমা হচ্ছে..." else "জমা দিন")
                }
            },
            dismissButton = { TextButton(onClick = viewModel::dismissManualPayment, enabled = !state.isWorking) { Text("বাদ দিন") } }
        )
    }

    if (state.isCancelDialogVisible) {
        ConfirmActionDialog(
            title = "সাবস্ক্রিপশন বাতিল করবেন?",
            message = "বর্তমান মেয়াদ শেষ হলে প্ল্যান বন্ধ হবে। মেয়াদ শেষ হওয়ার আগে আবার চালু করা যাবে।",
            confirmLabel = "বাতিল করুন",
            reasonLabel = "কারণ (ঐচ্ছিক)",
            isWorking = state.isWorking,
            onConfirm = viewModel::cancelSubscription,
            onDismiss = viewModel::dismissCancelDialog
        )
    }
}
