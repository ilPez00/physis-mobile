package xyz.physis.mobile.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import xyz.physis.mobile.MainViewModel
import xyz.physis.mobile.model.Observation
import xyz.physis.mobile.ui.theme.*

@Composable
fun InboxScreen(vm: MainViewModel) {
    val observations by vm.observations.collectAsState(initial = emptyList())
    val inbox = remember(observations) {
        observations.filter { it.kind == "observation" && it.source in setOf("camera","share","voice","document","type") }
    }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Inbox", color = PhysisGold, fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text("Keep as a local note, carry to another view or discard.", color = PhysisTextDim, fontSize = 12.sp)
        Spacer(Modifier.height(12.dp))
        if (inbox.isEmpty()) {
            Text("Inbox empty. Capture something to begin.", color = PhysisOutline, fontSize = 13.sp)
        } else {
            LazyColumn { items(inbox, key = { it.id }) { obs ->
                Card(Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = PhysisSurface)) {
                    Column(Modifier.padding(12.dp)) {
                        Text(obs.content.take(120), color = PhysisText, fontSize = 13.sp, maxLines = 3)
                        Text("${obs.source} · ${obs.timestamp}", color = PhysisTextDim, fontSize = 10.sp)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextButton(onClick = { vm.keepCapture(obs) }) {
                                Text("Keep", fontSize = 11.sp)
                            }
                            TextButton(onClick = { vm.carryText(obs.content, obs.source) }) { Text("Carry") }
                            TextButton(onClick = { vm.deleteObservation(obs) }) {
                                Text("Discard", fontSize = 11.sp, color = PhysisTextDim)
                            }
                        }
                    }
                }
            } }
        }
    }
}
