package com.example.izinmu

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.izinmu.ui.theme.IzinMuTheme
import com.example.izinmu.uicontroller.IzinMuApp
import com.example.izinmu.viewmodel.PenyediaViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            IzinMuTheme {
                IzinMuApp(viewModel(factory = PenyediaViewModel.Factory))
            }
        }
    }
}
