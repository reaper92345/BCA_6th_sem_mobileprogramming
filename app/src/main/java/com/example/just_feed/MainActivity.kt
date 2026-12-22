package com.example.just_feed

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.just_feed.ui.navigation.NavGraph
import com.example.just_feed.ui.theme.JustFeedTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            JustFeedTheme {
                NavGraph()
            }
        }
    }
}
