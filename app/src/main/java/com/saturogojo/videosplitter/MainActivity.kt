package com.saturogojo.videosplitter

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.saturogojo.videosplitter.core.BuildDefaults
import com.saturogojo.videosplitter.core.ProductStage

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VideoSplitterTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    M0ShellScreen()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun M0ShellScreen() {
    Scaffold(
        topBar = {
            TopAppBar(title = { Text(BuildDefaults.displayName) })
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Build shell ready",
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                text = "This is M0 only. Video picking and export are deliberately not enabled yet.",
                style = MaterialTheme.typography.bodyLarge,
            )
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Planned modes", style = MaterialTheme.typography.titleMedium)
                    ModeRow("Fast", "Copies compatible video at safe keyframe boundaries")
                    ModeRow("Exact", "Re-encodes for a requested cut when the device supports it")
                }
            }
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("M0 checks", style = MaterialTheme.typography.titleMedium)
                    CheckRow("Offline shell — no network permission")
                    CheckRow("Original video will remain read-only")
                    CheckRow("A96 gate: Android 13 recorded; ColorOS build still to record")
                    CheckRow("Package identity is provisional until release setup")
                }
            }
            Text(
                text = "Stage: ${ProductStage.M0_SHELL.name.replace('_', ' ')} • ${BuildDefaults.provisionalVersionName}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ModeRow(name: String, detail: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(name, style = MaterialTheme.typography.labelLarge)
        Text(detail, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun CheckRow(text: String) {
    Text(text = "• $text", style = MaterialTheme.typography.bodyMedium)
}
