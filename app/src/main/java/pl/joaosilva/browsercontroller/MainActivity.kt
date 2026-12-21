package pl.joaosilva.browsercontroller

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import pl.joaosilva.browsercontroller.ui.BrowserControllerApp
import pl.joaosilva.browsercontroller.ui.theme.BrowserControllerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BrowserControllerTheme {
                BrowserControllerApp()
            }
        }
    }
}
