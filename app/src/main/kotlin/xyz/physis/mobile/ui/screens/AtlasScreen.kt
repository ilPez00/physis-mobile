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
    val context = androidx.compose.ui.platform.LocalContext.current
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
                    Column(Modifier.padding(12.dp)) {
                        Text(o.content, color = PhysisText, fontSize = 13.sp)
                        Spacer(Modifier.height(6.dp))
                        TextButton(onClick = {
                            val uri = android.net.Uri.parse("geo:0,0?q=" + android.net.Uri.encode(o.content))
                            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, uri).apply {
                                setPackage("com.google.android.apps.maps")
                            }
                            try { context.startActivity(intent) } catch (e: Exception) {
                                val fallback = android.content.Intent(android.content.Intent.ACTION_VIEW, uri)
                                try { context.startActivity(fallback) } catch (e2: Exception) { }
                            }
                        }) { Text("Open in Maps", fontSize = 11.sp) }
                    }
                }
            }
        }
    }
}
