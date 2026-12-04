package com.cleandroid.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.cleandroid.app.ui.CleanDroidTheme
import com.cleandroid.app.ui.CleanDroidApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CleanDroidTheme {
                CleanDroidApp()
            }
        }
    }
}
