package com.pix.dayline

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.pix.dayline.ui.DaylineApp
import com.pix.dayline.data.DaylineStore
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private var launchAction by mutableStateOf<String?>(null)
    private var storageReady by mutableStateOf(false)
    private var storageFailed by mutableStateOf(false)

    private fun prepareStorage() {
        storageFailed = false
        lifecycleScope.launch {
            val ready = withContext(Dispatchers.IO) {
                runCatching {
                    val store = DaylineStore(applicationContext)
                    store.loadItems()
                    store.loadSpaces()
                }.isSuccess
            }
            storageReady = ready
            storageFailed = !ready
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        launchAction = intent?.getStringExtra(EXTRA_ACTION)

        setContent {
            if (storageReady) {
                DaylineApp(
                    externalAction = launchAction,
                    onExternalActionConsumed = { launchAction = null }
                )
            } else {
                MaterialTheme {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            if (storageFailed) {
                                Text("Could not open your calendar. No data has been deleted.")
                                TextButton(onClick = ::prepareStorage) { Text("Retry") }
                            } else {
                                CircularProgressIndicator()
                                Text("Opening your calendar", modifier = Modifier.padding(top = 16.dp))
                            }
                        }
                    }
                }
            }
        }
        prepareStorage()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        launchAction = intent.getStringExtra(EXTRA_ACTION)
    }

    companion object {
        const val EXTRA_ACTION = "dayline_action"
        const val ACTION_QUICK_ADD = "quick_add"
    }
}
