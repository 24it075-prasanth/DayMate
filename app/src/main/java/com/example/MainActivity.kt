package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ui.DayMateApp
import com.example.ui.DayMateViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: DayMateViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DayMateApp(viewModel = viewModel)
        }
    }
}
