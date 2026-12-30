package com.dvicentem.gymtracker.wear

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Scaffold
import com.dvicentem.gymtracker.wear.navigation.WearNavHost
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lifecycleScope.launch {
            val sender = (application as GymTrackerWearApplication).finishedSessionSender
            // With a saved state, the workout screen may be the one being restored.
            if (savedInstanceState == null) sender.tidyUpOpenSessions()
            sender.resendUnconfirmed()
        }
        setContent {
            MaterialTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) {
                    WearNavHost()
                }
            }
        }
    }
}
