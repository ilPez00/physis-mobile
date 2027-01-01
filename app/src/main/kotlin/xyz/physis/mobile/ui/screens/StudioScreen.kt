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
fun StudioScreen(vm: MainViewModel) {
    val carried by vm.carried.collectAsState()
    val intentions by vm.intentions.collectAsState()
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Studio", color = PhysisGold, fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text("Reusable instruments. Save any query, view or operation as a shortcut.",
            color = PhysisTextDim, fontSize = 12.sp)
        Spacer(Modifier.height(12.dp))
        if (carried.isEmpty() && intentions.isEmpty()) {
            Text("No instruments yet. Use 'Make shortcut' from an object's menu.",
                color = PhysisOutline, fontSize = 13.sp)
        } else {
            carried.forEach { c ->
                Card(Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = PhysisSurface)) {
                    Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text(c.label, color = PhysisText, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        TextButton(onClick = { vm.pinShortcut(c.label, c.id) }) { Text("Pin", fontSize = 11.sp) }
                    }
                }
            }
            intentions.forEach { i ->
                Card(Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = PhysisSurface)) {
                    Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text(i.title, color = PhysisText, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        TextButton(onClick = { vm.resumeIntention(i.id) }) { Text("Resume", fontSize = 11.sp) }
                    }
                }
            }
        }
    }
}
