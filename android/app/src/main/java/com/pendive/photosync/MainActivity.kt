package com.pendive.photosync

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import com.pendive.photosync.ui.MainScreen
import com.pendive.photosync.ui.PhotoSyncTheme

class MainActivity : ComponentActivity() {
    private val model: SyncViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PhotoSyncTheme {
                MainScreen(model)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        model.refresh()
    }
}
