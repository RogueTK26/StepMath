package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.ai.configureAppCheck
import com.example.ui.StepMathApp
import com.example.ui.theme.StepMathTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure App Check strictly before rendering UI or creating ViewModels.
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            StepMathTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    StepMathApp()
                }
            }
        }
    }
}
