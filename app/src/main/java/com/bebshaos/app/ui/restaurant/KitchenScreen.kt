package com.bebshaos.app.ui.restaurant

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bebshaos.app.domain.model.FoodItemStatus
import com.bebshaos.app.domain.model.FoodOrderItem
import com.bebshaos.app.ui.components.ManageScaffold
import com.bebshaos.app.ui.components.ScreenStateBox
import com.bebshaos.app.ui.theme.BsCard
import com.bebshaos.app.ui.theme.BsColors
import com.bebshaos.app.ui.theme.BsDivider
import com.bebshaos.app.ui.theme.BsDropdownField
import com.bebshaos.app.ui.theme.BsPrimaryButton
import com.bebshaos.app.ui.theme.BsSecondaryButton

private const val LATE_MINUTES = 20

@Composable
fun KitchenScreen(viewModel: KitchenViewModel, onNavigateBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val now = rememberNow()
    RefreshWhileVisible(5_000) { viewModel.refresh() }

    // The phone stays on the counter, so don't let the screen go dark
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    // Some phones refuse a tone generator; the screen works without the sound
    val tone = remember { runCatching { ToneGenerator(AudioManager.STREAM_NOTIFICATION, ToneGenerator.MAX_VOLUME) }.getOrNull() }
    DisposableEffect(tone) { onDispose { tone?.release() } }
    LaunchedEffect(state.newTickets) {
        if (state.newTickets > 0) tone?.startTone(ToneGenerator.TONE_PROP_BEEP2, 400)
    }

    ManageScaffold("রান্নাঘর", onNavigateBack, state.message, viewModel::consumeMessage) { padding ->
        ScreenStateBox(
            isLoading = state.isLoading,
            errorMessage = state.error,
            isEmpty = state.tickets.isEmpty() && state.branches.size <= 1,
            emptyMessage = "রান্নার কিছু বাকি নেই। নতুন অর্ডার নিজে চলে আসবে।",
            padding = padding,
            onRetry = viewModel::retry
        ) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(300.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                state.branch?.takeIf { state.branches.size > 1 }?.let { branch ->
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        BsDropdownField(branch, state.branches, { it.name }, viewModel::selectBranch, label = "শাখা")
                    }
                    if (state.tickets.isEmpty() && state.error == null) item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(if (state.isLoading) "অর্ডার আনা হচ্ছে…" else "রান্নার কিছু বাকি নেই।", color = BsColors.InkMuted)
                    }
                }
                state.error?.let { item(span = { GridItemSpan(maxLineSpan) }) { Text("নতুন অর্ডার আনা যাচ্ছে না: $it", color = BsColors.Danger) } }
                items(state.tickets, key = { it.key }) { ticket ->
                    TicketCard(ticket, minutesSince(ticket.sentAt, now), !state.isWorking, { viewModel.advance(ticket, it) }, { viewModel.finish(ticket) })
                }
            }
        }
    }
}

@Composable
private fun TicketCard(ticket: KitchenTicket, waited: Long, enabled: Boolean, onItem: (FoodOrderItem) -> Unit, onFinish: () -> Unit) {
    val late = waited >= LATE_MINUTES && !ticket.allReady
    BsCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(0.dp),
        borderColor = if (ticket.allReady) BsColors.Success else if (late) BsColors.Danger else BsColors.Border
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text(ticket.order.title, style = MaterialTheme.typography.titleLarge, color = BsColors.Ink)
                Text("#${ticket.order.orderNumber}" + if (ticket.round > 1) " · পরে যোগ করা" else "", style = MaterialTheme.typography.bodySmall, color = BsColors.InkMuted)
            }
            Text("$waited মি.", style = MaterialTheme.typography.titleMedium, color = if (late) BsColors.Danger else BsColors.Ink)
        }
        ticket.items.forEach { item ->
            BsDivider()
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
                    .background(
                        when (item.status) {
                            FoodItemStatus.READY -> BsColors.SuccessSubtle
                            FoodItemStatus.PREPARING -> BsColors.WarningSubtle
                            else -> Color.Transparent
                        }
                    )
                    .clickable(enabled = enabled) { onItem(item) }
                    .padding(14.dp)
            ) {
                Text("${item.quantity}×", style = MaterialTheme.typography.titleLarge, color = BsColors.Ink, modifier = Modifier.padding(end = 12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.name, style = MaterialTheme.typography.titleMedium, color = BsColors.Ink)
                    item.note?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = BsColors.Danger) }
                }
                Text(
                    when (item.status) {
                        FoodItemStatus.NEW -> "শুরু করুন"
                        FoodItemStatus.PREPARING -> "তৈরি হয়েছে"
                        else -> "দেওয়া হয়েছে"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = BsColors.Brand
                )
            }
        }
        val button = Modifier.fillMaxWidth().padding(12.dp)
        if (ticket.allReady) BsSecondaryButton("সব দেওয়া হয়েছে", onFinish, button, enabled = enabled)
        else BsPrimaryButton("সব তৈরি", onFinish, button, enabled = enabled)
    }
}
