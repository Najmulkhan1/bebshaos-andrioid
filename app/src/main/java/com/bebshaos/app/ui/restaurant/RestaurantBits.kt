package com.bebshaos.app.ui.restaurant

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.bebshaos.app.domain.model.FoodItemStatus
import com.bebshaos.app.ui.theme.BsTone
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant

/** Runs [block] now and then every [everyMs] while the screen is visible. */
@Composable
internal fun RefreshWhileVisible(everyMs: Long, block: suspend () -> Unit) {
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner) {
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                block()
                delay(everyMs)
            }
        }
    }
}

/** The time now, updated twice a minute, for "how long has this waited". */
@Composable
internal fun rememberNow(): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            now = System.currentTimeMillis()
        }
    }
    return now
}

internal fun minutesSince(iso: String, now: Long): Long =
    runCatching { Duration.between(Instant.parse(iso), Instant.ofEpochMilli(now)).toMinutes().coerceAtLeast(0) }.getOrDefault(0)

internal fun itemStatusBadge(status: String): Pair<String, BsTone> = when (status) {
    FoodItemStatus.PREPARING -> "রান্না হচ্ছে" to BsTone.Warning
    FoodItemStatus.READY -> "তৈরি" to BsTone.Success
    FoodItemStatus.SERVED -> "দেওয়া হয়েছে" to BsTone.Info
    FoodItemStatus.CANCELLED -> "বাতিল" to BsTone.Danger
    else -> "রান্নাঘরে গেছে" to BsTone.Neutral
}
