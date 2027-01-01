package xyz.physis.mobile.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import xyz.physis.mobile.MainViewModel
import xyz.physis.mobile.model.CoherenceNode
import xyz.physis.mobile.model.ContextAction
import xyz.physis.mobile.ui.components.PhysisContextMenu
import xyz.physis.mobile.ui.theme.*

/**
 * Universal object inspector — P0.
 *
 * Shows Properties · Relations · Evidence · History for any entity.
 * Reachable by tapping any entity card in World, Memory, or Home.
 *
 * "The same inspector works for a company, a philosophical concept,
 *  a person, a server or a physical location."
 */
@Composable
fun InspectorScreen(
    nodeId: String?,
    vm: MainViewModel,
    onBack: () -> Unit
) {
    val remoteNodes by vm.remoteNodes.collectAsState(initial = emptyList())
    val observations by vm.observations.collectAsState(initial = emptyList())

    // Resolve the node: remote first, then synthesise from local observations
    val node: InspectorObject? = remember(nodeId, remoteNodes, observations) {
        if (nodeId == null) return@remember null
        val remote = remoteNodes.find { it.id == nodeId }
        if (remote != null) {
            InspectorObject(
                id = remote.id,
                label = remote.content.take(60),
                kind = remote.kind ?: "fact",
                fullContent = remote.content,
                createdAt = remote.created_at,
                score = remote.score,
                source = "physis-service",
                properties = buildMap {
                    remote.kind?.let { put("kind", it) }
                    remote.score?.let { put("confidence", "%.0f%%".format(it * 100)) }
                    remote.created_at?.let { put("created", it) }
                    put("id", remote.id.take(16) + "…")
                },
                relatedIds = emptyList()
            )
        } else {
            val obs = observations.find { it.id == nodeId } ?: return@remember null
            InspectorObject(
                id = obs.id,
                label = obs.content.take(60),
                kind = obs.kind,
                fullContent = obs.content,
                createdAt = null,
                score = null,
                source = obs.source,
                properties = mapOf(
                    "kind" to obs.kind,
                    "source" to obs.source,
                    "synced" to if (obs.synced) "yes" else "local only",
                    "id" to obs.id.take(16) + "…"
                ),
                relatedIds = emptyList()
            )
        }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var contextMenuTarget by remember { mutableStateOf<InspectorObject?>(null) }
    val tabs = listOf("Properties", "Relations", "Evidence", "History")

    if (node == null) {
        Box(Modifier.fillMaxSize().background(PhysisNearBlack), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.SearchOff, null, tint = PhysisOutline, modifier = Modifier.size(48.dp))
                Spacer(Modifier.height(12.dp))
                Text("Entity not found", color = PhysisTextDim, fontSize = 15.sp)
                Spacer(Modifier.height(16.dp))
                TextButton(onClick = onBack) { Text("Back", color = PhysisViolet) }
            }
        }
        return
    }

    Box(modifier = Modifier.fillMaxSize().background(PhysisNearBlack)) {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            // ── Top bar ───────────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PhysisText)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .background(kindColor(node.kind).copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                node.kind.uppercase(),
                                color = kindColor(node.kind),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.sp
                            )
                        }
                        Text(node.source, color = PhysisOutline, fontSize = 11.sp)
                    }
                    Text(
                        node.label,
                        color = PhysisText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
                IconButton(onClick = { contextMenuTarget = node }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "More", tint = PhysisTextDim)
                }
            }

            // ── Tab row ───────────────────────────────────────────────────
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = PhysisSurface,
                contentColor = PhysisViolet
            ) {
                tabs.forEachIndexed { i, label ->
                    Tab(
                        selected = selectedTab == i,
                        onClick = { selectedTab = i },
                        text = { Text(label, fontSize = 12.sp) },
                        selectedContentColor = PhysisViolet,
                        unselectedContentColor = PhysisTextDim
                    )
                }
            }

            // ── Tab content ───────────────────────────────────────────────
            when (selectedTab) {
                0 -> PropertiesTab(node, nodeId, vm)
                1 -> RelationsTab(node, remoteNodes, vm)
                2 -> EvidenceTab(node)
                3 -> HistoryTab(node)
            }
        }

        // ── Context menu ──────────────────────────────────────────────────
        contextMenuTarget?.let { target ->
            PhysisContextMenu(
                visible = true,
                objectLabel = target.label,
                objectKind = target.kind,
                onAction = { action ->
                    when (action) {
                        is ContextAction.Delete -> {
                            vm.deleteObservationById(target.id)
                            onBack()
                        }
                        is ContextAction.Share -> vm.shareText(target.fullContent)
                        is ContextAction.CopyText -> vm.copyToClipboard(target.fullContent)
                        else -> {}
                    }
                },
                onDismiss = { contextMenuTarget = null }
            )
        }
    }
}

@Composable
private fun PropertiesTab(node: InspectorObject, nodeId: String?, vm: MainViewModel) {
    var showAlias by remember { mutableStateOf(false) }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Full content
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = PhysisSurface2),
                border = BorderStroke(1.dp, kindColor(node.kind).copy(alpha = 0.4f))
            ) {
                Text(
                    node.fullContent,
                    color = PhysisText,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        // Property rows
        item { SectionLabel("Properties") }
        items(node.properties.entries.toList()) { (k, v) ->
            PropertyRow(k, v)
        }

        // Action row
        item {
            Spacer(Modifier.height(4.dp))
            SectionLabel("Actions")
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionChip(Icons.Default.Add, "Observe") {}
                ActionChip(Icons.Default.AccountTree, "Relate") {}
                ActionChip(Icons.Default.SmartToy, "Delegate") {}
                ActionChip(Icons.AutoMirrored.Filled.AltRoute, "Simulate") {}
                ActionChip(Icons.Default.Edit, "Name this") { showAlias = true }
            }
            if (showAlias && nodeId != null) {
                var aliasText by remember { mutableStateOf("") }
                AlertDialog(
                    onDismissRequest = { showAlias = false },
                    title = { Text("Name this object") },
                    text = { OutlinedTextField(value = aliasText, onValueChange = { aliasText = it }, label = { Text("Alias") }) },
                    confirmButton = {
                        TextButton(onClick = {
                            if (aliasText.isNotBlank()) vm.addAlias(aliasText.trim(), nodeId, "entity")
                            showAlias = false
                        }) { Text("Save") }
                    },
                    dismissButton = { TextButton(onClick = { showAlias = false }) { Text("Cancel") } }
                )
            }
        }
    }
}

@Composable
private fun RelationsTab(
    node: InspectorObject,
    allNodes: List<CoherenceNode>,
    vm: MainViewModel
) {
    var newRelation by remember { mutableStateOf("") }
    var relationTarget by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item { SectionLabel("Outgoing relations") }

        if (node.relatedIds.isEmpty()) {
            item {
                Text(
                    "No relations recorded yet",
                    color = PhysisOutline,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        } else {
            items(node.relatedIds) { relId ->
                val rel = allNodes.find { it.id == relId }
                RelationRow(label = rel?.content?.take(50) ?: relId, verb = "relates_to")
            }
        }

        // Add relation
        item {
            Spacer(Modifier.height(8.dp))
            SectionLabel("Add relation")
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = relationTarget,
                onValueChange = { relationTarget = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Type entity name…", color = PhysisTextDim) },
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = PhysisText,
                    unfocusedTextColor = PhysisText,
                    cursorColor = PhysisViolet,
                    focusedBorderColor = PhysisViolet,
                    unfocusedBorderColor = PhysisOutline,
                    focusedContainerColor = PhysisSurface,
                    unfocusedContainerColor = PhysisSurface,
                ),
                singleLine = true,
                trailingIcon = {
                    if (relationTarget.isNotBlank()) {
                        IconButton(onClick = {
                            vm.saveObservation(
                                "${node.label} → relates_to → $relationTarget",
                                kind = "fact",
                                source = "inspector"
                            )
                            relationTarget = ""
                        }) {
                            Icon(Icons.Default.Add, contentDescription = "Add", tint = PhysisGold)
                        }
                    }
                }
            )
        }

        // Suggested — nearby nodes
        if (allNodes.isNotEmpty()) {
            item {
                Spacer(Modifier.height(8.dp))
                SectionLabel("Nearby entities (${allNodes.size} in world model)")
            }
            items(allNodes.take(5), key = { "sug_${it.id}" }) { candidate ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = PhysisSurface)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(candidate.content, color = PhysisTextDim, fontSize = 13.sp, modifier = Modifier.weight(1f), maxLines = 1)
                        TextButton(
                            onClick = {
                                vm.saveObservation(
                                    "${node.label} → relates_to → ${candidate.content.take(40)}",
                                    kind = "fact", source = "inspector"
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text("Link", color = PhysisGold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EvidenceTab(node: InspectorObject) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item { SectionLabel("Source") }
        item { PropertyRow("origin", node.source) }
        node.createdAt?.let { item { PropertyRow("created", it) } }
        node.score?.let { item { PropertyRow("confidence", "%.0f%%".format(it * 100)) } }

        item { Spacer(Modifier.height(8.dp)); SectionLabel("Epistemic status") }
        item {
            val (label, color, desc) = when (node.kind) {
                "hypothesis" -> Triple("HYPOTHESIS", PhysisViolet,
                    "This claim has not been fully verified against evidence.")
                "goal"       -> Triple("GOAL", PhysisGold,
                    "This is an intended future state, not a current observation.")
                "note"       -> Triple("NOTE", PhysisSuccess,
                    "Personal annotation. Not independently verified.")
                else         -> Triple("OBSERVED FACT", PhysisTextDim,
                    "This claim was recorded as a direct observation.")
            }
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.08f)),
                border = BorderStroke(1.dp, color.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(label, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(desc, color = PhysisTextDim, fontSize = 13.sp)
                }
            }
        }

        item {
            Spacer(Modifier.height(8.dp))
            Text(
                "Physis Mobile v0.2 — full provenance chain (observe → classify → store → recall) " +
                "is linked to physis-service 1.11.6. Additional evidence from connected sources " +
                "will appear here when available.",
                color = PhysisOutline,
                fontSize = 11.sp,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
private fun HistoryTab(node: InspectorObject) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item { SectionLabel("Change history") }
        item {
            // Single entry — the creation event
            TimelineEntry(
                label = "Created",
                detail = node.source,
                timestamp = node.createdAt ?: "unknown"
            )
        }
        item {
            Text(
                "Full history requires physis-service /api/v1/observe integration. " +
                "Append-only evidence log is the January roadmap item.",
                color = PhysisOutline,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

// ── Shared UI helpers ─────────────────────────────────────────────────────────

@Composable
private fun SectionLabel(text: String) {
    Text(
        text.uppercase(),
        color = PhysisTextDim,
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 2.sp,
        modifier = Modifier.padding(bottom = 4.dp)
    )
}

@Composable
private fun PropertyRow(key: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(PhysisSurface, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(key, color = PhysisTextDim, fontSize = 13.sp)
        Text(value, color = PhysisText, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun RelationRow(label: String, verb: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(PhysisSurface, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = PhysisVioletDim, modifier = Modifier.size(14.dp))
        Text(verb, color = PhysisVioletDim, fontSize = 11.sp)
        Text(label, color = PhysisText, fontSize = 13.sp, modifier = Modifier.weight(1f), maxLines = 1)
    }
}

@Composable
private fun ActionChip(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = PhysisTextDim),
        border = BorderStroke(1.dp, PhysisOutline),
        shape = RoundedCornerShape(8.dp)
    ) {
        Icon(icon, null, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, fontSize = 11.sp)
    }
}

@Composable
private fun TimelineEntry(label: String, detail: String, timestamp: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(10.dp).background(PhysisViolet, RoundedCornerShape(5.dp)))
            Spacer(Modifier.width(1.dp).height(32.dp).background(PhysisOutline))
        }
        Column {
            Text(label, color = PhysisText, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(detail, color = PhysisTextDim, fontSize = 12.sp)
            Text(timestamp, color = PhysisOutline, fontSize = 11.sp)
        }
    }
}

private fun kindColor(kind: String) = when (kind) {
    "goal"       -> PhysisGold
    "hypothesis" -> PhysisViolet
    "note"       -> PhysisSuccess
    else         -> PhysisTextDim
}

// ── View model ────────────────────────────────────────────────────────────────

data class InspectorObject(
    val id: String,
    val label: String,
    val kind: String,
    val fullContent: String,
    val createdAt: String?,
    val score: Double?,
    val source: String,
    val properties: Map<String, String>,
    val relatedIds: List<String>
)
