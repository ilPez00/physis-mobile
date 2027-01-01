package xyz.physis.mobile.ui.components

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import xyz.physis.mobile.model.ContextAction
import xyz.physis.mobile.ui.theme.*

/**
 * Bottom-sheet context menu triggered by long-press on any entity.
 * Shows a consistent action palette whose visible items depend on [objectKind].
 */
@Composable
fun PhysisContextMenu(
    visible: Boolean,
    objectLabel: String,
    objectKind: String = "fact",
    onAction: (ContextAction) -> Unit,
    onDismiss: () -> Unit
) {
    if (!visible) return

    // Backdrop
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.5f))
            .clickable(onClick = onDismiss)
    )

    // Sheet
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PhysisSurface, RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                    .padding(bottom = 32.dp)
            ) {
                // Handle
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 10.dp)
                        .width(40.dp)
                        .height(4.dp)
                        .background(PhysisOutline, RoundedCornerShape(2.dp))
                )

                // Object label
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                    Text(
                        text = objectKind.uppercase(),
                        color = when (objectKind) {
                            "goal"       -> PhysisGold
                            "hypothesis" -> PhysisViolet
                            "note"       -> PhysisSuccess
                            else         -> PhysisTextDim
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 2.sp
                    )
                    Text(
                        text = objectLabel,
                        color = PhysisText,
                        fontSize = 15.sp,
                        maxLines = 2
                    )
                }

                HorizontalDivider(color = PhysisOutline)

                // Action rows
                val actions = buildContextActions(objectKind)
                actions.forEach { (label, icon, action, destructive) ->
                    ContextMenuRow(
                        label = label,
                        icon = icon,
                        destructive = destructive,
                        onClick = { onAction(action); onDismiss() }
                    )
                }
            }
        }
    }
}

@Composable
private fun ContextMenuRow(
    label: String,
    icon: ImageVector,
    destructive: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (destructive) PhysisError else PhysisTextDim,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            color = if (destructive) PhysisError else PhysisText,
            fontSize = 15.sp
        )
    }
}

private data class ContextActionDef(
    val label: String,
    val icon: ImageVector,
    val action: ContextAction,
    val destructive: Boolean = false
)

private fun buildContextActions(objectKind: String): List<ContextActionDef> = buildList {
    add(ContextActionDef("Inspect", Icons.Default.OpenInFull, ContextAction.Inspect))
    add(ContextActionDef("View evidence", Icons.Default.Verified, ContextAction.ViewEvidence))
    add(ContextActionDef("Relate to…", Icons.Default.AccountTree, ContextAction.Relate()))
    add(ContextActionDef("Carry", Icons.Default.CollectionsBookmark, ContextAction.Carry))
    add(ContextActionDef("Delegate to agent", Icons.Default.SmartToy, ContextAction.Delegate()))
    add(ContextActionDef("Pin", Icons.Default.PushPin, ContextAction.Pin))
    add(ContextActionDef("Make shortcut", Icons.Default.AddBox, ContextAction.MakeShortcut))
    add(ContextActionDef("Whats missing", Icons.AutoMirrored.Filled.HelpOutline, ContextAction.WhatsMissing))
    add(ContextActionDef("Whats missing", Icons.AutoMirrored.Filled.HelpOutline, ContextAction.WhatsMissing))
    add(ContextActionDef("Copy text", Icons.Default.ContentCopy, ContextAction.CopyText))
    add(ContextActionDef("Share", Icons.Default.Share, ContextAction.Share))
    if (objectKind == "hypothesis") {
        add(ContextActionDef("Fork world (simulate)", Icons.AutoMirrored.Filled.AltRoute, ContextAction.ForkWorld))
    }
    add(ContextActionDef("Delete", Icons.Default.DeleteOutline, ContextAction.Delete, destructive = true))
}
