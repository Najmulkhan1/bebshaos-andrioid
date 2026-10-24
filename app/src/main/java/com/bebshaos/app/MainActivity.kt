package com.bebshaos.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.bebshaos.app.ui.navigation.BebshaAppNavigation
import com.bebshaos.app.ui.theme.BebshaOSTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appContainer = (application as BebshaApplication).appContainer

        setContent {
            BebshaOSTheme {
                BebshaAppNavigation(appContainer = appContainer)
            }
        }
    }
}
