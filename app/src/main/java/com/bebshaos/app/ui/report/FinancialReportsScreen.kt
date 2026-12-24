package com.bebshaos.app.ui.report

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bebshaos.app.domain.model.ReportLine
import com.bebshaos.app.ui.components.ChoiceChips
import com.bebshaos.app.ui.components.LabelValueRow
import com.bebshaos.app.ui.components.ManageScaffold
import com.bebshaos.app.ui.components.SectionCard
import com.bebshaos.app.ui.components.formatTaka
import com.bebshaos.app.ui.theme.EmeraldPrimary
import com.bebshaos.app.ui.theme.ErrorRed
import java.math.BigDecimal

private fun movementLabel(type: String): String = when (type.uppercase()) {
    "STOCK_IN" -> "স্টক ইন"
    "STOCK_OUT" -> "স্টক আউট"
    "SALE" -> "বিক্রি"
    "PURCHASE" -> "ক্রয়"
    "ADJUSTMENT" -> "সমন্বয়"
    "TRANSFER_IN" -> "ট্রান্সফার ইন"
    "TRANSFER_OUT" -> "ট্রান্সফার আউট"
    "SALE_RETURN", "RETURN" -> "ফেরত"
    else -> type
}

@Composable
private fun LinesCard(title: String, lines: List<ReportLine>, secondaryLabel: String? = null) {
    SectionCard(title = title) {
        if (lines.isEmpty()) Text("কোনো তথ্য নেই", fontSize = 13.sp)
        lines.forEach { line ->
            Row {
                Text(line.label, modifier = Modifier.weight(1f), fontSize = 13.sp)
                Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                    Text(formatTaka(line.amount), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    if (secondaryLabel != null && line.secondary != null && line.secondary.signum() != 0) {
                        Text("$secondaryLabel ${formatTaka(line.secondary)}", fontSize = 11.5.sp, color = ErrorRed)
                    }
                }
            }
        }
    }
}

private fun profitColor(v: BigDecimal) = if (v.signum() >= 0) EmeraldPrimary else ErrorRed

@Composable
fun FinancialReportsScreen(viewModel: FinancialReportsViewModel, onNavigateBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    ManageScaffold(title = "আর্থিক রিপোর্ট", onNavigateBack = onNavigateBack) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ChoiceChips(FinancialReportTab.entries, state.tab, { it.label }, viewModel::selectTab)
            if (state.tab != FinancialReportTab.INVENTORY) {
                ChoiceChips(ReportPeriod.entries, state.period, { it.label }, viewModel::selectPeriod)
            }
            if (state.isLoading) Text("লোড হচ্ছে...", fontSize = 13.sp)
            state.errorMessage?.let { Text(it, color = ErrorRed, fontSize = 13.sp) }

            when (state.tab) {
                FinancialReportTab.PROFIT_LOSS -> state.profitLoss?.let { r ->
                    SectionCard(title = "সারসংক্ষেপ") {
                        LabelValueRow("মোট আয়", formatTaka(r.totalRevenue))
                        LabelValueRow("বিক্রিত পণ্যের খরচ", formatTaka(r.cogs))
                        LabelValueRow("মোট লাভ (Gross)", formatTaka(r.grossProfit), valueColor = profitColor(r.grossProfit))
                        LabelValueRow("মার্জিন", "${r.grossMarginPercent.toPlainString()}%")
                        LabelValueRow("মোট খরচ", formatTaka(r.totalExpense))
                        LabelValueRow("নিট লাভ", formatTaka(r.netProfit), valueColor = profitColor(r.netProfit), bold = true)
                    }
                    LinesCard("আয়ের খাত", r.revenues)
                    LinesCard("খরচের খাত", r.expenses)
                }
                FinancialReportTab.PRODUCT_PROFIT -> state.productProfit?.let { r ->
                    SectionCard(title = "সারসংক্ষেপ") {
                        LabelValueRow("বিক্রিত পরিমাণ", r.totalUnitsSold.toString())
                        LabelValueRow("নিট বিক্রি", formatTaka(r.netRevenue))
                        LabelValueRow("মোট লাভ", formatTaka(r.grossProfit), valueColor = profitColor(r.grossProfit))
                        LabelValueRow("নিট লাভ", formatTaka(r.netProfit), valueColor = profitColor(r.netProfit), bold = true)
                        LabelValueRow("লাভে / লোকসানে পণ্য", "${r.profitableCount} / ${r.lossCount}")
                    }
                    SectionCard(title = "পণ্য অনুযায়ী") {
                        if (r.products.isEmpty()) Text("এই সময়ে কোনো বিক্রি নেই", fontSize = 13.sp)
                        r.products.forEach { p ->
                            Row {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.productName, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                    Text("${p.unitsSold} টি • বিক্রি ${formatTaka(p.netRevenue)}", fontSize = 11.5.sp)
                                }
                                Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                                    Text(formatTaka(p.grossProfit), color = profitColor(p.grossProfit), fontSize = 13.sp)
                                    Text("${p.grossMarginPct.toPlainString()}%", fontSize = 11.5.sp)
                                }
                            }
                        }
                    }
                }
                FinancialReportTab.PURCHASES -> state.purchases?.let { r ->
                    SectionCard(title = "সারসংক্ষেপ") {
                        LabelValueRow("মোট ক্রয়", formatTaka(r.totalPurchases), bold = true)
                        LabelValueRow("পরিশোধ", formatTaka(r.totalPaid))
                        LabelValueRow("বাকি", formatTaka(r.totalDue), valueColor = ErrorRed)
                        LabelValueRow("ক্রয়ের সংখ্যা", r.count.toString())
                    }
                    LinesCard("সাপ্লায়ার অনুযায়ী", r.bySupplier, secondaryLabel = "বাকি")
                }
                FinancialReportTab.EXPENSES -> state.expenses?.let { r ->
                    SectionCard(title = "সারসংক্ষেপ") {
                        LabelValueRow("মোট খরচ", formatTaka(r.totalExpenses), bold = true)
                        LabelValueRow("খরচের সংখ্যা", r.count.toString())
                    }
                    LinesCard("ক্যাটাগরি অনুযায়ী", r.byCategory)
                }
                FinancialReportTab.INVENTORY -> state.inventory?.let { r ->
                    SectionCard(title = "বর্তমান স্টক") {
                        LabelValueRow("মোট পরিমাণ", r.totalQuantity.stripTrailingZeros().toPlainString())
                        LabelValueRow("আনুমানিক মূল্য", formatTaka(r.estimatedValue), bold = true)
                    }
                    SectionCard(title = "স্টক নড়াচড়া") {
                        if (r.movements.isEmpty()) Text("কোনো তথ্য নেই", fontSize = 13.sp)
                        r.movements.forEach { m ->
                            LabelValueRow(
                                movementLabel(m.label),
                                "${m.amount.stripTrailingZeros().toPlainString()} (${m.secondary?.toPlainString() ?: "0"} বার)"
                            )
                        }
                    }
                }
            }
        }
    }
}
