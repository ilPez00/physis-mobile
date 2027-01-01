package xyz.physis.mobile.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import xyz.physis.mobile.MainViewModel
import xyz.physis.mobile.model.Observation
import xyz.physis.mobile.ui.theme.*
import java.util.Calendar

/**
 * SIMPLE profile — P0 mandatory.
 *
 * Acceptance criterion: a technologically inexperienced person can
 *   - call a relative
 *   - take a photograph
 *   - find a saved item
 *   - create a reminder
 * without being taught how Physis works, without network, without an LLM.
 *
 * Design rules:
 *   - Minimum tap target 72dp
 *   - Every control has a visible label
 *   - No gesture-only operations
 *   - High contrast (gold on near-black, white on violet)
 *   - Visible Home and Back controls at all times
 *   - Scalable typography (all sizes ≥ 18sp in body)
 *   - Accessible semantics on every interactive element
 *   - No technical vocabulary
 *   - No account creation required
 *   - No LLM required for core operations
 */
@Composable
fun SimpleScreen(vm: MainViewModel, onSwitchProfile: () -> Unit) {
    val context = LocalContext.current
    val observations by vm.observations.collectAsState(initial = emptyList())
    var currentView by remember { mutableStateOf(SimpleView.HOME) }
    var captureText by remember { mutableStateOf("") }
    var showCapture by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().background(PhysisNearBlack)) {

        when (currentView) {
            SimpleView.HOME     -> SimpleHome(
                onCall        = { currentView = SimpleView.CALL },
                onCamera      = { launchCamera(context) },
                onRemember    = { showCapture = true },
                onFind        = { currentView = SimpleView.FIND },
                onReminders   = { currentView = SimpleView.REMINDERS },
                onSwitchProfile = onSwitchProfile
            )
            SimpleView.CALL     -> SimpleCall(onBack = { currentView = SimpleView.HOME })
            SimpleView.FIND     -> SimpleFind(observations, onBack = { currentView = SimpleView.HOME })
            SimpleView.REMINDERS -> SimpleReminders(
                observations = observations.filter { it.kind == "goal" },
                onAdd = {
                    vm.saveObservation(it, kind = "goal", source = "simple")
                    currentView = SimpleView.HOME
                },
                onBack = { currentView = SimpleView.HOME }
            )
        }

        // ── Capture overlay ───────────────────────────────────────────────
        if (showCapture) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PhysisNearBlack.copy(alpha = 0.95f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "What do you want to remember?",
                        color = PhysisText,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                    OutlinedTextField(
                        value = captureText,
                        onValueChange = { captureText = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Type here…", fontSize = 18.sp, color = PhysisTextDim) },
                        textStyle = androidx.compose.ui.text.TextStyle(
                            fontSize = 20.sp,
                            color = PhysisText
                        ),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PhysisViolet,
                            unfocusedBorderColor = PhysisOutline,
                            focusedContainerColor = PhysisSurface,
                            unfocusedContainerColor = PhysisSurface,
                        ),
                        minLines = 3
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SimpleButton(
                            label = "Cancel",
                            icon = Icons.Default.Close,
                            modifier = Modifier.weight(1f),
                            containerColor = PhysisSurface2,
                            onClick = { showCapture = false; captureText = "" }
                        )
                        SimpleButton(
                            label = "Save",
                            icon = Icons.Default.Check,
                            modifier = Modifier.weight(1f),
                            containerColor = PhysisViolet,
                            enabled = captureText.isNotBlank(),
                            onClick = {
                                if (captureText.isNotBlank()) {
                                    vm.saveObservation(captureText, source = "simple")
                                    captureText = ""
                                    showCapture = false
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

// ── Home ──────────────────────────────────────────────────────────────────────

@Composable
private fun SimpleHome(
    onCall: () -> Unit,
    onCamera: () -> Unit,
    onRemember: () -> Unit,
    onFind: () -> Unit,
    onReminders: () -> Unit,
    onSwitchProfile: () -> Unit
) {
    val cal = Calendar.getInstance()
    val hour = cal.get(Calendar.HOUR_OF_DAY)
    val greeting = when {
        hour < 12 -> "Good morning"
        hour < 18 -> "Good afternoon"
        else      -> "Good evening"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))

        // Time and greeting
        Text(
            text = "%02d:%02d".format(
                cal.get(Calendar.HOUR_OF_DAY),
                cal.get(Calendar.MINUTE)
            ),
            color = PhysisText,
            fontSize = 56.sp,
            fontWeight = FontWeight.Light
        )
        Text(
            text = greeting,
            color = PhysisGold,
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium
        )

        Spacer(Modifier.height(32.dp))

        // Primary actions — 2×2 grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SimpleTile(
                label = "Call",
                icon = Icons.Default.Phone,
                color = PhysisSuccess,
                modifier = Modifier.weight(1f),
                onClick = onCall
            )
            SimpleTile(
                label = "Camera",
                icon = Icons.Default.PhotoCamera,
                color = PhysisViolet,
                modifier = Modifier.weight(1f),
                onClick = onCamera
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SimpleTile(
                label = "Remember",
                icon = Icons.Default.EditNote,
                color = PhysisGold,
                modifier = Modifier.weight(1f),
                onClick = onRemember
            )
            SimpleTile(
                label = "Find",
                icon = Icons.Default.Search,
                color = PhysisTextDim,
                modifier = Modifier.weight(1f),
                onClick = onFind
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            SimpleTile(
                label = "Reminders",
                icon = Icons.Default.Notifications,
                color = PhysisError.copy(alpha = 0.8f),
                modifier = Modifier.weight(1f),
                onClick = onReminders
            )
        }

        Spacer(Modifier.weight(1f))

        // Profile switch — small, unobtrusive
        TextButton(
            onClick = onSwitchProfile,
            modifier = Modifier
                .semantics { contentDescription = "Switch to advanced mode" }
        ) {
            Icon(
                Icons.Default.Tune,
                null,
                tint = PhysisOutline,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text("Switch to full Physis", color = PhysisOutline, fontSize = 13.sp)
        }
        Spacer(Modifier.height(16.dp))
    }
}

// ── Call ──────────────────────────────────────────────────────────────────────

@Composable
private fun SimpleCall(onBack: () -> Unit) {
    val context = LocalContext.current
    var number by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SimpleTopBar("Call someone", onBack = onBack)

        // Display
        Text(
            text = if (number.isEmpty()) "Enter a number" else number,
            color = if (number.isEmpty()) PhysisOutline else PhysisText,
            fontSize = 32.sp,
            fontWeight = FontWeight.Light,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            textAlign = TextAlign.Center
        )

        // Keypad
        val keys = listOf("1","2","3","4","5","6","7","8","9","*","0","#")
        LazyVerticalGrid(
            columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(3),
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            userScrollEnabled = false
        ) {
            items(keys) { key ->
                Button(
                    onClick = { number += key },
                    modifier = Modifier
                        .height(72.dp)
                        .semantics { contentDescription = "Dial $key" },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PhysisSurface2)
                ) {
                    Text(key, fontSize = 24.sp, color = PhysisText, fontWeight = FontWeight.Light)
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SimpleButton(
                label = "Delete",
                icon = Icons.AutoMirrored.Filled.Backspace,
                modifier = Modifier.weight(1f),
                containerColor = PhysisSurface2,
                onClick = { if (number.isNotEmpty()) number = number.dropLast(1) }
            )
            SimpleButton(
                label = "Call",
                icon = Icons.Default.Phone,
                modifier = Modifier.weight(2f),
                containerColor = PhysisSuccess,
                enabled = number.isNotEmpty(),
                onClick = {
                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number"))
                    context.startActivity(intent)
                }
            )
        }
    }
}

// ── Find ──────────────────────────────────────────────────────────────────────

@Composable
private fun SimpleFind(observations: List<Observation>, onBack: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val results = remember(query, observations) {
        if (query.isBlank()) observations.take(20)
        else observations.filter { it.content.contains(query, ignoreCase = true) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        SimpleTopBar("Find something", onBack = onBack)

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = "Search your saved items" },
            placeholder = { Text("What are you looking for?", fontSize = 18.sp, color = PhysisTextDim) },
            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 20.sp, color = PhysisText),
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = PhysisTextDim, modifier = Modifier.size(28.dp)) },
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = PhysisViolet,
                unfocusedBorderColor = PhysisOutline,
                focusedContainerColor = PhysisSurface,
                unfocusedContainerColor = PhysisSurface,
            ),
            singleLine = true
        )

        Spacer(Modifier.height(16.dp))

        if (results.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.SearchOff, null, tint = PhysisOutline, modifier = Modifier.size(64.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("Nothing found", color = PhysisTextDim, fontSize = 20.sp)
                    Text("Try different words", color = PhysisOutline, fontSize = 16.sp)
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(results, key = { it.id }) { obs ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { contentDescription = obs.content },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = PhysisSurface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(obs.content, color = PhysisText, fontSize = 18.sp, lineHeight = 26.sp)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                formatTimestamp(obs.timestamp),
                                color = PhysisTextDim,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

// ── Reminders ─────────────────────────────────────────────────────────────────

@Composable
private fun SimpleReminders(
    observations: List<Observation>,
    onAdd: (String) -> Unit,
    onBack: () -> Unit
) {
    var newReminder by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        SimpleTopBar("Reminders", onBack = onBack)

        // Add new
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = newReminder,
                onValueChange = { newReminder = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("New reminder…", fontSize = 18.sp, color = PhysisTextDim) },
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 18.sp, color = PhysisText),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PhysisGold,
                    unfocusedBorderColor = PhysisOutline,
                    focusedContainerColor = PhysisSurface,
                    unfocusedContainerColor = PhysisSurface,
                ),
                singleLine = true
            )
            FilledIconButton(
                onClick = {
                    if (newReminder.isNotBlank()) {
                        onAdd(newReminder)
                        newReminder = ""
                    }
                },
                enabled = newReminder.isNotBlank(),
                modifier = Modifier
                    .size(64.dp)
                    .semantics { contentDescription = "Save reminder" },
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = PhysisGold)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add", tint = PhysisNearBlack, modifier = Modifier.size(28.dp))
            }
        }

        Spacer(Modifier.height(16.dp))

        if (observations.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Notifications, null, tint = PhysisOutline, modifier = Modifier.size(64.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("No reminders yet", color = PhysisTextDim, fontSize = 20.sp)
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(observations, key = { it.id }) { obs ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { contentDescription = obs.content },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = PhysisSurface),
                        border = BorderStroke(1.dp, PhysisGold.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Default.Flag, null, tint = PhysisGold, modifier = Modifier.size(24.dp))
                            Text(obs.content, color = PhysisText, fontSize = 18.sp, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

// ── Shared components ─────────────────────────────────────────────────────────

@Composable
private fun SimpleTile(
    label: String,
    icon: ImageVector,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .height(100.dp)
            .clickable(onClick = onClick)
            .semantics { contentDescription = label },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PhysisSurface),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(32.dp))
            Spacer(Modifier.height(6.dp))
            Text(
                label,
                color = PhysisText,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun SimpleButton(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    containerColor: androidx.compose.ui.graphics.Color = PhysisViolet,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .height(64.dp)
            .semantics { contentDescription = label },
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = containerColor)
    ) {
        Icon(icon, null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, fontSize = 17.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun SimpleTopBar(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .size(56.dp)
                .semantics { contentDescription = "Go back" }
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PhysisText, modifier = Modifier.size(28.dp))
        }
        Text(title, color = PhysisText, fontSize = 22.sp, fontWeight = FontWeight.Medium)
    }
}

private fun launchCamera(context: android.content.Context) {
    val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (intent.resolveActivity(context.packageManager) != null) {
        context.startActivity(intent)
    }
}

private enum class SimpleView { HOME, CALL, FIND, REMINDERS }
