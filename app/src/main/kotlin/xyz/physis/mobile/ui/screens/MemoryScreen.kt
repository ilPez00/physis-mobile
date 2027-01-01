package xyz.physis.mobile.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import xyz.physis.mobile.MainViewModel
import xyz.physis.mobile.model.ContextAction
import xyz.physis.mobile.model.Observation
import xyz.physis.mobile.ui.components.PhysisContextMenu
import xyz.physis.mobile.ui.theme.*

@Composable
fun MemoryScreen(vm: MainViewModel) {
    var newObservation by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    val observations by vm.observations.collectAsState(initial = emptyList())
    val isSaving by vm.isSaving.collectAsState()
    var contextMenuObs by remember { mutableStateOf<Observation?>(null) }

    val displayList = remember(observations, searchQuery) {
        if (searchQuery.isBlank()) observations
        else observations.filter { it.content.contains(searchQuery, ignoreCase = true) }
    }

    Box(modifier = Modifier.fillMaxSize()) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(PhysisNearBlack)
                .statusBarsPadding()
        ) {
            // ── Header ─────────────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Memory",
                    color = PhysisGold,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )
                IconButton(onClick = { vm.shareExport() }) {
                    Icon(Icons.Default.FileUpload, contentDescription = "Export", tint = PhysisTextDim)
                }
            }

            // ── Search ─────────────────────────────────────────────────────
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                placeholder = { Text("Search observations…", color = PhysisTextDim) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = PhysisTextDim) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, null, tint = PhysisTextDim)
                        }
                    }
                },
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = PhysisText,
                    unfocusedTextColor = PhysisText,
                    cursorColor = PhysisViolet,
                    focusedBorderColor = PhysisViolet,
                    unfocusedBorderColor = PhysisOutline,
                    focusedContainerColor = PhysisSurface,
                    unfocusedContainerColor = PhysisSurface,
                ),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            // ── New observation input ──────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newObservation,
                    onValueChange = { newObservation = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Capture an observation…", color = PhysisTextDim) },
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = PhysisText,
                        unfocusedTextColor = PhysisText,
                        cursorColor = PhysisViolet,
                        focusedBorderColor = PhysisGold,
                        unfocusedBorderColor = PhysisOutline,
                        focusedContainerColor = PhysisSurface,
                        unfocusedContainerColor = PhysisSurface,
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        if (newObservation.isNotBlank()) {
                            vm.saveObservation(newObservation)
                            newObservation = ""
                        }
                    }),
                    maxLines = 3
                )
                FilledIconButton(
                    onClick = {
                        if (newObservation.isNotBlank()) {
                            vm.saveObservation(newObservation)
                            newObservation = ""
                        }
                    },
                    enabled = newObservation.isNotBlank() && !isSaving,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = PhysisGold,
                        contentColor = PhysisNearBlack
                    )
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = PhysisNearBlack,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Default.Add, contentDescription = "Save")
                    }
                }
            }

            HorizontalDivider(
                color = PhysisOutline,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )

            // ── Timeline header ────────────────────────────────────────────
            Row(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (searchQuery.isBlank()) "Evidence timeline" else "Results (${displayList.size})",
                    color = PhysisTextDim,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.sp
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "${observations.size} local",
                    color = PhysisOutline,
                    fontSize = 11.sp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // ── Timeline list ──────────────────────────────────────────────
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                when {
                    displayList.isEmpty() && observations.isEmpty() -> item {
                        EmptyState(
                            icon = Icons.Default.History,
                            title = "No observations recorded",
                            subtitle = "Your evidence timeline will appear here"
                        )
                    }
                    displayList.isEmpty() -> item {
                        EmptyState(
                            icon = Icons.Default.SearchOff,
                            title = "No matches",
                            subtitle = "Try a different search term"
                        )
                    }
                    else -> items(displayList, key = { it.id }) { obs ->
                        MemoryCard(
                            obs = obs,
                            onLongPress = { contextMenuObs = obs },
                            onDelete = { vm.deleteObservation(obs) }
                        )
                    }
                }
            }
        } // end Column

        // ── Context menu ──────────────────────────────────────────────────
        contextMenuObs?.let { obs ->
            PhysisContextMenu(
                visible = true,
                objectLabel = obs.content.take(60),
                objectKind = obs.kind,
                onAction = { action ->
                    when (action) {
                        is ContextAction.Delete   -> { vm.deleteObservation(obs); contextMenuObs = null }
                        is ContextAction.Share    -> { vm.shareText(obs.content); contextMenuObs = null }
                        is ContextAction.CopyText -> { vm.copyToClipboard(obs.content); contextMenuObs = null }
                        else -> contextMenuObs = null
                    }
                },
                onDismiss = { contextMenuObs = null }
            )
        }

    } // end Box
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MemoryCard(obs: Observation, onLongPress: () -> Unit = {}, onDelete: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onLongClick = onLongPress,
                onClick = { expanded = !expanded }
            ),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = PhysisSurface)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(if (expanded) 60.dp else 40.dp)
                    .background(
                        color = when (obs.kind) {
                            "goal"       -> PhysisGold
                            "hypothesis" -> PhysisViolet
                            "note"       -> PhysisSuccess
                            else         -> PhysisTextDim
                        },
                        shape = RoundedCornerShape(2.dp)
                    )
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = obs.content,
                    color = PhysisText,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    maxLines = if (expanded) Int.MAX_VALUE else 2
                )
                if (expanded) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(formatTimestamp(obs.timestamp), color = PhysisTextDim, fontSize = 11.sp)
                        Text("·", color = PhysisOutline, fontSize = 11.sp)
                        Text(obs.source, color = PhysisTextDim, fontSize = 11.sp)
                        Text("·", color = PhysisOutline, fontSize = 11.sp)
                        Text(obs.kind, color = PhysisVioletDim, fontSize = 11.sp)
                        if (obs.synced) {
                            Text("·", color = PhysisOutline, fontSize = 11.sp)
                            Text("synced", color = PhysisSuccess, fontSize = 11.sp)
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(formatTimestamp(obs.timestamp), color = PhysisTextDim, fontSize = 11.sp)
                }
            }
            if (expanded) {
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Default.DeleteOutline,
                        contentDescription = "Delete",
                        tint = PhysisError,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
