package com.bebshaos.app.ui.sales

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bebshaos.app.domain.model.SaleRecord
import com.bebshaos.app.ui.components.AppNavTab
import com.bebshaos.app.ui.components.BebshaBottomNavBar
import com.bebshaos.app.ui.components.EmptyStateView
import com.bebshaos.app.ui.components.ErrorBanner
import com.bebshaos.app.ui.components.FullScreenLoading
import com.bebshaos.app.ui.components.StatusPill
import com.bebshaos.app.ui.components.formatTaka
import com.bebshaos.app.ui.components.statusLabel
import com.bebshaos.app.ui.theme.BsBadge
import com.bebshaos.app.ui.theme.BsCard
import com.bebshaos.app.ui.theme.BsChip
import com.bebshaos.app.ui.theme.BsColors
import com.bebshaos.app.ui.theme.BsSpacing
import com.bebshaos.app.ui.theme.BsTextField
import com.bebshaos.app.ui.theme.BsTone
import com.bebshaos.app.ui.theme.BsTopBar
import com.bebshaos.app.ui.theme.BsType
import com.bebshaos.app.util.DisplayDates

@Composable
fun SalesListScreen(
    viewModel: SalesViewModel,
    onNavigateBack: () -> Unit,
    onSaleClick: (SaleRecord) -> Unit,
    onNavigateToHome: () -> Unit = onNavigateBack,
    onNavigateToPos: () -> Unit = {},
    onNavigateToInventory: () -> Unit = {},
    onNavigateToReports: () -> Unit = {},
    onNavigateToMore: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = BsColors.Canvas,
        topBar = { BsTopBar("বিক্রির তালিকা", onBack = onNavigateBack) },
        bottomBar = {
            BebshaBottomNavBar(
                currentTab = AppNavTab.MORE,
                onTabSelected = { navTab ->
                    when (navTab) {
                        AppNavTab.HOME -> onNavigateToHome()
                        AppNavTab.SALES -> onNavigateToPos()
                        AppNavTab.INVENTORY -> onNavigateToInventory()
                        AppNavTab.REPORTS -> onNavigateToReports()
                        AppNavTab.MORE -> onNavigateToMore()
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            BsTextField(
                value = uiState.searchQuery,
                onValueChange = viewModel::onSearchChange,
                placeholder = "নাম, ফোন বা বিক্রির নম্বর",
                leadingIcon = Icons.Outlined.Search,
                modifier = Modifier.padding(horizontal = BsSpacing.screen, vertical = BsSpacing.xs)
            )
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = BsSpacing.screen, vertical = BsSpacing.sm),
                horizontalArrangement = Arrangement.spacedBy(BsSpacing.sm)
            ) {
                listOf(null, "COMPLETED", "REFUNDED", "CANCELLED").forEach { status ->
                    BsChip(status?.let(::statusLabel) ?: "সব", uiState.selectedStatus == status, { viewModel.onStatusFilterSelect(status) })
                }
            }
            when {
                uiState.isLoading && uiState.sales.isEmpty() -> FullScreenLoading()
                !uiState.errorMessage.isNullOrBlank() -> ErrorBanner(uiState.errorMessage!!, Modifier.padding(BsSpacing.screen))
                uiState.sales.isEmpty() -> EmptyStateView("কোনো বিক্রি পাওয়া যায়নি")
                else -> LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = BsSpacing.screen, end = BsSpacing.screen, top = BsSpacing.xs, bottom = BsSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(BsSpacing.sm)
                ) {
                    items(uiState.sales, key = { it.id }) { sale -> SaleRow(sale) { onSaleClick(sale) } }
                }
            }
        }
    }
}

@Composable
private fun SaleRow(sale: SaleRecord, onClick: () -> Unit) {
    val customer = sale.customerName?.takeIf { it.isNotBlank() }
    BsCard(onClick = onClick, contentPadding = PaddingValues(BsSpacing.lg)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(customer ?: "সাধারণ ক্রেতা", style = MaterialTheme.typography.titleSmall, color = BsColors.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    listOfNotNull(sale.saleNumber, sale.customerPhone?.takeIf { it.isNotBlank() }).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall, color = BsColors.InkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    listOfNotNull(
                        DisplayDates.receiptDateTime(sale.completedAt),
                        sale.items.size.takeIf { it > 0 }?.let { "$it টি পণ্য" }
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall, color = BsColors.InkMuted
                )
            }
            Spacer(Modifier.width(BsSpacing.md))
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(BsSpacing.xs)) {
                Text(formatTaka(sale.totalAmount), style = BsType.Amount, color = BsColors.Ink)
                when {
                    !sale.status.equals("COMPLETED", ignoreCase = true) -> StatusPill(sale.status)
                    sale.dueAmount.signum() > 0 -> BsBadge("বাকি ${formatTaka(sale.dueAmount)}", tone = BsTone.Danger)
                    else -> BsBadge("পরিশোধিত", tone = BsTone.Success)
                }
            }
        }
    }
}
