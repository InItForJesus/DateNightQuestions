package com.initforjesus.datenightquestions

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.initforjesus.datenightquestions.ui.DateNightNavHost
import com.initforjesus.datenightquestions.ui.theme.DateNightTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DateNightTheme {
                DateNightNavHost()
            }
        }
    }
}
