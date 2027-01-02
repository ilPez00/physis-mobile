package xyz.physis.mobile.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import xyz.physis.mobile.model.VoiceCmd
import xyz.physis.mobile.model.VoiceRouter
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import xyz.physis.mobile.MainViewModel
import xyz.physis.mobile.Screen
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.lazy.grid.GridCells
import xyz.physis.mobile.engine.PhysisEngine
import xyz.physis.mobile.model.ConnectionStatus
import xyz.physis.mobile.model.UiProfile
import xyz.physis.mobile.ui.theme.*

@Composable
fun HomeScreen(vm: MainViewModel, open: (Screen) -> Unit) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val observations by vm.observations.collectAsState(initial = emptyList())
    val connectionStatus by vm.connectionStatus.collectAsState()
    val profile by vm.uiProfile.collectAsState()

    if (profile == UiProfile.SIMPLE) {
        SimpleHome(vm)
        return
    }
    if (profile == UiProfile.EVERYDAY) {
        EverydayHome(vm, open)
        return
    }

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
                    text = "PHYSIS",
                    color = PhysisGold,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 4.sp
                )
                Text(
                    text = currentTimeLabel(),
                    color = PhysisTextDim,
                    fontSize = 12.sp
                )
                var engineCount by remember { mutableStateOf(0L) }
                LaunchedEffect(Unit) {
                    vm.syncEngine()
                    kotlinx.coroutines.delay(300)
                    engineCount = xyz.physis.mobile.engine.PhysisEngine.nodeCount()
                }
                Text(
                    text = "Engine: ${xyz.physis.mobile.engine.PhysisEngine.version()} · $engineCount nodes",
                    color = PhysisVioletDim,
                    fontSize = 10.sp
                )
            }
            ConnectionIndicator(connectionStatus)
        }

        // ── Magic textbox ──────────────────────────────────────────────────
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            placeholder = {
                Text("Ask anything…", color = PhysisTextDim)
            },
            leadingIcon = {
                Icon(Icons.Default.Search, contentDescription = null, tint = PhysisViolet)
            },
            trailingIcon = {
                if (query.isNotBlank()) {
                    IconButton(onClick = {
                        vm.dispatchIntent(query)
                        query = ""
                    }) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = PhysisGold)
                    }
                }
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
            keyboardActions = KeyboardActions(onSend = {
                if (query.isNotBlank()) { vm.dispatchIntent(query); query = "" }
            }),
            singleLine = true
        )

        // ── Intent chips ───────────────────────────────────────────────────
        LazyRow(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val intents = listOf("Launch", "Observe", "Query", "Relate", "Delegate", "Automate")
            items(intents) { label ->
                FilterChip(
                    selected = false,
                    onClick = { query = "$label " },
                    label = { Text(label, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = PhysisSurface2,
                        labelColor = PhysisTextDim,
                        selectedContainerColor = PhysisVioletDim,
                        selectedLabelColor = PhysisText
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = false,
                        borderColor = PhysisOutline,
                        selectedBorderColor = PhysisViolet
                    )
                )
            }
        }

        HorizontalDivider(color = PhysisOutline, modifier = Modifier.padding(horizontal = 16.dp))

        // ── Recent observations ────────────────────────────────────────────
        Text(
            text = "Today",
            color = PhysisTextDim,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 2.sp,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (observations.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Default.Add,
                        title = "No observations yet",
                        subtitle = "Type anything above to capture your first thought"
                    )
                }
            } else {
                items(observations.take(20)) { obs ->
                    ObservationCard(
                        content = obs.content,
                        source = obs.source,
                        timestamp = obs.timestamp,
                        synced = obs.synced
                    )
                }
            }
        }
    }
}

@Composable
private fun ConnectionIndicator(status: ConnectionStatus) {
    val (color, label) = when (status) {
        is ConnectionStatus.Connected -> PhysisSuccess to "●"
        is ConnectionStatus.Connecting -> PhysisGold to "◌"
        is ConnectionStatus.Error -> PhysisError to "●"
        else -> PhysisTextDim to "○"
    }
    Text(text = label, color = color, fontSize = 16.sp)
}

@Composable
private fun ObservationCard(
    content: String,
    source: String,
    timestamp: Long,
    synced: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = PhysisSurface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = content,
                color = PhysisText,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = formatTimestamp(timestamp),
                    color = PhysisTextDim,
                    fontSize = 11.sp
                )
                Text(text = "·", color = PhysisOutline, fontSize = 11.sp)
                Text(
                    text = source,
                    color = PhysisTextDim,
                    fontSize = 11.sp
                )
                if (synced) {
                    Text(text = "·", color = PhysisOutline, fontSize = 11.sp)
                    Icon(
                        Icons.Default.Cloud,
                        contentDescription = "Synced",
                        tint = PhysisVioletDim,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyState(icon: ImageVector, title: String, subtitle: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = PhysisOutline,
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(text = title, color = PhysisTextDim, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = subtitle, color = PhysisOutline, fontSize = 13.sp)
    }
}

private fun currentTimeLabel(): String {
    val c = java.util.Calendar.getInstance()
    return "%02d:%02d · Verona".format(c.get(java.util.Calendar.HOUR_OF_DAY), c.get(java.util.Calendar.MINUTE))
}

fun formatTimestamp(ts: Long): String {
    val diff = System.currentTimeMillis() - ts
    return when {
        diff < 60_000      -> "just now"
        diff < 3_600_000   -> "${diff / 60_000}m ago"
        diff < 86_400_000  -> "%02d:%02d".format(
            java.util.Calendar.getInstance().also { it.timeInMillis = ts }.get(java.util.Calendar.HOUR_OF_DAY),
            java.util.Calendar.getInstance().also { it.timeInMillis = ts }.get(java.util.Calendar.MINUTE)
        )
        else               -> java.text.SimpleDateFormat("d MMM", java.util.Locale.getDefault()).format(java.util.Date(ts))
    }
}


// ── Simple Home (elderly-friendly) ────────────────────────────────────────────

@Composable
fun SimpleHome(vm: MainViewModel) {
    val context = LocalContext.current
    val time = remember { mutableStateOf("") }
    // update time every minute
    LaunchedEffect(Unit) {
        while (true) {
            time.value = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
            kotlinx.coroutines.delay(30_000)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PhysisNearBlack)
            .statusBarsPadding()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))
        Text(time.value, color = PhysisGold, fontSize = 72.sp, fontWeight = FontWeight.Light)
        Text(
            java.text.SimpleDateFormat("EEEE, d MMMM", java.util.Locale.getDefault()).format(java.util.Date()),
            color = PhysisTextDim, fontSize = 18.sp
        )
        Spacer(Modifier.height(32.dp))

        val buttons = listOf(
            Triple("Call", Icons.Default.Call, "tel:"),
            Triple("Messages", Icons.AutoMirrored.Filled.Message, "sms:"),
            Triple("Photos", Icons.Default.Photo, "content://media/external/images/media"),
            Triple("Family", Icons.Default.People, null),
            Triple("My day", Icons.Default.Today, null),
            Triple("Places", Icons.Default.Place, null),
        )

        // 2-column grid of large buttons
        for (row in buttons.chunked(2)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                row.forEach { (label, icon, _) ->
                    SimpleBigButton(
                        label = label,
                        icon = icon,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            when (label) {
                                "Call" -> {
                                    val i = Intent(Intent.ACTION_DIAL)
                                    context.startActivity(i)
                                }
                                "Messages" -> {
                                    val i = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_APP_MESSAGING) }
                                    context.startActivity(i)
                                }
                                "Photos" -> {
                                    val i = Intent(Intent.ACTION_VIEW).apply { type = "image/*" }
                                    context.startActivity(Intent.createChooser(i, "Photos"))
                                }
                                else -> {
                                    // no-op for now
                                }
                            }
                        }
                    )
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
        }

        Spacer(Modifier.weight(1f))

        // Universal textbox (voice-friendly)
        OutlinedTextField(
            value = "",
            onValueChange = {},
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Tell me what you need", color = PhysisOutline, fontSize = 18.sp) },
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = PhysisSurface,
                unfocusedContainerColor = PhysisSurface,
                focusedBorderColor = PhysisViolet,
                unfocusedBorderColor = PhysisOutline
            ),
            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 18.sp, color = PhysisText),
            singleLine = true
        )
        Spacer(Modifier.height(8.dp))
        Text("All apps", color = PhysisViolet, fontSize = 16.sp, modifier = Modifier.clickable { })
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SimpleBigButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(120.dp),
        shape = RoundedCornerShape(20.dp),
        colors = ButtonDefaults.buttonColors(containerColor = PhysisSurface, contentColor = PhysisText),
        border = BorderStroke(1.dp, PhysisOutline)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(icon, contentDescription = label, tint = PhysisViolet, modifier = Modifier.size(40.dp))
            Spacer(Modifier.height(8.dp))
            Text(label, fontSize = 18.sp, fontWeight = FontWeight.Medium)
        }
    }
}


// ── Everyday Home (modern launcher-ish) ───────────────────────────────────────

@Composable
fun EverydayHome(vm: MainViewModel, open: (Screen) -> Unit) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var speechDraft by remember { mutableStateOf<String?>(null) }
    var speechNotice by remember { mutableStateOf(false) }
    val byRoute = mapOf(
        "home" to Screen.Home, "field" to Screen.Field, "world" to Screen.World,
        "memory" to Screen.Memory, "agents" to Screen.Agents, "delta" to Screen.Delta,
        "lens" to Screen.Lens, "atlas" to Screen.Atlas, "studio" to Screen.Studio,
        "inbox" to Screen.Inbox, "settings" to Screen.Settings,
    )
    val modeScreen = mapOf(
        "scholar" to Screen.Lens, "study" to Screen.Lens, "secretary" to Screen.Inbox,
        "companion" to Screen.Memory, "walk" to Screen.Atlas, "work" to Screen.Field,
        "train" to Screen.Memory, "lift" to Screen.Memory, "talk" to Screen.Inbox,
        "notes" to Screen.Inbox, "scout" to Screen.Field, "recon" to Screen.Field,
    )
    val voiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            speechDraft = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()?.takeIf { it.isNotBlank() }
        }
    }
    fun launchVoice() {
        try {
            voiceLauncher.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak a note or navigation command")
            })
        } catch (_: android.content.ActivityNotFoundException) {
            android.widget.Toast.makeText(context, "Speech recognition unavailable. Type instead.", android.widget.Toast.LENGTH_LONG).show()
        }
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) launchVoice() else android.widget.Toast.makeText(context, "Microphone permission denied", android.widget.Toast.LENGTH_SHORT).show()
    }
    fun startVoice() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            launchVoice()
        } else {
            permLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
    val pm = context.packageManager
    val apps = remember {
        val intent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
        pm.queryIntentActivities(intent, 0)
            .map { it.activityInfo }
            .distinctBy { it.packageName }
            .sortedBy { it.loadLabel(pm).toString() }
    }
    val filtered = remember(query, apps) {
        if (query.isBlank()) apps else apps.filter { it.loadLabel(pm).toString().contains(query, ignoreCase = true) }
    }

    if (speechNotice) AlertDialog(
        onDismissRequest = { speechNotice = false },
        title = { Text("Use device speech recognition?") },
        text = { Text("Offline recognition is requested. Your speech provider may still use the network. Review the transcript before saving.") },
        confirmButton = { TextButton(onClick = { speechNotice = false; startVoice() }) { Text("Speak") } },
        dismissButton = { TextButton(onClick = { speechNotice = false }) { Text("Cancel") } }
    )
    speechDraft?.let { text ->
        val cmd = VoiceRouter.route(text)
        val destination = when (cmd) {
            is VoiceCmd.Open -> byRoute[cmd.route]
            is VoiceCmd.SwitchMode -> modeScreen[cmd.mode]
            else -> null
        }
        AlertDialog(
            onDismissRequest = { speechDraft = null },
            title = { Text("Review transcript") },
            text = { OutlinedTextField(text, { speechDraft = it }, maxLines = 5) },
            confirmButton = {
                TextButton(enabled = text.isNotBlank(), onClick = {
                    speechDraft = null
                    when {
                        destination != null -> open(destination)
                        cmd is VoiceCmd.Launch -> query = cmd.app
                        else -> { vm.captureLocal(text, "voice"); open(Screen.Inbox) }
                    }
                }) {
                    Text(when {
                        destination != null -> "Open ${destination.label}"
                        cmd is VoiceCmd.Launch -> "Find app"
                        else -> "Save to local inbox"
                    })
                }
            },
            dismissButton = { TextButton(onClick = { speechDraft = null }) { Text("Discard") } }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PhysisNearBlack)
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        // Search
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Find or do anything", color = PhysisOutline, fontSize = 14.sp) },
            shape = RoundedCornerShape(16.dp),
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = PhysisTextDim) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = PhysisSurface,
                unfocusedContainerColor = PhysisSurface,
                focusedBorderColor = PhysisViolet,
                unfocusedBorderColor = PhysisOutline,
                focusedTextColor = PhysisText,
                unfocusedTextColor = PhysisText
            ),
            singleLine = true
        )
        Spacer(Modifier.height(12.dp))

        xyz.physis.mobile.ui.components.HudRibbon(query.isNotBlank(), save = {
            vm.captureLocal(query, "type")
            query = ""
            open(Screen.Inbox)
        }, open = open, onVoice = { speechNotice = true })

        // Intention stack card
        val intentions by vm.intentions.collectAsState()
        if (intentions.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = PhysisSurface2),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text("Continue where you were", color = PhysisGold, fontSize = 12.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                    intentions.take(3).forEach { i ->
                        TextButton(onClick = { vm.resumeIntention(i.id) }) {
                            Text(i.title, color = PhysisText, fontSize = 13.sp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        // Context card
        val obs by vm.observations.collectAsState(initial = emptyList())
        if (obs.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = PhysisSurface),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Lightbulb, contentDescription = "Insight", tint = PhysisGold, modifier = Modifier.size(20.dp))
                    Text(obs.first().content.take(60), color = PhysisText, fontSize = 13.sp, maxLines = 2)
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        // App grid
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(filtered) { info ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable {
                            val launch = pm.getLaunchIntentForPackage(info.packageName)
                            if (launch != null) context.startActivity(launch)
                        }
                        .padding(4.dp)
                ) {
                    Image(
                        bitmap = info.loadIcon(pm).toBitmap().asImageBitmap(),
                        contentDescription = info.loadLabel(pm).toString(),
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        info.loadLabel(pm).toString(),
                        color = PhysisTextDim,
                        fontSize = 10.sp,
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
