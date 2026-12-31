package xyz.physis.mobile.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.compose.ui.unit.sp
import xyz.physis.mobile.MainViewModel
import xyz.physis.mobile.model.CoherenceNode
import xyz.physis.mobile.model.MachineEntry
import xyz.physis.mobile.ui.theme.*

@Composable
fun WorldScreen(vm: MainViewModel, navController: NavController? = null) {
    val machines by vm.machines.collectAsState(initial = emptyList())
    val remoteNodes by vm.remoteNodes.collectAsState(initial = emptyList())
    val connectionStatus by vm.connectionStatus.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PhysisNearBlack)
            .statusBarsPadding()
    ) {
        Text(
            text = "World",
            color = PhysisGold,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
        )

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = PhysisSurface,
            contentColor = PhysisViolet,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = PhysisViolet
                )
            }
        ) {
            listOf("Machines", "Coherence", "Entities").forEachIndexed { i, label ->
                Tab(
                    selected = selectedTab == i,
                    onClick = {
                        selectedTab = i
                        if (i == 1) vm.loadRemoteNodes()
                        if (i == 0) vm.loadMachines()
                    },
                    text = { Text(label, fontSize = 13.sp) },
                    selectedContentColor = PhysisViolet,
                    unselectedContentColor = PhysisTextDim
                )
            }
        }

        when (selectedTab) {
            0 -> MachinesTab(machines, vm)
            1 -> CoherenceTab(remoteNodes, vm, navController)
            2 -> EntitiesTab(vm, navController)
        }
    }
}

@Composable
private fun MachinesTab(machines: List<MachineEntry>, vm: MainViewModel) {
    var runningMachine by remember { mutableStateOf<String?>(null) }
    var machineResult by remember { mutableStateOf("") }

    LaunchedEffect(Unit) { vm.loadMachines() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (machines.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Default.Memory,
                    title = "No machines available",
                    subtitle = "Connect to a Physis endpoint to load machines"
                )
            }
        } else {
            items(machines) { machine ->
                MachineCard(
                    machine = machine,
                    isRunning = runningMachine == machine.name
                ) {
                    runningMachine = machine.name
                    machineResult = ""
                }
            }
        }
        if (machineResult.isNotBlank()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = PhysisSurface2)
                ) {
                    Text(
                        text = machineResult,
                        color = PhysisText,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MachineCard(
    machine: MachineEntry,
    isRunning: Boolean,
    onRun: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = PhysisSurface)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                Icons.Default.Memory,
                contentDescription = null,
                tint = PhysisViolet,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = machine.label ?: machine.name,
                    color = PhysisText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                if (machine.description != null) {
                    Text(
                        text = machine.description,
                        color = PhysisTextDim,
                        fontSize = 12.sp
                    )
                }
            }
            if (isRunning) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = PhysisViolet,
                    strokeWidth = 2.dp
                )
            } else {
                TextButton(
                    onClick = onRun,
                    colors = ButtonDefaults.textButtonColors(contentColor = PhysisGold)
                ) {
                    Text("Run", fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun CoherenceTab(nodes: List<CoherenceNode>, vm: MainViewModel, navController: NavController? = null) {
    LaunchedEffect(Unit) { vm.loadRemoteNodes() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (nodes.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Default.AccountTree,
                    title = "No coherence nodes",
                    subtitle = "Observations stored on the remote engine will appear here"
                )
            }
        } else {
            items(nodes, key = { it.id }) { node ->
                CoherenceNodeCard(node, onClick = { navController?.navigate("inspector/${node.id}") })
            }
        }
    }
}

@Composable
private fun CoherenceNodeCard(node: CoherenceNode, onClick: () -> Unit = {}) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = PhysisSurface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .background(PhysisVioletDim, RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = node.kind ?: "fact",
                        color = PhysisText,
                        fontSize = 10.sp
                    )
                }
                node.score?.let {
                    Text(
                        text = "%.2f".format(it),
                        color = PhysisTextDim,
                        fontSize = 11.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = node.content,
                color = PhysisText,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
            node.created_at?.let {
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = it, color = PhysisTextDim, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun EntitiesTab(vm: MainViewModel, navController: NavController? = null) {
    val observations by vm.observations.collectAsState(initial = emptyList())

    // Derive a simple entity list from local observations
    val entities = remember(observations) {
        observations
            .groupBy { it.kind }
            .entries
            .sortedByDescending { it.value.size }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text(
                text = "Local entity index (${observations.size} observations)",
                color = PhysisTextDim,
                fontSize = 12.sp,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
        if (entities.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Default.Lan,
                    title = "No entities",
                    subtitle = "Capture observations to build your entity index"
                )
            }
        } else {
            items(entities) { (kind, obs) ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = PhysisSurface)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Default.Circle,
                            contentDescription = null,
                            tint = when (kind) {
                                "goal" -> PhysisGold
                                "hypothesis" -> PhysisViolet
                                "note" -> PhysisSuccess
                                else -> PhysisTextDim
                            },
                            modifier = Modifier.size(10.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = kind, color = PhysisText, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Text(
                                text = obs.first().content.take(60) + if (obs.first().content.length > 60) "…" else "",
                                color = PhysisTextDim,
                                fontSize = 12.sp
                            )
                        }
                        Text(
                            text = obs.size.toString(),
                            color = PhysisViolet,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
