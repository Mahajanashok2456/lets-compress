package com.formready.kb

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.formready.kb.ads.AdManager
import com.formready.kb.monetization.BillingManager
import com.formready.kb.monetization.ProEntitlement
import com.formready.kb.ui.FormReadyApp
import com.formready.kb.ui.theme.FormReadyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ProEntitlement.init(this)
        BillingManager.initialize(this)
        AdManager.initialize(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            )
        )
        setContent {
            FormReadyTheme {
                FormReadyApp()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        BillingManager.refreshOnResume(this)
    }
}
