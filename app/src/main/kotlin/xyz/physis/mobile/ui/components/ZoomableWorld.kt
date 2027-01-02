package xyz.physis.mobile.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import xyz.physis.mobile.model.*
import xyz.physis.mobile.ui.theme.*

/**
 * Three-level semantic zoom for the World screen.
 *
 * OVERVIEW  — all entities as a list of cards, pinch-out or double-tap to zoom into one
 * ENTITY    — one entity: its properties, related nodes, machines that apply
 * EVIDENCE  — the raw coherence nodes / observations backing one belief
 *
 * Pinch-in from ENTITY or EVIDENCE zooms back out.
 * The zoom transition is animated; the data shown at each level is distinct.
 */
@Composable
fun ZoomableWorldView(
    viewState: ViewState,
    entities: List<CoherenceNode>,
    machines: List<MachineEntry>,
    onInteraction: (PhysisInteraction) -> Unit,
    onContextAction: (ContextAction, CoherenceNode) -> Unit
) {
    val haptic = LocalHapticFeedback.current

    // Animated zoom scale for entry transition
    val zoomScale by animateFloatAsState(
        targetValue = when (viewState.zoom) {
            ZoomLevel.OVERVIEW  -> 1f
            ZoomLevel.ENTITY    -> 1f
            ZoomLevel.EVIDENCE  -> 1f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "zoom"
    )

    val context = LocalContext.current
    val reducedMotion = remember {
        try { android.provider.Settings.Global.getFloat(context.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f } catch (e: Exception) { false }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { scaleX = zoomScale; scaleY = zoomScale }
    ) {
        AnimatedContent(
            targetState = viewState.zoom,
            transitionSpec = {
                if (reducedMotion) {
                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                } else if (targetState.ordinal > initialState.ordinal) {
                    // Zooming in: new content slides in from bottom-right, old fades out
                    (slideInHorizontally { it / 4 } + fadeIn()) togetherWith
                            (slideOutHorizontally { -it / 4 } + fadeOut())
                } else {
                    // Zooming out: reverse
                    (slideInHorizontally { -it / 4 } + fadeIn()) togetherWith
                            (slideOutHorizontally { it / 4 } + fadeOut())
                }
            },
            label = "zoom_content"
        ) { level ->
            when (level) {
                ZoomLevel.OVERVIEW -> OverviewLevel(
                    entities = entities,
                    onFocus = { node ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onInteraction(PhysisInteraction.Focus(node.id))
                        onInteraction(PhysisInteraction.ZoomIn)
                    },
                    onLongPress = { node -> onContextAction(ContextAction.Inspect, node) }
                )
                ZoomLevel.ENTITY -> {
                    val focused = entities.find { it.id == viewState.focus }
                    EntityLevel(
                        node = focused,
                        relatedNodes = entities.filter { it.id != viewState.focus }.take(5),
                        machines = machines,
                        onZoomIn = { node ->
                            onInteraction(PhysisInteraction.Focus(node.id))
                            onInteraction(PhysisInteraction.ZoomIn)
                        },
                        onZoomOut = { onInteraction(PhysisInteraction.ZoomOut) },
                        onContextAction = { action -> focused?.let { onContextAction(action, it) } }
                    )
                }
                ZoomLevel.EVIDENCE -> {
                    val focused = entities.find { it.id == viewState.focus }
                    EvidenceLevel(
                        node = focused,
                        onZoomOut = { onInteraction(PhysisInteraction.ZoomOut) }
                    )
                }
            }
        }
    }
}

// ── OVERVIEW LEVEL ────────────────────────────────────────────────────────────

@Composable
private fun OverviewLevel(
    entities: List<CoherenceNode>,
    onFocus: (CoherenceNode) -> Unit,
    onLongPress: (CoherenceNode) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        ZoomBreadcrumb(levels = listOf("World"), current = 0)

        if (entities.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Hub, contentDescription = "Field", tint = PhysisOutline, modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("No remote entities", color = PhysisTextDim, fontSize = 15.sp)
                    Text("Connect to a Physis endpoint to load the world model",
                        color = PhysisOutline, fontSize = 12.sp)
                }
            }
            return@Column
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Text(
                    "${entities.size} entities · double-tap to inspect",
                    color = PhysisTextDim,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                )
            }
            items(entities, key = { it.id }) { node ->
                EntityOverviewCard(
                    node = node,
                    onDoubleTap = { onFocus(node) },
                    onLongPress = { onLongPress(node) }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EntityOverviewCard(
    node: CoherenceNode,
    onDoubleTap: () -> Unit,
    onLongPress: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongPress()
                },
                onDoubleClick = { onDoubleTap() },
                onClick = { onDoubleTap() }
            ),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = PhysisSurface)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(
                        color = kindColor(node.kind ?: "fact"),
                        shape = RoundedCornerShape(4.dp)
                    )
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = node.content,
                    color = PhysisText,
                    fontSize = 14.sp,
                    maxLines = 2,
                    lineHeight = 20.sp
                )
                node.kind?.let {
                    Text(text = it, color = PhysisTextDim, fontSize = 11.sp)
                }
            }
            node.score?.let {
                Text("%.2f".format(it), color = PhysisVioletDim, fontSize = 11.sp)
            }
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = PhysisOutline,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

// ── ENTITY LEVEL ──────────────────────────────────────────────────────────────

@Composable
private fun EntityLevel(
    node: CoherenceNode?,
    relatedNodes: List<CoherenceNode>,
    machines: List<MachineEntry>,
    onZoomIn: (CoherenceNode) -> Unit,
    onZoomOut: () -> Unit,
    onContextAction: (ContextAction) -> Unit
) {
    if (node == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Entity not found", color = PhysisTextDim)
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ZoomBreadcrumb(
            levels = listOf("World", node.content.take(24) + if (node.content.length > 24) "…" else ""),
            current = 1,
            onNavigate = { onZoomOut() }
        )

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Primary card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = PhysisSurface2),
                    border = BorderStroke(1.dp, PhysisVioletDim)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .background(kindColor(node.kind ?: "fact").copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(node.kind ?: "fact", color = kindColor(node.kind ?: "fact"), fontSize = 11.sp)
                            }
                            node.score?.let {
                                Text("confidence %.0f%%".format(it * 100), color = PhysisTextDim, fontSize = 11.sp)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = node.content,
                            color = PhysisText,
                            fontSize = 16.sp,
                            lineHeight = 24.sp,
                            fontWeight = FontWeight.Medium
                        )
                        node.created_at?.let {
                            Spacer(Modifier.height(8.dp))
                            Text(text = it, color = PhysisTextDim, fontSize = 11.sp)
                        }
                    }
                }
            }

            // Actions
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onContextAction(ContextAction.ViewEvidence) },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PhysisViolet),
                        border = BorderStroke(1.dp, PhysisVioletDim),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Verified, contentDescription = "Evidence", modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Evidence", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { onContextAction(ContextAction.Relate()) },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PhysisGold),
                        border = BorderStroke(1.dp, PhysisOutline),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.AccountTree, contentDescription = "World", modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Relate", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { onContextAction(ContextAction.Delegate()) },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PhysisTextDim),
                        border = BorderStroke(1.dp, PhysisOutline),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.SmartToy, contentDescription = "Agents", modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Delegate", fontSize = 12.sp)
                    }
                }
            }

            // Related entities
            if (relatedNodes.isNotEmpty()) {
                item {
                    Text(
                        "Related",
                        color = PhysisTextDim,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 2.sp
                    )
                }
                items(relatedNodes, key = { "rel_${it.id}" }) { related ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onZoomIn(related) },
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = PhysisSurface)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.size(6.dp).background(kindColor(related.kind ?: "fact"), RoundedCornerShape(3.dp)))
                            Text(related.content, color = PhysisText, fontSize = 13.sp, modifier = Modifier.weight(1f), maxLines = 1)
                            Icon(Icons.Default.ChevronRight, contentDescription = "Open", tint = PhysisOutline, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }

            // Applicable machines
            if (machines.isNotEmpty()) {
                item {
                    Text(
                        "Applicable machines",
                        color = PhysisTextDim,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 2.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                items(machines.take(3), key = { "mach_${it.name}" }) { m ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(PhysisSurface, RoundedCornerShape(8.dp))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Memory, null, tint = PhysisVioletDim, modifier = Modifier.size(16.dp))
                        Text(m.label ?: m.name, color = PhysisTextDim, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

// ── EVIDENCE LEVEL ────────────────────────────────────────────────────────────

@Composable
private fun EvidenceLevel(
    node: CoherenceNode?,
    onZoomOut: () -> Unit
) {
    if (node == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No evidence found", color = PhysisTextDim)
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ZoomBreadcrumb(
            levels = listOf("World", node.content.take(20) + "…", "Evidence"),
            current = 2,
            onNavigate = { onZoomOut() }
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text("Source belief", color = PhysisTextDim, fontSize = 11.sp, letterSpacing = 2.sp)
                Spacer(Modifier.height(6.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = PhysisSurface2)
                ) {
                    Text(
                        node.content,
                        color = PhysisText,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            item {
                Text("Provenance", color = PhysisTextDim, fontSize = 11.sp, letterSpacing = 2.sp)
            }

            // Provenance rows — show what we know from the node
            listOf(
                "ID" to node.id,
                "Kind" to (node.kind ?: "fact"),
                "Created" to (node.created_at ?: "unknown"),
                "Confidence" to (node.score?.let { "%.0f%%".format(it * 100) } ?: "unscored"),
                "Source" to "physis-service (remote)"
            ).forEach { (label, value) ->
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(PhysisSurface, RoundedCornerShape(8.dp))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(label, color = PhysisTextDim, fontSize = 13.sp)
                        Text(value, color = PhysisText, fontSize = 13.sp)
                    }
                }
            }

            item {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onZoomOut,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PhysisTextDim),
                    border = BorderStroke(1.dp, PhysisOutline)
                ) {
                    Icon(Icons.Default.ZoomOut, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Back to entity")
                }
            }
        }
    }
}

// ── SHARED COMPONENTS ─────────────────────────────────────────────────────────

@Composable
fun ZoomBreadcrumb(
    levels: List<String>,
    current: Int,
    onNavigate: ((Int) -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        levels.forEachIndexed { i, label ->
            if (i > 0) {
                Text("›", color = PhysisOutline, fontSize = 14.sp)
            }
            Text(
                text = label,
                color = if (i == current) PhysisText else PhysisTextDim,
                fontSize = 13.sp,
                fontWeight = if (i == current) FontWeight.SemiBold else FontWeight.Normal,
                modifier = if (i < current && onNavigate != null)
                    Modifier.clickable { onNavigate(i) }
                else Modifier
            )
        }

        // Zoom level indicator
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            ZoomLevel.entries.forEachIndexed { i, _ ->
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(
                            if (i <= current) PhysisViolet else PhysisOutline,
                            RoundedCornerShape(3.dp)
                        )
                )
            }
        }
    }
}

private fun kindColor(kind: String) = when (kind) {
    "goal"       -> PhysisGold
    "hypothesis" -> PhysisViolet
    "note"       -> PhysisSuccess
    "process"    -> PhysisGoldLight
    else         -> PhysisTextDim
}
