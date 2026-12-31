package xyz.physis.mobile.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import xyz.physis.mobile.MainViewModel
import xyz.physis.mobile.ui.theme.*

@Composable
fun AtlasScreen(vm: MainViewModel) {
    val obs by vm.observations.collectAsState(initial = emptyList())
    val places = obs.filter { it.kind == "place" || it.content.contains("place", ignoreCase = true) }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Atlas", color = PhysisGold, fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text("Geographic projection — full map integration (maplibre) pending.",
            color = PhysisTextDim, fontSize = 12.sp)
        Spacer(Modifier.height(12.dp))
        if (places.isEmpty()) {
            Text("No places captured yet. Observe a place to begin.", color = PhysisOutline, fontSize = 13.sp)
        } else {
            places.forEach { o ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = PhysisSurface)
                ) {
                    Text(o.content, color = PhysisText, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                }
            }
        }
    }
}
