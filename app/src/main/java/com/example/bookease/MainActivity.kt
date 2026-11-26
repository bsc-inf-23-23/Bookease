package com.example.bookease

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.bookease.ui.navigation.BookEaseMainApp
import com.example.bookease.ui.theme.BookeaseTheme
import com.example.bookease.viewmodel.BookEaseViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BookeaseTheme {
                val viewModel: BookEaseViewModel = viewModel()
                BookEaseMainApp(viewModel = viewModel)
            }
        }
    }
}
