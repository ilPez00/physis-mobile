package xyz.physis.mobile.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import xyz.physis.mobile.MainViewModel
import xyz.physis.mobile.model.Task
import xyz.physis.mobile.model.TaskStatus
import xyz.physis.mobile.model.TaskWorkspace
import xyz.physis.mobile.ui.theme.*

@Composable
fun WorkScreen(vm: MainViewModel) {
    val tasks by produceState(initialValue = emptyList<Task>()) {
        value = vm.allTasks()
    }
    var input by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Work", color = PhysisGold, fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text("Objectives, tasks, blockers, decisions.", color = PhysisTextDim, fontSize = 12.sp)
        Spacer(Modifier.height(12.dp))

        // Input
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = input, onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("What needs to happen?", color = PhysisOutline, fontSize = 13.sp) },
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )
            IconButton(onClick = {
                if (input.isNotBlank()) { vm.createTask(input.trim()); input = "" }
            }) { Icon(Icons.Default.Add, contentDescription = "Add task", tint = PhysisViolet) }
        }
        Spacer(Modifier.height(12.dp))

        // Blockers
        val blockers = tasks.filter { it.status == TaskStatus.BLOCKED }
        if (blockers.isNotEmpty()) {
            Text("BLOCKERS", color = PhysisTextDim, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
            blockers.forEach { t ->
                Card(Modifier.fillMaxWidth().padding(vertical = 2.dp), colors = CardDefaults.cardColors(containerColor = PhysisSurface)) {
                    Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Icon(Icons.Default.Block, null, tint = PhysisTextDim, modifier = Modifier.size(16.dp))
                        Text(t.title, color = PhysisText, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        TextButton(onClick = { vm.setTaskStatus(t.id, TaskStatus.PENDING) }) { Text("Unblock", fontSize = 11.sp) }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        // Pending tasks
        Text("TASKS", color = PhysisTextDim, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
        tasks.filter { it.status != TaskStatus.DONE && it.status != TaskStatus.CANCELLED && it.status != TaskStatus.BLOCKED }.forEach { t ->
            Card(Modifier.fillMaxWidth().padding(vertical = 2.dp), colors = CardDefaults.cardColors(containerColor = PhysisSurface)) {
                Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Checkbox(checked = false, onCheckedChange = { vm.setTaskStatus(t.id, TaskStatus.DONE) })
                    Text(t.title, color = PhysisText, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = { vm.setTaskStatus(t.id, TaskStatus.BLOCKED) }) { Text("Block", fontSize = 11.sp, color = PhysisTextDim) }
                }
            }
        }

        // Done
        val done = tasks.filter { it.status == TaskStatus.DONE }
        if (done.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text("DONE (${done.size})", color = PhysisTextDim, fontSize = 10.sp, letterSpacing = 2.sp)
            done.take(3).forEach { t ->
                Text("✓ ${t.title}", color = PhysisOutline, fontSize = 12.sp, modifier = Modifier.padding(start = 4.dp, top = 2.dp))
            }
        }
    }
}
