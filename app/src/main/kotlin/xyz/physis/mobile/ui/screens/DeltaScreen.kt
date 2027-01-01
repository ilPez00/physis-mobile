package xyz.physis.mobile.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import xyz.physis.mobile.MainViewModel
import xyz.physis.mobile.model.Observation
import xyz.physis.mobile.ui.theme.*

/**
 * Delta screen — P1.
 *
 * Answers: what happened since I last checked?
 * What became possible / blocked? What requires attention?
 * What have my agents done? Which commitments are unresolved?
 *
 * v0.2: local delta computed from observation timestamps + agent messages.
 * v0.3: semantic delta from physis-service /api/v1/coherence/snapshot diff.
 */
@Composable
fun DeltaScreen(vm: MainViewModel) {
    val observations by vm.observations.collectAsState(initial = emptyList())
    val conversations by vm.conversations.collectAsState(initial = emptyList())
    val connectionStatus by vm.connectionStatus.collectAsState()

    val lastChecked by vm.deltaLastChecked.collectAsState()
    val newSinceCheck = remember(observations, lastChecked) {
        observations.filter { it.timestamp > lastChecked }
    }
    val goals = remember(observations) {
        observations.filter { it.kind == "goal" }
    }
    val hypotheses = remember(observations) {
        observations.filter { it.kind == "hypothesis" }
    }

    LaunchedEffect(Unit) { vm.markDeltaChecked() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PhysisNearBlack)
            .statusBarsPadding()
    ) {
        // ── Header ─────────────────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "Delta",
                    color = PhysisGold,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )
                Text(
                    "Since last check · ${formatRelativeTime(lastChecked)}",
                    color = PhysisTextDim,
                    fontSize = 11.sp
                )
            }
            IconButton(onClick = { vm.markDeltaChecked() }) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = PhysisTextDim)
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ── New observations ──────────────────────────────────────────
            item {
                DeltaSection(
                    title = "New observations",
                    count = newSinceCheck.size,
                    icon = Icons.Default.FiberNew,
                    color = PhysisViolet
                ) {
                    if (newSinceCheck.isEmpty()) {
                        Text("Nothing new since last check", color = PhysisOutline, fontSize = 13.sp,
                            modifier = Modifier.padding(top = 4.dp))
                    } else {
                        newSinceCheck.take(5).forEach { obs ->
                            DeltaRow(
                                content = obs.content,
                                meta = "${obs.kind} · ${formatTimestamp(obs.timestamp)}",
                                accentColor = PhysisViolet
                            )
                        }
                        if (newSinceCheck.size > 5) {
                            Text(
                                "+${newSinceCheck.size - 5} more",
                                color = PhysisTextDim,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(top = 4.dp, start = 8.dp)
                            )
                        }
                    }
                }
            }

            // ── Open goals ────────────────────────────────────────────────
            item {
                DeltaSection(
                    title = "Open goals",
                    count = goals.size,
                    icon = Icons.Default.Flag,
                    color = PhysisGold
                ) {
                    if (goals.isEmpty()) {
                        Text("No goals recorded", color = PhysisOutline, fontSize = 13.sp,
                            modifier = Modifier.padding(top = 4.dp))
                    } else {
                        goals.take(5).forEach { g ->
                            DeltaRow(
                                content = g.content,
                                meta = "goal · ${formatTimestamp(g.timestamp)}",
                                accentColor = PhysisGold
                            )
                        }
                    }
                }
            }

            // ── Hypotheses needing verification ───────────────────────────
            item {
                DeltaSection(
                    title = "Unverified hypotheses",
                    count = hypotheses.size,
                    icon = Icons.Default.QuestionMark,
                    color = PhysisTextDim
                ) {
                    if (hypotheses.isEmpty()) {
                        Text("No unverified hypotheses", color = PhysisOutline, fontSize = 13.sp,
                            modifier = Modifier.padding(top = 4.dp))
                    } else {
                        hypotheses.take(3).forEach { h ->
                            DeltaRow(
                                content = h.content,
                                meta = "hypothesis · ${formatTimestamp(h.timestamp)}",
                                accentColor = PhysisTextDim
                            )
                        }
                    }
                }
            }

            // ── Agent activity ────────────────────────────────────────────
            item {
                DeltaSection(
                    title = "Agent sessions",
                    count = conversations.size,
                    icon = Icons.Default.SmartToy,
                    color = PhysisSuccess
                ) {
                    if (conversations.isEmpty()) {
                        Text("No active sessions", color = PhysisOutline, fontSize = 13.sp,
                            modifier = Modifier.padding(top = 4.dp))
                    } else {
                        conversations.take(3).forEach { conv ->
                            DeltaRow(
                                content = conv.title,
                                meta = "${conv.agentName} · ${formatTimestamp(conv.updatedAt)}",
                                accentColor = PhysisSuccess
                            )
                        }
                    }
                }
            }

            // ── Connection delta ──────────────────────────────────────────
            item {
                DeltaSection(
                    title = "Infrastructure",
                    count = null,
                    icon = Icons.Default.Cloud,
                    color = when {
                        connectionStatus is xyz.physis.mobile.model.ConnectionStatus.Connected -> PhysisSuccess
                        connectionStatus is xyz.physis.mobile.model.ConnectionStatus.Error -> PhysisError
                        else -> PhysisTextDim
                    }
                ) {
                    val (statusText, statusColor) = when (val s = connectionStatus) {
                        is xyz.physis.mobile.model.ConnectionStatus.Connected ->
                            "Connected · physis-service ${s.version ?: ""}" to PhysisSuccess
                        is xyz.physis.mobile.model.ConnectionStatus.Error ->
                            "Unreachable · ${s.message}" to PhysisError
                        is xyz.physis.mobile.model.ConnectionStatus.Connecting ->
                            "Connecting…" to PhysisGold
                        else -> "Unknown" to PhysisTextDim
                    }
                    Text(statusText, color = statusColor, fontSize = 13.sp,
                        modifier = Modifier.padding(top = 4.dp))
                }
            }

            // ── Summary stats ─────────────────────────────────────────────
            item {
                Spacer(Modifier.height(4.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = PhysisSurface),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatBlock("Observations", observations.size.toString(), PhysisViolet)
                        StatBlock("Goals", goals.size.toString(), PhysisGold)
                        StatBlock("Sessions", conversations.size.toString(), PhysisSuccess)
                        StatBlock("Synced",
                            observations.count { it.synced }.toString(),
                            PhysisTextDim)
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun DeltaSection(
    title: String,
    count: Int?,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: androidx.compose.ui.graphics.Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            Icon(icon, null, tint = color, modifier = Modifier.size(16.dp))
            Text(
                title.uppercase(),
                color = PhysisTextDim,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 2.sp
            )
            count?.let {
                Box(
                    modifier = Modifier
                        .background(color.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                ) {
                    Text(it.toString(), color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(PhysisSurface, RoundedCornerShape(10.dp))
                .padding(12.dp),
            content = content
        )
    }
}

@Composable
private fun DeltaRow(content: String, meta: String, accentColor: androidx.compose.ui.graphics.Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 5.dp)
                .size(6.dp)
                .background(accentColor, RoundedCornerShape(3.dp))
        )
        Column {
            Text(content, color = PhysisText, fontSize = 13.sp, maxLines = 2, lineHeight = 18.sp)
            Text(meta, color = PhysisTextDim, fontSize = 11.sp)
        }
    }
}

@Composable
private fun StatBlock(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = color, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(label, color = PhysisTextDim, fontSize = 11.sp)
    }
}

private fun formatRelativeTime(ts: Long): String {
    if (ts == 0L) return "never"
    val diff = System.currentTimeMillis() - ts
    return when {
        diff < 60_000     -> "just now"
        diff < 3_600_000  -> "${diff / 60_000}m ago"
        diff < 86_400_000 -> "${diff / 3_600_000}h ago"
        else              -> "${diff / 86_400_000}d ago"
    }
}
