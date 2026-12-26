package com.aditya.simgateway

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.aditya.simgateway.presentation.navigation.SimGatewayNavHost
import com.aditya.simgateway.ui.theme.SimGatewayTheme

class MainActivity : ComponentActivity() {

    override fun onStop() {
        super.onStop()
        if (isChangingConfigurations) return

        val rose = com.aditya.simgateway.ui.theme.roseMode.value
        val selected = android.content.ComponentName(this, packageName + if (rose) ".Rose" else ".Teal")
        val previous = android.content.ComponentName(this, packageName + if (rose) ".Teal" else ".Rose")
        val manager = packageManager
        val enabled = android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        val disabled = android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        val flags = android.content.pm.PackageManager.DONT_KILL_APP
        fun active(component: android.content.ComponentName): Boolean =
            when (manager.getComponentEnabledSetting(component)) {
                android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> component.className.endsWith(".Teal")
                else -> manager.getComponentEnabledSetting(component) == enabled
            }
        if (active(selected) && !active(previous)) return

        if (android.os.Build.VERSION.SDK_INT >= 33) {
            manager.setComponentEnabledSettings(listOf(
                android.content.pm.PackageManager.ComponentEnabledSetting(selected, enabled, flags),
                android.content.pm.PackageManager.ComponentEnabledSetting(previous, disabled, flags)
            ))
        } else {
            manager.setComponentEnabledSetting(selected, enabled, flags)
            manager.setComponentEnabledSetting(previous, disabled, flags)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        com.aditya.simgateway.ui.theme.roseMode.value =
            getSharedPreferences("appearance", MODE_PRIVATE).getBoolean("rose", false)
        setContent {
            SimGatewayTheme {
                SimGatewayNavHost()
            }
        }
    }

}
