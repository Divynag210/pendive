package com.pendive.photosync

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.pendive.photosync.ui.AppScreen
import com.pendive.photosync.ui.PhotoSyncTheme

class MainActivity : ComponentActivity() {
    private val model: SyncViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // The top of every screen is dark, so the status bar icons stay light.
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        super.onCreate(savedInstanceState)
        setContent {
            PhotoSyncTheme {
                AppScreen(model, onDecline = { finish() })
            }
        }
    }

    override fun onResume() {
        super.onResume()
        model.refresh()
    }
}
