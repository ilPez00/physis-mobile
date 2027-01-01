package xyz.physis.mobile.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import xyz.physis.mobile.MainViewModel
import xyz.physis.mobile.model.*
import xyz.physis.mobile.ui.components.PhysisContextMenu
import xyz.physis.mobile.ui.theme.*

/**
 * The Field — Physis's signature Interaction Mode.
 *
 * Not a chatbot. Not an app drawer. Not a dashboard.
 * A persistent cognitive workspace with five navigation dimensions:
 *   Structure  — relationships between things
 *   Scale      — concrete details ↔ abstractions
 *   Time       — past, present, projected states
 *   Perspective — lens through which something is represented
 *   Possibility — alternative states and executable transformations
 *
 * v0.2 implementation: discrete zoom levels, animated transitions,
 * three epistemic states (Observed/Represented/Possible), contextual
 * transformations via long-press, and graph + list lens projections.
 * Continuous multiscale rendering and drag-to-relate are v0.3.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FieldScreen(vm: MainViewModel) {
    val observations by vm.observations.collectAsState(initial = emptyList())
    val remoteNodes by vm.remoteNodes.collectAsState(initial = emptyList())
    val machines by vm.machines.collectAsState(initial = emptyList())
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val reducedMotion = remember {
        try {
            android.provider.Settings.Global.getFloat(
                context.contentResolver,
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        } catch (e: Exception) { false }
    }

    // ── Field state ───────────────────────────────────────────────────────
    var viewState by remember { mutableStateOf(ViewState()) }
    var input by remember { mutableStateOf("") }
    var contextTarget by remember { mutableStateOf<FieldNode?>(null) }
    var activeLens by remember { mutableStateOf(Lens.LIST) }
    var epistemicState by remember { mutableStateOf(EpistemicState.OBSERVED) }
    var showLensBar by remember { mutableStateOf(true) }

    // Merge local observations and remote nodes into Field nodes
    val fieldNodes: List<FieldNode> = remember(observations, remoteNodes, epistemicState, viewState.time) {
        val local = observations.map { obs ->
            FieldNode(
                id = obs.id,
                label = obs.content.take(80),
                kind = obs.kind,
                source = obs.source,
                epistemic = when (obs.kind) {
                    "hypothesis" -> EpistemicState.REPRESENTED
                    "goal"       -> EpistemicState.POSSIBLE
                    else         -> EpistemicState.OBSERVED
                },
                timestamp = obs.timestamp,
                isLocal = true
            )
        }
        val remote = remoteNodes.map { node ->
            FieldNode(
                id = node.id,
                label = node.content.take(80),
                kind = node.kind ?: "fact",
                source = "physis-service",
                epistemic = EpistemicState.OBSERVED,
                timestamp = 0L,
                isLocal = false,
                score = node.score
            )
        }
        val all = (local + remote).distinctBy { it.id }
        val temporally = when (val t = viewState.time) {
            is TemporalScope.Present -> all
            is TemporalScope.At     -> all.filter { it.timestamp == 0L || it.timestamp <= t.epochMs }
            is TemporalScope.Range  -> all.filter { it.timestamp == 0L || (it.timestamp in t.fromMs..t.toMs) }
        }
        when (epistemicState) {
            EpistemicState.OBSERVED    -> temporally.filter { it.epistemic == EpistemicState.OBSERVED }
            EpistemicState.REPRESENTED -> temporally.filter { it.epistemic != EpistemicState.POSSIBLE }
            EpistemicState.POSSIBLE    -> temporally
        }
    }

    val focusedNode = remember(viewState.focus, fieldNodes) {
        fieldNodes.find { it.id == viewState.focus }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PhysisNearBlack)
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    vm.saveObservation("New observation", kind = "observation", source = "field")
                })
            }
    ) {

        Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {

            // ── Field header ──────────────────────────────────────────────
            FieldHeader(
                viewState = viewState,
                focusedNode = focusedNode,
                epistemicState = epistemicState,
                onEpistemicChange = { epistemicState = it },
                onZoomOut = {
                    viewState = when (viewState.zoom) {
                        ZoomLevel.EVIDENCE -> viewState.copy(zoom = ZoomLevel.ENTITY)
                        ZoomLevel.ENTITY   -> viewState.copy(zoom = ZoomLevel.OVERVIEW, focus = null)
                        ZoomLevel.OVERVIEW -> viewState
                    }
                }
            )

            // ── Lens bar ──────────────────────────────────────────────────
            AnimatedVisibility(visible = showLensBar) {
                LensBar(
                    activeLens = activeLens,
                    onLensChange = { activeLens = it; viewState = viewState.copy(lens = it) }
                )
            }

            // ── Time slider (temporal navigation) — overview only
            AnimatedVisibility(visible = viewState.zoom == ZoomLevel.OVERVIEW) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.History, contentDescription = "History", tint = PhysisTextDim, modifier = Modifier.size(14.dp))
                    val sliderPos = when (val t = viewState.time) {
                        is TemporalScope.Present -> 1f
                        is TemporalScope.At -> {
                            val now = System.currentTimeMillis()
                            val thirtyDays = 30L * 86400000L
                            ((t.epochMs - (now - thirtyDays)).toFloat() / thirtyDays).coerceIn(0f, 1f)
                        }
                        else -> 1f
                    }
                    Slider(
                        value = sliderPos,
                        onValueChange = { v ->
                            viewState = if (v >= 0.99f) {
                                viewState.copy(time = TemporalScope.Present)
                            } else {
                                val now = System.currentTimeMillis()
                                val thirtyDays = 30L * 86400000L
                                viewState.copy(time = TemporalScope.At(now - thirtyDays + (v * thirtyDays).toLong()))
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = PhysisViolet,
                            activeTrackColor = PhysisVioletDim,
                            inactiveTrackColor = PhysisOutline
                        )
                    )
                    Text(
                        when (viewState.time) {
                            is TemporalScope.Present -> "Now"
                            else -> "Past"
                        },
                        color = PhysisTextDim, fontSize = 10.sp
                    )
                }
            }

            // ── Field canvas ──────────────────────────────────────────────
            var accumulatedScale by remember { mutableStateOf(1f) }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, _, zoom, _ ->
                            accumulatedScale *= zoom
                            when {
                                accumulatedScale >= 1.5f -> {
                                    viewState = when (viewState.zoom) {
                                        ZoomLevel.OVERVIEW -> viewState
                                        ZoomLevel.ENTITY -> viewState.copy(zoom = ZoomLevel.OVERVIEW, focus = null)
                                        ZoomLevel.EVIDENCE -> viewState.copy(zoom = ZoomLevel.ENTITY)
                                    }
                                    accumulatedScale = 1f
                                }
                                accumulatedScale <= 0.6f -> {
                                    viewState = when (viewState.zoom) {
                                        ZoomLevel.OVERVIEW -> viewState
                                        ZoomLevel.ENTITY -> viewState.copy(zoom = ZoomLevel.EVIDENCE)
                                        ZoomLevel.EVIDENCE -> viewState
                                    }
                                    accumulatedScale = 1f
                                }
                            }
                        }
                    }
            ) {
                AnimatedContent(
                    targetState = viewState.zoom to activeLens,
                    transitionSpec = {
                        if (reducedMotion) {
                            fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        } else {
                            (fadeIn(tween(220)) + scaleIn(tween(220), initialScale = 0.96f)) togetherWith
                            (fadeOut(tween(160)) + scaleOut(tween(160), targetScale = 1.04f))
                        }
                    },
                    label = "field_canvas"
                ) { (zoom, lens) ->
                    when (zoom) {
                        ZoomLevel.OVERVIEW -> when (lens) {
                            Lens.GRAPH -> GraphProjection(
                                nodes = fieldNodes,
                                focused = viewState.focus,
                                onFocus = { node ->
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewState = viewState.copy(focus = node.id, zoom = ZoomLevel.ENTITY)
                                },
                                onLongPress = { node -> contextTarget = node }
                            )
                            Lens.TIMELINE -> TimelineProjection(
                                nodes = fieldNodes,
                                onFocus = { node ->
                                    viewState = viewState.copy(focus = node.id, zoom = ZoomLevel.ENTITY)
                                },
                                onLongPress = { node -> contextTarget = node }
                            )
                            Lens.TABLE -> TableProjection(
                                nodes = fieldNodes,
                                onFocus = { node ->
                                    viewState = viewState.copy(focus = node.id, zoom = ZoomLevel.ENTITY)
                                },
                                onLongPress = { node -> contextTarget = node }
                            )
                            else -> ListProjection(
                                nodes = fieldNodes,
                                focused = viewState.focus,
                                onFocus = { node ->
                                    viewState = viewState.copy(focus = node.id, zoom = ZoomLevel.ENTITY)
                                },
                                onLongPress = { node -> contextTarget = node }
                            )
                        }

                        ZoomLevel.ENTITY -> EntityProjection(
                            node = focusedNode,
                            relatedNodes = fieldNodes.filter { it.id != viewState.focus }.take(6),
                            machines = machines,
                            onDrillDown = {
                                viewState = viewState.copy(zoom = ZoomLevel.EVIDENCE)
                            },
                            onRelatedFocus = { node ->
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewState = viewState.copy(focus = node.id)
                            },
                            onLongPress = { focusedNode?.let { contextTarget = it } },
                            onDelegate = { text ->
                                val agent = BUILT_IN_AGENTS.first()
                                vm.newConversation(agent)
                                vm.sendMessage(text, agent)
                            }
                        )

                        ZoomLevel.EVIDENCE -> EvidenceProjection(
                            node = focusedNode,
                            onZoomOut = { viewState = viewState.copy(zoom = ZoomLevel.ENTITY) }
                        )
                    }
                }
            }

            // ── Universal input bar ───────────────────────────────────────
            FieldInputBar(
                input = input,
                onInputChange = { input = it; showLensBar = input.isEmpty() },
                onSubmit = {
                    if (input.isNotBlank()) {
                        vm.dispatchIntent(input)
                        input = ""
                        showLensBar = true
                    }
                },
                viewState = viewState,
                nodeCount = fieldNodes.size
            )
        }

        // ── Context menu ──────────────────────────────────────────────────
        contextTarget?.let { node ->
            PhysisContextMenu(
                visible = true,
                objectLabel = node.label,
                objectKind = node.kind,
                onAction = { action ->
                    when (action) {
                        is ContextAction.Inspect     -> viewState = viewState.copy(focus = node.id, zoom = ZoomLevel.ENTITY)
                        is ContextAction.ViewEvidence-> viewState = viewState.copy(focus = node.id, zoom = ZoomLevel.EVIDENCE)
                        is ContextAction.Delete      -> if (node.isLocal) vm.deleteObservationById(node.id)
                        is ContextAction.Share       -> vm.shareText(node.label)
                        is ContextAction.CopyText    -> vm.copyToClipboard(node.label)
                        is ContextAction.Delegate    -> {
                            val agent = BUILT_IN_AGENTS.first()
                            vm.newConversation(agent)
                            vm.sendMessage("Research: ${node.label}", agent)
                        }
                        is ContextAction.MakeShortcut -> {
                            vm.pinShortcut(node.label, node.id)
                        }
                        is ContextAction.WhatsMissing -> {
                            val unprocessed = vm.observations.value.count { it.kind == "observation" }
                            vm.emitFeedback("Whats missing: " + unprocessed + " unprocessed, " + vm.carried.value.size + " carried")
                        }
                        is ContextAction.ForkWorld   -> {
                            vm.saveObservation(
                                "Hypothesis forked from: ${node.label}",
                                kind = "hypothesis", source = "field"
                            )
                        }
                        else -> {}
                    }
                    contextTarget = null
                },
                onDismiss = { contextTarget = null }
            )
        }
    }
}

// ── Field header ──────────────────────────────────────────────────────────────

@Composable
private fun FieldHeader(
    viewState: ViewState,
    focusedNode: FieldNode?,
    epistemicState: EpistemicState,
    onEpistemicChange: (EpistemicState) -> Unit,
    onZoomOut: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Zoom breadcrumb / back
            AnimatedContent(
                targetState = viewState.zoom,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "breadcrumb"
            ) { zoom ->
                when (zoom) {
                    ZoomLevel.OVERVIEW -> Text(
                        "FIELD",
                        color = PhysisGold,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 3.sp
                    )
                    ZoomLevel.ENTITY, ZoomLevel.EVIDENCE -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = onZoomOut,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PhysisTextDim, modifier = Modifier.size(18.dp))
                        }
                        Text(
                            focusedNode?.label?.take(28)?.let { if (focusedNode.label.length > 28) "$it…" else it } ?: "Entity",
                            color = PhysisText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        if (zoom == ZoomLevel.EVIDENCE) {
                            Text("›", color = PhysisOutline, fontSize = 13.sp)
                            Text("Evidence", color = PhysisVioletDim, fontSize = 13.sp)
                        }
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            // Zoom dots
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                ZoomLevel.entries.forEachIndexed { i, level ->
                    Box(
                        modifier = Modifier
                            .size(if (level == viewState.zoom) 8.dp else 6.dp)
                            .background(
                                if (level == viewState.zoom) PhysisViolet else PhysisOutline,
                                RoundedCornerShape(4.dp)
                            )
                    )
                }
            }
        }

        // Epistemic state switcher — only on OVERVIEW
        AnimatedVisibility(visible = viewState.zoom == ZoomLevel.OVERVIEW) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                EpistemicState.entries.forEach { state ->
                    val selected = state == epistemicState
                    FilterChip(
                        selected = selected,
                        onClick = { onEpistemicChange(state) },
                        label = { Text(state.label, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = PhysisSurface,
                            labelColor = PhysisTextDim,
                            selectedContainerColor = state.color.copy(alpha = 0.2f),
                            selectedLabelColor = state.color
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = PhysisOutline,
                            selectedBorderColor = state.color.copy(alpha = 0.5f)
                        )
                    )
                }
            }
        }
    }
}

// ── Lens bar ──────────────────────────────────────────────────────────────────

@Composable
private fun LensBar(activeLens: Lens, onLensChange: (Lens) -> Unit) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val lenses = listOf(
            Lens.LIST to "List",
            Lens.GRAPH to "Graph",
            Lens.TIMELINE to "Time",
            Lens.TABLE to "Table"
        )
        items(lenses) { (lens, label) ->
            FilterChip(
                selected = lens == activeLens,
                onClick = { onLensChange(lens) },
                label = { Text(label, fontSize = 12.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = PhysisSurface2,
                    labelColor = PhysisTextDim,
                    selectedContainerColor = PhysisVioletDim,
                    selectedLabelColor = PhysisText
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true, selected = lens == activeLens,
                    borderColor = PhysisOutline, selectedBorderColor = PhysisViolet
                )
            )
        }
    }
}

// ── LIST projection ───────────────────────────────────────────────────────────

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ListProjection(
    nodes: List<FieldNode>,
    focused: String?,
    onFocus: (FieldNode) -> Unit,
    onLongPress: (FieldNode) -> Unit
) {
    if (nodes.isEmpty()) {
        FieldEmptyState()
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        item {
            Text(
                "${nodes.size} entities · tap to inspect · long-press to act",
                color = PhysisOutline,
                fontSize = 11.sp,
                modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
            )
        }
        items(nodes, key = { it.id }) { node ->
            FieldNodeCard(
                node = node,
                isFocused = node.id == focused,
                onClick = { onFocus(node) },
                onLongPress = { onLongPress(node) }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FieldNodeCard(
    node: FieldNode,
    isFocused: Boolean,
    onClick: () -> Unit,
    onLongPress: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val reducedMotion = remember {
        try {
            android.provider.Settings.Global.getFloat(
                context.contentResolver,
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        } catch (e: Exception) { false }
    }
    val scale by animateFloatAsState(if (isFocused) 1.02f else 1f, label = "card_scale")

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .semantics(mergeDescendants = true) {
                contentDescription = "${node.label}, ${node.kind}, ${node.epistemic.label}"
            }
            .combinedClickable(
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongPress()
                },
                onDoubleClick = { onClick() },
                onClick = { onClick() }
            ),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isFocused) PhysisSurface2 else PhysisSurface
        ),
        border = if (isFocused) BorderStroke(1.dp, PhysisViolet) else null
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Epistemic indicator
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(
                        node.epistemic.color.copy(alpha = if (isFocused) 1f else 0.7f),
                        RoundedCornerShape(5.dp)
                    )
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    node.label,
                    color = PhysisText,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    maxLines = 2
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(node.kind, color = PhysisTextDim, fontSize = 11.sp)
                    if (!node.isLocal) {
                        Text("·", color = PhysisOutline, fontSize = 11.sp)
                        Icon(Icons.Default.Cloud, null, tint = PhysisVioletDim, modifier = Modifier.size(10.dp))
                    }
                    node.score?.let {
                        Text("·", color = PhysisOutline, fontSize = 11.sp)
                        Text("%.0f%%".format(it * 100), color = PhysisVioletDim, fontSize = 11.sp)
                    }
                }
            }
            Icon(Icons.Default.ChevronRight, contentDescription = "Open", tint = PhysisOutline, modifier = Modifier.size(16.dp))
        }
    }
}

// ── GRAPH projection ──────────────────────────────────────────────────────────

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GraphProjection(
    nodes: List<FieldNode>,
    focused: String?,
    onFocus: (FieldNode) -> Unit,
    onLongPress: (FieldNode) -> Unit
) {
    if (nodes.isEmpty()) {
        FieldEmptyState()
        return
    }
    // v0.2: force-layout approximation using lazy grid with size reflecting score/recency
    // Continuous spring physics is v0.3+
    Box(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Adaptive(140.dp),
            verticalItemSpacing = 8.dp,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 8.dp)
        ) {
            items(nodes, key = { it.id }) { node ->
                val isFocused = node.id == focused
                val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val reducedMotion = remember {
        try {
            android.provider.Settings.Global.getFloat(
                context.contentResolver,
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        } catch (e: Exception) { false }
    }
                val importance = (node.score ?: 0.5).coerceIn(0.3, 1.0).toFloat()

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onLongPress(node)
                            },
                            onClick = { onFocus(node) }
                        ),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isFocused) PhysisSurface2 else PhysisSurface
                    ),
                    border = BorderStroke(
                        width = if (isFocused) 1.5.dp else 1.dp,
                        color = node.epistemic.color.copy(alpha = if (isFocused) 0.8f else 0.3f)
                    )
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Box(
                            modifier = Modifier
                                .size((8 + importance * 8).dp)
                                .background(node.epistemic.color.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            node.label,
                            color = PhysisText,
                            fontSize = (12 + importance * 2).sp,
                            maxLines = 3,
                            lineHeight = 18.sp
                        )
                        Text(node.kind, color = PhysisTextDim, fontSize = 10.sp, modifier = Modifier.padding(top = 2.dp))
                    }
                }
            }
        }
    }
}

// ── ENTITY projection ─────────────────────────────────────────────────────────

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EntityProjection(
    node: FieldNode?,
    relatedNodes: List<FieldNode>,
    machines: List<MachineEntry>,
    onDrillDown: () -> Unit,
    onRelatedFocus: (FieldNode) -> Unit,
    onLongPress: () -> Unit,
    onDelegate: (String) -> Unit
) {
    if (node == null) {
        FieldEmptyState()
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Primary entity card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(onLongClick = onLongPress, onClick = onDrillDown),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = PhysisSurface2),
                border = BorderStroke(1.5.dp, node.epistemic.color.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Epistemic badge
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .background(node.epistemic.color.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                node.epistemic.label.uppercase(),
                                color = node.epistemic.color,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }
                        Text(node.kind, color = PhysisTextDim, fontSize = 11.sp)
                        node.score?.let {
                            Text("·", color = PhysisOutline, fontSize = 11.sp)
                            Text("%.0f%%".format(it * 100), color = PhysisVioletDim, fontSize = 11.sp)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        node.label,
                        color = PhysisText,
                        fontSize = 17.sp,
                        lineHeight = 25.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDrillDown,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PhysisViolet),
                            border = BorderStroke(1.dp, PhysisVioletDim),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Verified, contentDescription = "Evidence", modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Evidence", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { onDelegate("Research and expand: ${node.label}") },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PhysisGold),
                            border = BorderStroke(1.dp, PhysisOutline),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.SmartToy, contentDescription = "Agents", modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Delegate", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Related nodes
        if (relatedNodes.isNotEmpty()) {
            item {
                Text(
                    "RELATED",
                    color = PhysisTextDim,
                    fontSize = 10.sp,
                    letterSpacing = 2.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 2.dp, top = 2.dp)
                )
            }
            items(relatedNodes, key = { "rel_${it.id}" }) { related ->
                FieldNodeCard(
                    node = related,
                    isFocused = false,
                    onClick = { onRelatedFocus(related) },
                    onLongPress = {}
                )
            }
        }

        // Applicable machines
        if (machines.isNotEmpty()) {
            item {
                Text(
                    "MACHINES",
                    color = PhysisTextDim,
                    fontSize = 10.sp,
                    letterSpacing = 2.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 2.dp, top = 2.dp)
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
                    Text(m.label ?: m.name, color = PhysisTextDim, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    TextButton(
                        onClick = { onDelegate("Run ${m.name} on: ${node.label}") },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) { Text("Run", color = PhysisGold, fontSize = 12.sp) }
                }
            }
        }
    }
}

// ── TIMELINE projection ────────────────────────────────────────────────────────

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TimelineProjection(
    nodes: List<FieldNode>,
    onFocus: (FieldNode) -> Unit,
    onLongPress: (FieldNode) -> Unit
) {
    if (nodes.isEmpty()) { FieldEmptyState(); return }
    val sorted = nodes.sortedBy { it.timestamp }
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        item {
            Text(
                "${sorted.size} events - chronological",
                color = PhysisOutline, fontSize = 11.sp,
                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
            )
        }
        items(sorted, key = { it.id }) { node ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(onClick = { onFocus(node) }, onLongClick = { onLongPress(node) })
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(node.epistemic.color, RoundedCornerShape(5.dp))
                    )
                    Box(modifier = Modifier.width(1.dp).height(24.dp).background(PhysisOutline))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(node.label, color = PhysisText, fontSize = 13.sp, maxLines = 2, lineHeight = 18.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(node.kind, color = PhysisTextDim, fontSize = 10.sp)
                        if (node.timestamp > 0) {
                            Text(".", color = PhysisOutline, fontSize = 10.sp)
                            Text(
                                java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                                    .format(java.util.Date(node.timestamp)),
                                color = PhysisVioletDim, fontSize = 10.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

// ── TABLE projection ──────────────────────────────────────────────────────────

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TableProjection(
    nodes: List<FieldNode>,
    onFocus: (FieldNode) -> Unit,
    onLongPress: (FieldNode) -> Unit
) {
    if (nodes.isEmpty()) { FieldEmptyState(); return }
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PhysisSurface2, RoundedCornerShape(6.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Entity", color = PhysisTextDim, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(2f))
                Text("Kind", color = PhysisTextDim, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text("State", color = PhysisTextDim, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            }
        }
        items(nodes, key = { it.id }) { node ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(onClick = { onFocus(node) }, onLongClick = { onLongPress(node) })
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(node.label, color = PhysisText, fontSize = 12.sp, maxLines = 1, modifier = Modifier.weight(2f))
                Text(node.kind, color = PhysisTextDim, fontSize = 11.sp, modifier = Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(node.epistemic.color, RoundedCornerShape(4.dp))
                )
                Text(node.epistemic.label, color = node.epistemic.color, fontSize = 10.sp, modifier = Modifier.weight(1f))
            }
            HorizontalDivider(color = PhysisOutline.copy(alpha = 0.4f))
        }
    }
}


// ── EVIDENCE projection ───────────────────────────────────────────────────────

@Composable
private fun EvidenceProjection(node: FieldNode?, onZoomOut: () -> Unit) {
    if (node == null) { FieldEmptyState(); return }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = PhysisSurface2),
                border = BorderStroke(1.dp, node.epistemic.color.copy(alpha = 0.4f))
            ) {
                Text(node.label, color = PhysisText, fontSize = 15.sp, lineHeight = 22.sp,
                    modifier = Modifier.padding(14.dp))
            }
        }
        item {
            Text("PROVENANCE", color = PhysisTextDim, fontSize = 10.sp,
                letterSpacing = 2.sp, fontWeight = FontWeight.SemiBold)
        }
        listOf(
            "Kind" to node.kind,
            "Epistemic state" to node.epistemic.label,
            "Source" to node.source,
            "Confidence" to (node.score?.let { "%.0f%%".format(it * 100) } ?: "unscored"),
            "Stored" to if (node.isLocal) "local device" else "physis-service"
        ).forEach { (k, v) ->
            item {
                Row(
                    Modifier.fillMaxWidth().background(PhysisSurface, RoundedCornerShape(8.dp)).padding(12.dp),
                    Arrangement.SpaceBetween
                ) {
                    Text(k, color = PhysisTextDim, fontSize = 13.sp)
                    Text(v, color = PhysisText, fontSize = 13.sp, fontWeight = FontWeight.Medium)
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

// ── Universal input bar ───────────────────────────────────────────────────────

@Composable
private fun FieldInputBar(
    input: String,
    onInputChange: (String) -> Unit,
    onSubmit: () -> Unit,
    viewState: ViewState,
    nodeCount: Int
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(PhysisNearBlack)
    ) {
        HorizontalDivider(color = PhysisOutline)

        // Intent hint strip
        AnimatedVisibility(visible = input.isEmpty()) {
            LazyRow(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val hints = listOf("Observe", "Query", "Relate", "Delegate", "Simulate", "Fork")
                items(hints) { hint ->
                    SuggestionChip(
                        onClick = { onInputChange("$hint ") },
                        label = { Text(hint, fontSize = 11.sp) },
                        colors = SuggestionChipDefaults.suggestionChipColors(
                            containerColor = PhysisSurface,
                            labelColor = PhysisTextDim
                        ),
                        border = BorderStroke(1.dp, PhysisOutline)
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = onInputChange,
                modifier = Modifier.weight(1f),
                placeholder = {
                    Text(
                        when (viewState.zoom) {
                            ZoomLevel.OVERVIEW -> "Ask, connect, transform… ($nodeCount entities)"
                            ZoomLevel.ENTITY   -> "Ask about this entity…"
                            ZoomLevel.EVIDENCE -> "Query this evidence…"
                        },
                        color = PhysisOutline,
                        fontSize = 13.sp
                    )
                },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = PhysisText,
                    unfocusedTextColor = PhysisText,
                    cursorColor = PhysisViolet,
                    focusedBorderColor = PhysisViolet,
                    unfocusedBorderColor = PhysisOutline,
                    focusedContainerColor = PhysisSurface,
                    unfocusedContainerColor = PhysisSurface,
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSubmit() }),
                maxLines = 4
            )
            val context = LocalContext.current
            val voiceLauncher = rememberLauncherForActivityResult(
                androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
            ) { result ->
                val spoken = result.data?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)
                val text = spoken?.firstOrNull()
                if (!text.isNullOrBlank()) onInputChange(text)
            }
            val permLauncher = rememberLauncherForActivityResult(
                androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
            ) { granted ->
                if (granted) voiceLauncher.launch(android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
    putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
    putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT, "Speak…")
})
            }
            IconButton(onClick = {
                if (androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    voiceLauncher.launch(android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
    putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
    putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT, "Speak…")
})
                } else {
                    permLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                }
            }) {
                Icon(Icons.Default.Mic, contentDescription = "Voice input", tint = PhysisTextDim)
            }

            FilledIconButton(
                onClick = onSubmit,
                enabled = input.isNotBlank(),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = PhysisViolet,
                    disabledContainerColor = PhysisOutline
                )
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = "Studio")
            }
        }
    }
}

// ── Empty state ───────────────────────────────────────────────────────────────

@Composable
private fun FieldEmptyState() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(Icons.Default.Hub, contentDescription = "Field", tint = PhysisOutline, modifier = Modifier.size(56.dp))
            Text("The Field is empty", color = PhysisTextDim, fontSize = 16.sp)
            Text(
                "Observe something to begin building your world model.",
                color = PhysisOutline,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 32.dp)
            )
        }
    }
}

// ── Data models ───────────────────────────────────────────────────────────────

data class FieldNode(
    val id: String,
    val label: String,
    val kind: String,
    val source: String,
    val epistemic: EpistemicState,
    val timestamp: Long,
    val isLocal: Boolean,
    val score: Double? = null
)

/**
 * Physis must never confuse what happened, what it believes happened,
 * and what might happen.
 */
enum class EpistemicState {
    OBSERVED,       // directly witnessed / recorded
    REPRESENTED,    // structured interpretation — may include hypotheses
    POSSIBLE;       // simulated / forked / projected

    val label: String get() = when (this) {
        OBSERVED    -> "Observed"
        REPRESENTED -> "Represented"
        POSSIBLE    -> "Possible"
    }

    val color: Color get() = when (this) {
        OBSERVED    -> PhysisSuccess
        REPRESENTED -> PhysisViolet
        POSSIBLE    -> PhysisGold
    }
}
