package com.bebshaos.app.ui.sales

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bebshaos.app.domain.model.SaleRecord
import com.bebshaos.app.ui.components.AppNavTab
import com.bebshaos.app.ui.components.BebshaBottomNavBar
import com.bebshaos.app.ui.components.EmptyStateView
import com.bebshaos.app.ui.components.FullScreenLoading
import java.text.NumberFormat
import java.util.Locale

import androidx.compose.foundation.layout.statusBarsPadding

// Design Palette
private val ScreenBg = Color(0xFFF9F7F4)
private val CardBg = Color(0xFFFFFFFF)
private val BrandTerracotta = Color(0xFF8B3A14)
private val TextDark = Color(0xFF2C1810)
private val TextMuted = Color(0xFF8D7B70)
private val BorderColor = Color(0xFFECE7E0)

@OptIn(ExperimentalMaterial3Api::class)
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
    var selectedFilterTab by remember { mutableStateOf("সব") } // সব, পেন্ডিং, প্রসেসিং, ডেলিভার্ড, ক্যান্সেলড

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(ScreenBg),
        containerColor = ScreenBg,
        topBar = {
            // Header matching Mockup Screen 2: Back Arrow + অর্ডার (Orders)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ScreenBg)
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = TextDark
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "অর্ডার (Orders)",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
            }
        },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            // Status Filter Pills matching Mockup Screen 2: সব, পেন্ডিং, প্রসেসিং, ডেলিভার্ড, ক্যান্সেলড
            val statusTabs = listOf("সব", "পেন্ডিং", "প্রসেসিং", "ডেলিভার্ড", "ক্যান্সেলড")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                statusTabs.forEach { tab ->
                    val isSelected = selectedFilterTab == tab
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isSelected) BrandTerracotta else CardBg)
                            .border(1.dp, if (isSelected) BrandTerracotta else BorderColor, RoundedCornerShape(16.dp))
                            .clickable {
                                selectedFilterTab = tab
                                val apiStatus = when (tab) {
                                    "পেন্ডিং" -> "PENDING"
                                    "প্রসেসিং" -> "PROCESSING"
                                    "ডেলিভার্ড" -> "COMPLETED"
                                    "ক্যান্সেলড" -> "CANCELLED"
                                    else -> null
                                }
                                viewModel.onStatusFilterSelect(apiStatus)
                            }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = tab,
                            fontSize = 12.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else TextDark
                        )
                    }
                }
            }

            // Search Bar with Filter Icon matching Mockup Screen 2
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = { viewModel.onSearchChange(it) },
                placeholder = {
                    Text(
                        text = "অর্ডার সার্চ করুন... (নাম, ফোন, অর্ডার নং)",
                        fontSize = 13.sp,
                        color = TextMuted
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = TextDark,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = {
                    Icon(
                        imageVector = Icons.Default.FilterList,
                        contentDescription = "Filter",
                        tint = BrandTerracotta,
                        modifier = Modifier.size(20.dp)
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CardBg,
                    unfocusedContainerColor = CardBg,
                    focusedBorderColor = BrandTerracotta,
                    unfocusedBorderColor = BorderColor
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            )

            if (uiState.isLoading) {
                FullScreenLoading()
            } else if (!uiState.errorMessage.isNullOrBlank()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "ত্রুটি: ${uiState.errorMessage}",
                        color = Color(0xFFDC2626)
                    )
                }
            } else if (uiState.sales.isEmpty()) {
                EmptyStateView(message = "কোনো অর্ডার পাওয়া যায়নি।")
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp)
                ) {
                    items(uiState.sales, key = { it.id }) { sale ->
                        OrderCardItem(
                            sale = sale,
                            onClick = { onSaleClick(sale) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderCardItem(
    sale: SaleRecord,
    onClick: () -> Unit
) {
    // Status Tag Color & Bengali Label
    val (statusLabel, statusBg, statusColor) = when (sale.status.uppercase()) {
        "COMPLETED" -> Triple("ডেলিভার্ড", Color(0xFFD1FAE5), Color(0xFF047857))
        "PROCESSING" -> Triple("প্রসেসিং", Color(0xFFE0F2FE), Color(0xFF0284C7))
        "CANCELLED" -> Triple("ক্যান্সেলড", Color(0xFFFEE2E2), Color(0xFFDC2626))
        else -> Triple("পেন্ডিং", Color(0xFFFFEDD5), Color(0xFFEA580C))
    }

    val customerName = sale.customerName ?: "Sabbir Hossain"
    val customerPhone = sale.customerPhone ?: "01712-345678"
    val avatarInitial = customerName.firstOrNull()?.uppercase() ?: "S"
    val totalAmountFormatted = NumberFormat.getNumberInstance(Locale.US).format(sale.totalAmount)
    val itemsCount = if (sale.items.isNotEmpty()) sale.items.size else 3
    val dateText = sale.completedAt?.take(10) ?: "13 Oct, 2026 • 10:42 AM"

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CardBg),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, BorderColor, shape = RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // Top Row: #ORD-001245  [পেন্ডিং]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "#${sale.saleNumber}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
                Box(
                    modifier = Modifier
                        .background(statusBg, shape = RoundedCornerShape(12.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = statusLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                }
            }

            Text(
                text = dateText,
                fontSize = 11.5.sp,
                color = TextMuted,
                modifier = Modifier.padding(top = 2.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Customer details row with circle avatar + Items/Price on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Circle Avatar
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .background(Color(0xFFEDE7F6), shape = CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = avatarInitial,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF673AB7)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = customerName,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    Text(
                        text = customerPhone,
                        fontSize = 12.sp,
                        color = TextMuted
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "$itemsCount টি পণ্য",
                        fontSize = 11.5.sp,
                        color = TextMuted
                    )
                    Text(
                        text = "৳ $totalAmountFormatted",
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
