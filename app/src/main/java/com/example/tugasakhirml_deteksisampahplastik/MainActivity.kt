package com.example.tugasakhirml_deteksisampahplastik

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.tugasakhirml_deteksisampahplastik.ui.theme.TugasAkhirML_DeteksiSampahPlastikTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TugasAkhirML_DeteksiSampahPlastikTheme {
                MainScreen(viewModel = viewModel)
            }
        }
    }
}