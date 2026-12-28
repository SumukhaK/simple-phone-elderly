package dev.sumukh.simplephone

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.sumukh.simplephone.ui.navigation.SimplePhoneNavHost
import dev.sumukh.simplephone.ui.theme.SimplePhoneTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as SimplePhoneApp).container
        setContent {
            SimplePhoneTheme {
                SimplePhoneNavHost(container)
            }
        }
    }
}
