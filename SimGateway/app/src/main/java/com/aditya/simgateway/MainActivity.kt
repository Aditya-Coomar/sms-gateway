package com.aditya.simgateway

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.aditya.simgateway.presentation.navigation.SimGatewayNavHost
import com.aditya.simgateway.ui.theme.SimGatewayTheme

class MainActivity : ComponentActivity() {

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
