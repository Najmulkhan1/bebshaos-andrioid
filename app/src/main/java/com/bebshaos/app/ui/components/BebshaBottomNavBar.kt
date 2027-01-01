package com.bebshaos.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.draw.clip
import com.bebshaos.app.domain.model.BusinessMenus
import com.bebshaos.app.ui.theme.BsColors

import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.GridView

/** Business type of the active organization, so every screen's bottom bar shows the same tabs. */
val LocalBusinessType = staticCompositionLocalOf<String?> { null }

enum class AppNavTab {
    HOME,       // হোম
    SALES,      // বিক্রি (POS)
    INVENTORY,  // ইনভেন্টরি
    REPORTS,    // রিপোর্ট
    MORE        // মেনু
}

// 5-tab Bottom Navigation Bar matching design mockup (হোম, বিক্রি, ইনভেন্টরি, রিপোর্ট, মেনু)
@Composable
fun BebshaBottomNavBar(
    currentTab: AppNavTab,
    onTabSelected: (AppNavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = BsColors.Ink
    val inactiveColor = BsColors.InkMuted
    val showProducts = BusinessMenus.showsProducts(LocalBusinessType.current)

    Column(modifier = modifier.fillMaxWidth().background(BsColors.Surface)) {
    HorizontalDivider(thickness = 1.dp, color = BsColors.Border)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(top = 4.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        BottomNavItem(
            label = "হোম",
            icon = if (currentTab == AppNavTab.HOME) Icons.Filled.Home else Icons.Outlined.Home,
            isSelected = currentTab == AppNavTab.HOME,
            activeColor = activeColor,
            inactiveColor = inactiveColor,
            onClick = { onTabSelected(AppNavTab.HOME) },
            modifier = Modifier.weight(1f)
        )

        if (showProducts) BottomNavItem(
            label = "বিক্রি",
            icon = if (currentTab == AppNavTab.SALES) Icons.Filled.ShoppingCart else Icons.Outlined.ShoppingCart,
            isSelected = currentTab == AppNavTab.SALES,
            activeColor = activeColor,
            inactiveColor = inactiveColor,
            onClick = { onTabSelected(AppNavTab.SALES) },
            modifier = Modifier.weight(1f)
        )

        if (showProducts) BottomNavItem(
            label = "স্টক",
            icon = if (currentTab == AppNavTab.INVENTORY) Icons.Filled.Inventory2 else Icons.Outlined.Inventory2,
            isSelected = currentTab == AppNavTab.INVENTORY,
            activeColor = activeColor,
            inactiveColor = inactiveColor,
            onClick = { onTabSelected(AppNavTab.INVENTORY) },
            modifier = Modifier.weight(1f)
        )

        BottomNavItem(
            label = "রিপোর্ট",
            icon = if (currentTab == AppNavTab.REPORTS) Icons.Filled.BarChart else Icons.Outlined.BarChart,
            isSelected = currentTab == AppNavTab.REPORTS,
            activeColor = activeColor,
            inactiveColor = inactiveColor,
            onClick = { onTabSelected(AppNavTab.REPORTS) },
            modifier = Modifier.weight(1f)
        )

        BottomNavItem(
            label = "মেনু",
            icon = if (currentTab == AppNavTab.MORE) Icons.Filled.GridView else Icons.Outlined.GridView,
            isSelected = currentTab == AppNavTab.MORE,
            activeColor = activeColor,
            inactiveColor = inactiveColor,
            onClick = { onTabSelected(AppNavTab.MORE) },
            modifier = Modifier.weight(1f)
        )
    }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (isSelected) BsColors.SurfaceSunken else Color.Transparent)
                .padding(horizontal = 20.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) BsColors.Brand else inactiveColor,
                modifier = Modifier.size(24.dp)
            )
        }
        Text(
            text = label,
            color = if (isSelected) activeColor else inactiveColor,
            fontSize = 11.5.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}
