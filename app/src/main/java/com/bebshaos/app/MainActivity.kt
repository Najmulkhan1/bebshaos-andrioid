package com.bebshaos.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bebshaos.app.ui.components.LocalBusinessType
import com.bebshaos.app.ui.navigation.BebshaAppNavigation
import com.bebshaos.app.ui.theme.BebshaOSTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appContainer = (application as BebshaApplication).appContainer

        setContent {
            BebshaOSTheme {
                val organization by appContainer.authRepository.activeOrganizationState.collectAsStateWithLifecycle()
                CompositionLocalProvider(LocalBusinessType provides organization?.businessType) {
                    BebshaAppNavigation(appContainer = appContainer)
                }
            }
        }
    }
}
