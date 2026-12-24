package com.bebshaos.app.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import android.view.Window
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import com.bebshaos.app.ui.theme.BebshaOSTheme
import java.io.File
import java.time.Duration
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeNoException
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowChoreographer

/** Lets a second of frames pass, so endless animations (spinners, a blinking cursor) cannot hang the test. */
private fun settle() = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(800))

/** Draws a screen without a phone and saves it to build/screens, so a layout change can be looked at. */
fun drawScreen(name: String, heightPx: Int = 2340, content: @Composable () -> Unit) {
    try {
        draw(name, heightPx, content)
    } catch (e: UnsatisfiedLinkError) {
        // Windows sometimes refuses to load Robolectric's drawing library; that says nothing about the screen.
        assumeNoException(e)
    }
}

private fun draw(name: String, heightPx: Int, content: @Composable () -> Unit) {
    ShadowChoreographer.setPaused(true)
    ShadowChoreographer.setFrameDelay(Duration.ofMillis(16))
    val controller = Robolectric.buildActivity(ComponentActivity::class.java)
    val activity = controller.get()
    activity.requestWindowFeature(Window.FEATURE_NO_TITLE)
    controller.setup()
    activity.setContent { BebshaOSTheme(content) }
    settle()
    val view = activity.window.decorView
    val width = 1080
    view.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(heightPx, View.MeasureSpec.EXACTLY))
    view.layout(0, 0, width, heightPx)
    settle()
    val bitmap = Bitmap.createBitmap(width, heightPx, Bitmap.Config.ARGB_8888)
    view.draw(Canvas(bitmap))
    val file = File("build/screens/$name.png").apply { parentFile!!.mkdirs() }
    file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    assertTrue("$name was not drawn", file.length() > 5_000)
}
