package com.ferdyhape.nearly

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.ferdyhape.nearly.ui.pairing.PairingScreen
import com.ferdyhape.nearly.ui.theme.NearlyTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NearlyTheme {
                PairingScreen()
            }
        }
    }
}
