package com.example.sortit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.sortit.ui.navigation.SortItApp
import com.example.sortit.ui.theme.SortitTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as SortItApplication).container
        setContent {
            SortitTheme {
                SortItApp(appContainer = appContainer)
            }
        }
    }
}
