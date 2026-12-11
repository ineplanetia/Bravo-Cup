package kz.bravocup.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { BravoTheme { App() } }
    }

    override fun onResume() {
        super.onResume()
        Music.start()
    }

    override fun onPause() {
        super.onPause()
        Music.stop()
    }
}
