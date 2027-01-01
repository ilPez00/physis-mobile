package xyz.physis.mobile.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import xyz.physis.mobile.Screen
import xyz.physis.mobile.ui.theme.*

@Composable
fun HudRibbon(canSave: Boolean, save: () -> Unit, open: (Screen) -> Unit, onVoice: () -> Unit = {}) {
    Surface(color = PhysisSurface, tonalElevation = 2.dp) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            TextButton(enabled = canSave, onClick = save) { Text("Save text") }
            TextButton(onClick = onVoice) { Text("Voice") }
            TextButton(onClick = { open(Screen.Lens) }) { Text("Scan text") }
            TextButton(onClick = { open(Screen.Inbox) }) { Text(Screen.Inbox.label) }
            TextButton(onClick = { open(Screen.Memory) }) { Text("Recall") }
        }
    }
}
