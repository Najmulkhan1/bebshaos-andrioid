package com.bebshaos.app.ui.report

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Error
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bebshaos.app.data.remote.dto.ReportSalesDataDto
import com.bebshaos.app.ui.components.AppNavTab
import com.bebshaos.app.ui.components.BebshaBottomNavBar
import com.bebshaos.app.ui.components.formatTaka
import com.bebshaos.app.ui.theme.BsBadge
import com.bebshaos.app.ui.theme.BsCard
import com.bebshaos.app.ui.theme.BsChip
import com.bebshaos.app.ui.theme.BsColors
import com.bebshaos.app.ui.theme.BsHeroCard
import com.bebshaos.app.ui.theme.BsListRow
import com.bebshaos.app.ui.theme.BsNotice
import com.bebshaos.app.ui.theme.BsSectionHeader
import com.bebshaos.app.ui.theme.BsSegmented
import com.bebshaos.app.ui.theme.BsSpacing
import com.bebshaos.app.ui.theme.BsTextButton
import com.bebshaos.app.ui.theme.BsTone
import com.bebshaos.app.ui.theme.BsTopBar
import com.bebshaos.app.ui.theme.BsType
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val MISSING = "—"
private val DayFormat = DateTimeFormatter.ofPattern("d MMM", Locale("bn", "BD"))

private fun money(value: BigDecimal?) = value?.let(::formatTaka) ?: MISSING
private fun money(value: Double) = formatTaka(BigDecimal.valueOf(value))

@Composable
fun DashboardReportScreen(
    viewModel: ReportViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToSales: () -> Unit = {},
    onNavigateToCustomers: () -> Unit = {},
    onNavigateToSuppliers: () -> Unit = {},
    onNavigateToExpenses: () -> Unit = {},
    onNavigateToFinancialReports: () -> Unit = {},
    onNavigateToTab: (AppNavTab) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = BsColors.Canvas,
        topBar = {
            BsTopBar(
                title = "রিপোর্ট",
                subtitle = if (state.start == state.end) DayFormat.format(state.end) else "${DayFormat.format(state.start)} – ${DayFormat.format(state.end)}",
                onBack = onNavigateBack,
                actions = { BranchPicker(state, viewModel::selectBranch) }
            )
        },
        bottomBar = { BebshaBottomNavBar(currentTab = AppNavTab.REPORTS, onTabSelected = onNavigateToTab) }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(start = BsSpacing.screen, end = BsSpacing.screen, top = BsSpacing.xs, bottom = BsSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(BsSpacing.lg)
        ) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(BsSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
                DashboardPeriod.entries.forEach { p -> BsChip(p.label, state.period == p, { viewModel.selectPeriod(p) }) }
                if (state.isLoading) CircularProgressIndicator(Modifier.size(18.dp), color = BsColors.Brand, strokeWidth = 2.dp)
            }
            state.errorMessage?.let {
                BsNotice(it, icon = Icons.Outlined.Error, tone = BsTone.Danger, trailing = { BsTextButton("আবার চেষ্টা", viewModel::load) })
            }

            ProfitCard(state, onNavigateToFinancialReports)

            if (state.days.size > 1) BsCard {
                BsSectionHeader("দিনের বিক্রি")
                Spacer(Modifier.height(BsSpacing.md))
                DailySalesChart(state.days)
            }

            BsSegmented(DashboardTab.entries.map { it.label }, state.tab.ordinal, { viewModel.selectTab(DashboardTab.entries[it]) })
            when (state.tab) {
                DashboardTab.SALES -> SalesTab(state.sales, onNavigateToSales)
                DashboardTab.PRODUCTS -> ProductsTab(state)
                DashboardTab.DUES -> DuesTab(state, onNavigateToCustomers, onNavigateToSuppliers)
                DashboardTab.EXPENSES -> ExpensesTab(state, onNavigateToExpenses)
            }
        }
    }
}

@Composable
private fun BranchPicker(state: ReportUiState, onSelect: (com.bebshaos.app.domain.model.Branch?) -> Unit) {
    if (state.branches.size < 2) return
    var open by remember { mutableStateOf(false) }
    Box(Modifier.padding(end = BsSpacing.sm)) {
        BsChip(state.branch?.name ?: "সব শাখা", false, { open = true }, leadingIcon = Icons.Outlined.Storefront)
        DropdownMenu(open, { open = false }) {
            (listOf(null) + state.branches).forEach { b ->
                DropdownMenuItem(text = { Text(b?.name ?: "সব শাখা") }, onClick = { open = false; onSelect(b) })
            }
        }
    }
}

/** How the profit came about, read top to bottom like a sum on paper. */
@Composable
private fun ProfitCard(state: ReportUiState, onDetails: () -> Unit) {
    val p = state.profit
    val loss = p != null && p.netProfit.signum() < 0
    BsHeroCard(onClick = onDetails) {
        Text(if (loss) "নিট ক্ষতি" else "নিট লাভ", style = MaterialTheme.typography.bodyMedium, color = BsColors.OnInkMuted)
        Text(
            money(p?.netProfit),
            style = MaterialTheme.typography.displayMedium,
            color = if (loss) BsColors.OnInkDanger else BsColors.OnInk,
            maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(BsSpacing.md))
        HorizontalDivider(color = BsColors.InkSurfaceRaised)
        Spacer(Modifier.height(BsSpacing.md))
        HeroSumLine("আয়", money(p?.totalRevenue))
        HeroSumLine("− বিক্রি হওয়া পণ্যের কেনা দাম", money(p?.cogs))
        HeroSumLine("− অন্যান্য খরচ", money(p?.let { it.totalExpense - it.cogs }))
    }
}

@Composable
private fun HeroSumLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = BsColors.OnInkMuted)
        Text(value, style = BsType.Amount, color = BsColors.OnInk)
    }
}

/** One bar per day; the best day is in the brand colour and named above the chart. */
@Composable
private fun DailySalesChart(days: List<DaySales>) {
    val best = days.maxBy { it.amount }
    if (best.amount <= 0.0) {
        Text("এই সময়ে কোনো বিক্রি নেই", style = MaterialTheme.typography.bodyMedium, color = BsColors.InkMuted)
        return
    }
    Text("সবচেয়ে বেশি ${DayFormat.format(best.day)}: ${money(best.amount)}", style = MaterialTheme.typography.bodySmall, color = BsColors.InkSecondary)
    Spacer(Modifier.height(BsSpacing.md))
    val spoken = days.joinToString { "${DayFormat.format(it.day)} ${money(it.amount)}" }
    Canvas(Modifier.fillMaxWidth().height(132.dp).semantics { contentDescription = spoken }) {
        val slot = size.width / days.size
        val bar = (slot * 0.62f).coerceAtMost(36.dp.toPx())
        days.forEachIndexed { i, d ->
            val h = (size.height * (d.amount / best.amount)).toFloat().coerceAtLeast(3.dp.toPx())
            drawRoundRect(
                color = if (d == best) BsColors.Brand else BsColors.BrandBorder,
                topLeft = Offset(slot * i + (slot - bar) / 2, size.height - h),
                size = Size(bar, h),
                cornerRadius = CornerRadius((bar / 2).coerceAtMost(6.dp.toPx()))
            )
        }
    }
    Spacer(Modifier.height(BsSpacing.sm))
    // Name every day when they fit, otherwise only the ends
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        val shown: List<LocalDate> = if (days.size <= 7) days.map { it.day } else listOf(days.first().day, days[days.size / 2].day, days.last().day)
        shown.forEach { day ->
            Text(
                if (days.size <= 7) DayFormat.format(day).substringBefore(' ') else DayFormat.format(day),
                Modifier.then(if (days.size <= 7) Modifier.weight(1f) else Modifier),
                style = MaterialTheme.typography.labelSmall, color = BsColors.InkMuted, textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun FigureRows(vararg rows: Triple<String, String, androidx.compose.ui.graphics.Color>) = BsCard {
    rows.forEach { (label, value, color) ->
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = BsColors.InkSecondary)
            Text(value, style = BsType.Amount, color = color)
        }
    }
}

@Composable
private fun EmptyText(text: String) = BsCard(Modifier.fillMaxWidth()) {
    Text(text, Modifier.fillMaxWidth().padding(vertical = BsSpacing.lg), style = MaterialTheme.typography.bodyMedium, color = BsColors.InkMuted, textAlign = TextAlign.Center)
}

@Composable
private fun SalesTab(sales: ReportSalesDataDto?, onAllSales: () -> Unit) {
    if (sales == null) return EmptyText("বিক্রির হিসাব এখনো আসেনি")
    val s = sales.summary
    FigureRows(
        Triple("মোট বিক্রি (${s.count} টি)", money(s.totalSales), BsColors.Ink),
        Triple("টাকা পাওয়া গেছে", money(s.totalPaid), BsColors.Success),
        Triple("বাকি", money(s.totalDue), if (s.totalDue > 0) BsColors.Danger else BsColors.Ink),
        Triple("ছাড় দেওয়া হয়েছে", money(s.totalDiscount), BsColors.Ink),
        Triple("ফেরত", money(s.totalReturns), BsColors.Ink)
    )
    var onlyDue by remember { mutableStateOf(false) }
    val rows = sales.entries.filter { !onlyDue || it.dueAmount > 0 }.take(30)
    Row(horizontalArrangement = Arrangement.spacedBy(BsSpacing.sm)) {
        BsChip("সব বিক্রি", !onlyDue, { onlyDue = false })
        BsChip("শুধু বাকি", onlyDue, { onlyDue = true })
    }
    if (rows.isEmpty()) return EmptyText(if (onlyDue) "এই সময়ে কোনো বাকি নেই" else "এই সময়ে কোনো বিক্রি নেই")
    BsCard(contentPadding = PaddingValues(vertical = BsSpacing.xs)) {
        rows.forEach { row ->
            BsListRow(
                title = row.customerName?.takeIf { it.isNotBlank() } ?: "সাধারণ ক্রেতা",
                subtitle = listOf(row.reference, row.itemsSummary).filter { it.isNotBlank() }.joinToString(" · "),
                trailingText = money(row.totalAmount),
                trailingCaption = if (row.dueAmount > 0) "বাকি ${money(row.dueAmount)}" else null
            )
        }
    }
    BsTextButton("বিক্রির তালিকা খুলুন", onAllSales, Modifier.fillMaxWidth())
}

@Composable
private fun ProductsTab(state: ReportUiState) {
    val report = state.products ?: return EmptyText("পণ্যের হিসাব এখনো আসেনি")
    if (report.products.isEmpty()) return EmptyText("এই সময়ে কোনো পণ্য বিক্রি হয়নি")
    BsSectionHeader("বেশি বিক্রি হওয়া পণ্য", subtitle = "বিক্রির টাকা, আর কেনা দাম বাদে লাভ")
    BsCard(contentPadding = PaddingValues(vertical = BsSpacing.xs)) {
        report.products.sortedByDescending { it.netRevenue }.take(10).forEach { p ->
            BsListRow(
                title = p.productName,
                subtitle = "${if (p.unitsSold % 1.0 == 0.0) p.unitsSold.toLong().toString() else p.unitsSold.toString()} টি বিক্রি",
                trailingText = money(p.netRevenue),
                trailing = {
                    BsBadge(
                        (if (p.grossProfit.signum() < 0) "ক্ষতি " else "লাভ ") + money(p.grossProfit.abs()),
                        tone = if (p.grossProfit.signum() < 0) BsTone.Danger else BsTone.Success
                    )
                }
            )
        }
    }
}

@Composable
private fun DuesTab(state: ReportUiState, onCustomers: () -> Unit, onSuppliers: () -> Unit) {
    val o = state.outstanding ?: return EmptyText("বাকির হিসাব এখনো আসেনি")
    BsCard(contentPadding = PaddingValues(vertical = BsSpacing.xs)) {
        BsListRow("গ্রাহকের কাছে পাবেন", subtitle = "আজ পর্যন্ত মোট", trailingText = money(o.customerOutstanding), trailingColor = BsColors.Danger, showChevron = true, onClick = onCustomers)
        BsListRow("সরবরাহকারীকে দেবেন", subtitle = "আজ পর্যন্ত মোট", trailingText = money(o.supplierOutstanding), showChevron = true, onClick = onSuppliers)
    }
}

@Composable
private fun ExpensesTab(state: ReportUiState, onExpenses: () -> Unit) {
    val e = state.expenses ?: return EmptyText("খরচের হিসাব এখনো আসেনি")
    if (e.byCategory.isEmpty()) EmptyText("এই সময়ে কোনো খরচ লেখা হয়নি")
    else BsCard(contentPadding = PaddingValues(vertical = BsSpacing.xs)) {
        e.byCategory.sortedByDescending { it.amount }.forEach { line -> BsListRow(line.label, trailingText = money(line.amount)) }
        HorizontalDivider(Modifier.padding(horizontal = BsSpacing.lg), color = BsColors.Border)
        BsListRow("মোট খরচ (${e.count} টি)", trailingText = money(e.totalExpenses))
    }
    BsTextButton("খরচ লিখুন বা দেখুন", onExpenses, Modifier.fillMaxWidth())
}
