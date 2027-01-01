package xyz.physis.mobile.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import xyz.physis.mobile.MainViewModel
import xyz.physis.mobile.ui.theme.*

@Composable
fun HudRibbon(vm: MainViewModel, onCamera: () -> Unit = {}, onVoice: () -> Unit = {}) {
    Surface(color = PhysisSurface, tonalElevation = 2.dp) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            IconButton(onClick = onCamera) { Icon(Icons.Default.CameraAlt, contentDescription = "Camera", tint = PhysisViolet) }
            IconButton(onClick = onVoice) { Icon(Icons.Default.Mic, contentDescription = "Voice", tint = PhysisViolet) }
            IconButton(onClick = { vm.dispatchIntent("observe ") }) { Icon(Icons.Default.Edit, contentDescription = "Observe", tint = PhysisViolet) }
            IconButton(onClick = { vm.shareText("") }) { Icon(Icons.Default.Share, contentDescription = "Share", tint = PhysisViolet) }
            IconButton(onClick = {}) { Icon(Icons.Default.Search, contentDescription = "Search", tint = PhysisViolet) }
        }
    }
}
