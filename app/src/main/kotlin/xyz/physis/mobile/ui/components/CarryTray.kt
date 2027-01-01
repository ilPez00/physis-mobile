package xyz.physis.mobile.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import xyz.physis.mobile.MainViewModel
import xyz.physis.mobile.model.CarriedObject
import xyz.physis.mobile.ui.theme.*

@Composable
fun CarryTray(vm: MainViewModel) {
    val carried by vm.carried.collectAsState()
    if (carried.isEmpty()) return
    Surface(
        color = PhysisSurface2,
        tonalElevation = 4.dp
    ) {
        Column(Modifier.fillMaxWidth().padding(8.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Carry · ${carried.size}", color = PhysisGold, fontSize = 12.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                TextButton(onClick = { vm.clearCarry() }) { Text("Clear all", color = PhysisTextDim, fontSize = 11.sp) }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                items(carried) { item ->
                    InputChip(
                        selected = false,
                        onClick = { vm.uncarry(item) },
                        label = { Text(item.label.take(18), fontSize = 11.sp) },
                        trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Remove", modifier = Modifier.size(14.dp)) }
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = { vm.shareText(carried.map { it.payload }.joinToString("\n")) }) { Text("Share", fontSize = 11.sp) }
                TextButton(onClick = { vm.saveObservation("Workspace: " + carried.map { it.label }.joinToString(", "), kind = "note", source = "carry") }) { Text("Make workspace", fontSize = 11.sp) }
            }
        }
    }
}
