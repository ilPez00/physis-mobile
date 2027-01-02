package xyz.physis.mobile.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import xyz.physis.mobile.MainViewModel
import xyz.physis.mobile.ui.theme.*

@Composable
fun SettingsScreen(vm: MainViewModel) {
    val physisEndpoint by vm.endpointFlow.collectAsState(initial = "")
    val physisToken by vm.tokenFlow.collectAsState(initial = "")
    val llmEndpoint by vm.llmEndpointFlow.collectAsState(initial = "")
    val llmKey by vm.llmKeyFlow.collectAsState(initial = "")
    val llmModel by vm.llmModelFlow.collectAsState(initial = "")

    var editEndpoint by remember(physisEndpoint) { mutableStateOf(physisEndpoint) }
    var editToken by remember(physisToken) { mutableStateOf(physisToken) }
    var editLlmEndpoint by remember(llmEndpoint) { mutableStateOf(llmEndpoint) }
    var editLlmKey by remember(llmKey) { mutableStateOf(llmKey) }
    var editLlmModel by remember(llmModel) { mutableStateOf(llmModel) }
    var showToken by remember { mutableStateOf(false) }
    var showLlmKey by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PhysisNearBlack)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "Settings",
            color = PhysisGold,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
        )

        // ── Profile switcher ──────────────────────────────────────────────
        SettingsSection(title = "Interface profile") {
            val profile by vm.uiProfile.collectAsState()
            xyz.physis.mobile.model.UiProfile.entries.forEach { p ->
                val selected = p == profile
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { vm.setUiProfile(p) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    RadioButton(
                        selected = selected,
                        onClick = { vm.setUiProfile(p) },
                        colors = RadioButtonDefaults.colors(selectedColor = PhysisViolet)
                    )
                    Column {
                        Text(p.label, color = if (selected) PhysisText else PhysisTextDim,
                            fontSize = 15.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
                        Text(p.description, color = PhysisOutline, fontSize = 12.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // ── Physis endpoint ────────────────────────────────────────────────
        SettingsSection(title = "On-device engine") {
            val engineVersion = xyz.physis.mobile.engine.PhysisEngine.version()
            val engineCount = xyz.physis.mobile.engine.PhysisEngine.nodeCount()
            Text("Rust engine: $engineVersion", color = PhysisTextDim, fontSize = 12.sp)
            Text("Nodes in on-device store: $engineCount", color = PhysisTextDim, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { vm.syncEngine() },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = PhysisViolet),
                border = BorderStroke(1.dp, PhysisOutline)
            ) {
                Text("Sync observations to engine", fontSize = 12.sp)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        SettingsSection(title = "Physis Engine") {
            SettingsField(
                label = "Endpoint URL",
                value = editEndpoint,
                onValueChange = { editEndpoint = it; saved = false },
                placeholder = "http://100.x.x.x:19876",
                hint = "Tailscale IP or VPS address of your physis-service"
            )
            SettingsField(
                label = "API Token",
                value = editToken,
                onValueChange = { editToken = it; saved = false },
                placeholder = "phys_…",
                isSecret = true,
                showSecret = showToken,
                onToggleSecret = { showToken = !showToken },
                hint = "Bearer token passed to --token when starting physis-service"
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // ── LLM provider ──────────────────────────────────────────────────
        SettingsSection(title = "Inference Provider") {
            SettingsField(
                label = "OpenAI-compatible endpoint",
                value = editLlmEndpoint,
                onValueChange = { editLlmEndpoint = it; saved = false },
                placeholder = "https://api.openai.com/v1",
                hint = "Used as fallback when physis /api/v1/chat is unavailable"
            )
            SettingsField(
                label = "API Key",
                value = editLlmKey,
                onValueChange = { editLlmKey = it; saved = false },
                placeholder = "sk-…",
                isSecret = true,
                showSecret = showLlmKey,
                onToggleSecret = { showLlmKey = !showLlmKey }
            )
            SettingsField(
                label = "Model",
                value = editLlmModel,
                onValueChange = { editLlmModel = it; saved = false },
                placeholder = "gpt-4o-mini"
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ── Save ───────────────────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    vm.saveSettings(
                        endpoint = editEndpoint,
                        token = editToken,
                        llmEndpoint = editLlmEndpoint,
                        llmKey = editLlmKey,
                        llmModel = editLlmModel
                    )
                    saved = true
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = PhysisViolet)
            ) {
                Text(if (saved) "✓ Saved" else "Save")
            }
            OutlinedButton(
                onClick = { vm.testConnection() },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = PhysisGold),
                border = BorderStroke(1.dp, PhysisOutline)
            ) {
                Text("Test connection")
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // ── Data ───────────────────────────────────────────────────────────
        SettingsSection(title = "Data") {
            OutlinedButton(
                onClick = { vm.deleteDemoData() },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = PhysisTextDim),
                border = BorderStroke(1.dp, PhysisOutline)
            ) {
                Text("Delete demo data")
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // ── Endpoints ─────────────────────────────────────────────────────
        SettingsSection(title = "Endpoints") {
            val endpointsJson by vm.endpointsFlow.collectAsState(initial = "[]")
            val endpoints = remember(endpointsJson) {
                try { com.google.gson.Gson().fromJson(endpointsJson, Array<xyz.physis.mobile.model.Endpoint>::class.java).toList() }
                catch (e: Exception) { emptyList() }
            }
            if (endpoints.isEmpty()) {
                Text("No endpoints configured. Using Physis Engine endpoint above.", color = PhysisTextDim, fontSize = 12.sp)
            } else {
                endpoints.forEach { ep ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(ep.name, color = PhysisText, fontSize = 13.sp)
                            Text(ep.url, color = PhysisTextDim, fontSize = 11.sp)
                        }
                        TextButton(onClick = { vm.testEndpoint(ep.url, ep.token) { ok, msg -> vm.emitFeedback(if (ok) "Endpoint ok: ${ep.name}" else "Endpoint failed: $msg") } }) {
                            Text("Test", fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // ── Accessibility ─────────────────────────────────────────────────
        SettingsSection(title = "Accessibility") {
            Text("Simple mode uses 72 dp touch targets and large text.", color = PhysisTextDim, fontSize = 12.sp)
            Text("Reduced motion is respected when enabled in system settings.", color = PhysisTextDim, fontSize = 12.sp)
            Text("TalkBack semantics are provided on Field nodes and buttons.", color = PhysisTextDim, fontSize = 12.sp)
        }

        Spacer(modifier = Modifier.height(24.dp))

        // ── Quick presets ──────────────────────────────────────────────────
        SettingsSection(title = "Quick presets") {
            listOf(
                "pansa (loopback)" to "http://127.0.0.1:19876",
                "pansa (Tailscale)" to "http://100.66.51.47:19876",
                "omo-ts (Tailscale)" to "http://100.116.39.57:19876",
            ).forEach { (label, url) ->
                TextButton(
                    onClick = { editEndpoint = url; saved = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = PhysisTextDim)
                ) {
                    Text(
                        text = "$label → $url",
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // ── About ──────────────────────────────────────────────────────────
        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            Text("Physis Mobile", color = PhysisTextDim, fontSize = 12.sp)
            Text("v0.1.0 · physis-next 1.11.6 · 31 December 2026", color = PhysisOutline, fontSize = 11.sp)
            Text("Apache 2.0 · xyz.physis.mobile", color = PhysisOutline, fontSize = 11.sp)
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
        Text(
            text = title.uppercase(),
            color = PhysisTextDim,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 2.sp,
            modifier = Modifier.padding(bottom = 8.dp, start = 4.dp)
        )
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = PhysisSurface)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "",
    isSecret: Boolean = false,
    showSecret: Boolean = false,
    onToggleSecret: (() -> Unit)? = null,
    hint: String? = null
) {
    Column {
        Text(label, color = PhysisTextDim, fontSize = 12.sp, modifier = Modifier.padding(bottom = 4.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(placeholder, color = PhysisOutline, fontSize = 13.sp) },
            visualTransformation = if (isSecret && !showSecret) PasswordVisualTransformation() else VisualTransformation.None,
            trailingIcon = if (isSecret && onToggleSecret != null) {
                {
                    IconButton(onClick = onToggleSecret) {
                        Icon(
                            if (showSecret) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = null,
                            tint = PhysisTextDim,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            } else null,
            shape = RoundedCornerShape(8.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = PhysisText,
                unfocusedTextColor = PhysisText,
                cursorColor = PhysisViolet,
                focusedBorderColor = PhysisViolet,
                unfocusedBorderColor = PhysisOutline,
                focusedContainerColor = PhysisSurface2,
                unfocusedContainerColor = PhysisSurface2,
            ),
            singleLine = isSecret || placeholder.startsWith("http")
        )
        hint?.let {
            Text(it, color = PhysisOutline, fontSize = 11.sp, modifier = Modifier.padding(top = 3.dp, start = 4.dp))
        }
    }
}
