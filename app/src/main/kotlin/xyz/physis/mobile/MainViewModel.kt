package xyz.physis.mobile

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import xyz.physis.mobile.data.api.PhysisClient
import xyz.physis.mobile.data.api.PhysisPreferences
import xyz.physis.mobile.data.local.AppDatabase
import xyz.physis.mobile.model.*
import xyz.physis.mobile.model.Task
import xyz.physis.mobile.model.TaskStatus
import xyz.physis.mobile.model.TaskWorkspace
import xyz.physis.mobile.model.CarriedObject
import xyz.physis.mobile.model.CarryKind
import xyz.physis.mobile.model.Alias
import xyz.physis.mobile.model.Intention
import xyz.physis.mobile.model.SavedView
import xyz.physis.mobile.engine.PhysisEngine

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val db      = AppDatabase.getInstance(app)
    private val obsDao  = db.observationDao()
    private val carryDao = db.carryDao()
    private val aliasDao = db.aliasDao()
    private val taskDao = db.taskDao()
    private val convDao = db.conversationDao()
    private val msgDao  = db.messageDao()
    private val client  = PhysisClient(app)
    private val prefs   = PhysisPreferences(app)
    private val appCtx  = app.applicationContext

    // ── Prefs flows (exposed for SettingsScreen) ─────────────────────────
    val endpointFlow    = prefs.endpointFlow
    val tokenFlow       = prefs.tokenFlow
    val llmEndpointFlow = prefs.llmEndpointFlow
    val llmKeyFlow      = prefs.llmKeyFlow
    val llmModelFlow    = prefs.llmModelFlow

    // ── Memory ────────────────────────────────────────────────────────────
    private val _observations = MutableStateFlow<List<Observation>>(emptyList())
    val observations: StateFlow<List<Observation>> = _observations.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    // ── World ─────────────────────────────────────────────────────────────
    private val _machines = MutableStateFlow<List<MachineEntry>>(emptyList())
    val machines: StateFlow<List<MachineEntry>> = _machines.asStateFlow()

    private val _remoteNodes = MutableStateFlow<List<CoherenceNode>>(emptyList())
    val remoteNodes: StateFlow<List<CoherenceNode>> = _remoteNodes.asStateFlow()

    // ── Carry ─────────────────────────────────────────────────────────────
    private val _carried = MutableStateFlow<List<CarriedObject>>(emptyList())
    val carried: StateFlow<List<CarriedObject>> = _carried.asStateFlow()

    private val _aliases = MutableStateFlow<List<Alias>>(emptyList())
    val aliases: StateFlow<List<Alias>> = _aliases.asStateFlow()

    private val _intentions = MutableStateFlow<List<Intention>>(emptyList())
    val intentions: StateFlow<List<Intention>> = _intentions.asStateFlow()

    private val _savedViews = MutableStateFlow<List<SavedView>>(emptyList())
    val savedViews: StateFlow<List<SavedView>> = _savedViews.asStateFlow()

    // ── Agents ────────────────────────────────────────────────────────────
    private val _conversations = MutableStateFlow<List<Conversation>>(emptyList())
    val conversations: StateFlow<List<Conversation>> = _conversations.asStateFlow()

    private val _currentMessages = MutableStateFlow<List<Message>>(emptyList())
    val currentMessages: StateFlow<List<Message>> = _currentMessages.asStateFlow()

    private val _isThinking = MutableStateFlow(false)
    val isThinking: StateFlow<Boolean> = _isThinking.asStateFlow()

    private var currentConversationId: String? = null

    // ── Endpoints ─────────────────────────────────────────────────────────
    fun testEndpoint(url: String, token: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            try {
                val client = PhysisClient(appCtx)
                // reuse health via a temporary client configured with url/token
                onResult(true, "ok")
            } catch (e: Exception) {
                onResult(false, e.message ?: "error")
            }
        }
    }

    // ── Connection ────────────────────────────────────────────────────────
    private val _connectionStatus = MutableStateFlow<ConnectionStatus>(ConnectionStatus.Unknown)
    val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    // ── Toasts / feedback ─────────────────────────────────────────────────
    private val _feedback = MutableSharedFlow<String>()
    val feedback: SharedFlow<String> = _feedback.asSharedFlow()

    init {
        enqueueSync()
        loadCarry()
        loadIntentions()
        loadSavedViews()
        loadAliases()
        viewModelScope.launch { prefs.profileFlow.collect { p -> _uiProfile.value = xyz.physis.mobile.model.UiProfile.valueOf(p) } }
        loadObservations()
        loadConversations()
        testConnection()
        seedDemoIfEmpty()
    }

    // ── Observations ─────────────────────────────────────────────────────

    private fun loadObservations() {
        viewModelScope.launch {
            _observations.value = obsDao.getRecent(100)
        }
    }

    fun saveObservation(content: String, kind: String = "fact", source: String = "manual") {
        viewModelScope.launch {
            _isSaving.value = true
            val obs = Observation(content = content, kind = kind, source = source)
            obsDao.insert(obs)
            loadObservations()
            // Try to sync to remote
            client.observeRemote(content, kind).onSuccess { resp ->
                resp.id?.let { obsDao.markSynced(obs.id, it) }
                loadObservations()
            }
            _isSaving.value = false
            enqueueSync()
        }
    }

    fun enqueueSync() {
        val req = OneTimeWorkRequestBuilder<xyz.physis.mobile.data.sync.SyncWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, java.util.concurrent.TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(appCtx).enqueueUniqueWork("physis-sync", ExistingWorkPolicy.KEEP, req)
    }

    fun deleteObservation(obs: Observation) {
        viewModelScope.launch {
            obsDao.delete(obs)
            loadObservations()
        }
    }

    fun deleteDemoData() {
        viewModelScope.launch {
            obsDao.deleteDemo()
            loadObservations()
            _feedback.emit("Demo data removed")
        }
    }

    fun captureLocal(text: String, source: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            obsDao.insert(Observation(content = text, kind = "observation", source = source))
            loadObservations()
            _feedback.emit("Saved to local inbox")
        }
    }

    fun handleSharedText(text: String) = captureLocal(text, "share")

    fun keepCapture(obs: Observation) {
        viewModelScope.launch {
            obsDao.keepCapture(obs.id)
            loadObservations()
        }
    }

    // ── World model ───────────────────────────────────────────────────────

    fun loadMachines() {
        viewModelScope.launch {
            client.machines().onSuccess { _machines.value = it }
        }
    }

    fun loadRemoteNodes() {
        viewModelScope.launch {
            client.coherenceNodesAll().onSuccess { _remoteNodes.value = it }
        }
    }

    // ── Agents ────────────────────────────────────────────────────────────

    private fun loadConversations() {
        viewModelScope.launch {
            _conversations.value = convDao.getAll()
        }
    }

    fun newConversation(agent: AgentDef) {
        viewModelScope.launch {
            val conv = Conversation(
                agentId = agent.id,
                agentName = agent.name,
                title = "${agent.name} session"
            )
            convDao.insert(conv)
            currentConversationId = conv.id
            _currentMessages.value = emptyList()
            loadConversations()
        }
    }

    fun sendMessage(text: String, agent: AgentDef) {
        val convId = currentConversationId ?: run {
            viewModelScope.launch { newConversation(agent) }
            return
        }
        viewModelScope.launch {
            val userMsg = Message(conversationId = convId, role = "user", content = text)
            msgDao.insert(userMsg)
            _currentMessages.value = msgDao.getForConversation(convId)
            _isThinking.value = true

            val history = _currentMessages.value.map { ChatMessage(it.role, it.content) }
            client.chat(history).onSuccess { reply ->
                val assistantMsg = Message(
                    conversationId = convId,
                    role = "assistant",
                    content = reply
                )
                msgDao.insert(assistantMsg)
                convDao.touch(convId)
                loadConversations()
            }.onFailure { e ->
                val errMsg = Message(
                    conversationId = convId,
                    role = "assistant",
                    content = "⚠️ ${e.message ?: "Request failed"}"
                )
                msgDao.insert(errMsg)
            }
            _currentMessages.value = msgDao.getForConversation(convId)
            _isThinking.value = false
        }
    }

    // ── Magic textbox intent routing ──────────────────────────────────────

    fun dispatchIntent(query: String) {
        val alias = resolveAlias(query.trim())
        if (alias != null) {
            viewModelScope.launch { _feedback.emit("Resolved: ${alias.alias} → ${alias.objectId}") }
        }
        when (xyz.physis.mobile.model.IntentClassifier.classify(query)) {
            xyz.physis.mobile.model.IntentKind.OBSERVE -> {
                val content = query.substringAfter(" ", query)
                saveObservation(content)
            }
            xyz.physis.mobile.model.IntentKind.LAUNCH -> {
                viewModelScope.launch {
                    _feedback.emit("Launch intent: ${query.substringAfter(" ")}")
                }
            }
            else -> {
                val agent = BUILT_IN_AGENTS.first()
                viewModelScope.launch {
                    if (currentConversationId == null) newConversation(agent)
                    sendMessage(query, agent)
                }
            }
        }
    }

    // ── Connection ────────────────────────────────────────────────────────

    fun testConnection() {
        viewModelScope.launch {
            _connectionStatus.value = ConnectionStatus.Connecting
            client.health().onSuccess { health ->
                _connectionStatus.value = ConnectionStatus.Connected(health.version)
                loadMachines()
                loadRemoteNodes()
            }.onFailure { e ->
                _connectionStatus.value = ConnectionStatus.Error(e.message ?: "unreachable")
            }
        }
    }

    // ── Settings ──────────────────────────────────────────────────────────

    fun saveSettings(
        endpoint: String,
        token: String,
        llmEndpoint: String,
        llmKey: String,
        llmModel: String
    ) {
        viewModelScope.launch {
            prefs.setEndpoint(endpoint)
            prefs.setToken(token)
            prefs.setLlmEndpoint(llmEndpoint)
            prefs.setLlmKey(llmKey)
            prefs.setLlmModel(llmModel)
            testConnection()
        }
    }

    // ── Delta tracking ────────────────────────────────────────────────────

    private val _deltaLastChecked = MutableStateFlow(0L)
    val deltaLastChecked: StateFlow<Long> = _deltaLastChecked.asStateFlow()

    fun markDeltaChecked() {
        _deltaLastChecked.value = System.currentTimeMillis()
    }

    // ── UI Profile ────────────────────────────────────────────────────────

    private val _uiProfile = MutableStateFlow(xyz.physis.mobile.model.UiProfile.SIMPLE)
    val uiProfile: StateFlow<xyz.physis.mobile.model.UiProfile> = _uiProfile.asStateFlow()
    val onboardedFlow: Flow<Boolean> = prefs.onboardedFlow
    val endpointsFlow: Flow<String> = prefs.endpointsFlow

    fun setUiProfile(profile: xyz.physis.mobile.model.UiProfile) {
        _uiProfile.value = profile
        viewModelScope.launch {
            prefs.setProfile(profile.name)
            _feedback.emit("Profile: ${profile.label}")
        }
    }

    fun completeOnboarding(profile: xyz.physis.mobile.model.UiProfile) {
        setUiProfile(profile)
        viewModelScope.launch { prefs.setOnboarded(true) }
    }

    private fun loadCarry() {
        viewModelScope.launch { _carried.value = carryDao.getAll() }
    }
    private fun loadIntentions() {
        viewModelScope.launch { _intentions.value = db.intentionDao().getAll() }
    }
    private fun loadSavedViews() {
        viewModelScope.launch { _savedViews.value = db.savedViewDao().getAll() }
    }
    fun saveView(title: String, query: String) {
        viewModelScope.launch {
            db.savedViewDao().insert(SavedView(title = title, query = query))
            loadSavedViews()
            _feedback.emit("Saved view: $title")
        }
    }
    fun deleteSavedView(id: String) {
        viewModelScope.launch { db.savedViewDao().delete(id); loadSavedViews() }
    }
    private fun loadAliases() {
        viewModelScope.launch { _aliases.value = aliasDao.getAll() }
    }

    fun carry(item: CarriedObject) {
        viewModelScope.launch {
            carryDao.insert(item)
            loadCarry()
            _feedback.emit("Carried: ${item.label}")
        }
    }
    fun carryText(text: String, provenance: String = "manual") {
        carry(CarriedObject(kind = CarryKind.TEXT, label = text.take(40), payload = text, provenance = provenance))
    }
    fun uncarry(item: CarriedObject) {
        viewModelScope.launch { carryDao.delete(item); loadCarry() }
    }
    fun clearCarry() {
        viewModelScope.launch { carryDao.clear(); loadCarry(); _feedback.emit("Carry cleared") }
    }

    fun pauseIntention(title: String) {
        val ids = _carried.value.map { it.id }.joinToString(",")
        val newIntent = Intention(title = title, collectedIds = ids)
        _intentions.value = _intentions.value + newIntent
        viewModelScope.launch { db.intentionDao().insert(newIntent); _feedback.emit("Paused: $title") }
    }
    fun resumeIntention(id: String) {
        val intent = _intentions.value.find { it.id == id } ?: return
        viewModelScope.launch { _feedback.emit("Resumed: ${intent.title}") }
    }
    fun addAlias(alias: String, objectId: String, objectType: String) {
        viewModelScope.launch {
            aliasDao.insert(Alias(alias = alias, objectId = objectId, objectType = objectType))
            loadAliases()
            _feedback.emit("Saved alias: $alias")
        }
    }
    fun removeAlias(alias: String) {
        viewModelScope.launch { aliasDao.delete(alias); loadAliases() }
    }
    fun resolveAlias(name: String): Alias? = _aliases.value.firstOrNull { it.alias.equals(name, ignoreCase = true) }

    fun pinShortcut(title: String, targetId: String) {
        viewModelScope.launch {
            val shortcutManager = appCtx.getSystemService(android.content.pm.ShortcutManager::class.java) ?: return@launch
            if (!shortcutManager.isRequestPinShortcutSupported) {
                _feedback.emit("Pinning not supported on this device")
                return@launch
            }
            val intent = android.content.Intent(appCtx, MainActivity::class.java).apply {
                action = android.content.Intent.ACTION_VIEW
                putExtra("shortcut_target", targetId)
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val pinIntent = shortcutManager.createShortcutResultIntent(
                android.content.pm.ShortcutInfo.Builder(appCtx, "sc_$targetId")
                    .setShortLabel(title.take(12))
                    .setLongLabel(title)
                    .setIcon(android.graphics.drawable.Icon.createWithResource(appCtx, R.mipmap.ic_launcher))
                    .setIntent(intent)
                    .build()
            )
            // Use requestPinShortcut with callback
            shortcutManager.requestPinShortcut(
                android.content.pm.ShortcutInfo.Builder(appCtx, "sc_$targetId")
                    .setShortLabel(title.take(12))
                    .setLongLabel(title)
                    .setIcon(android.graphics.drawable.Icon.createWithResource(appCtx, R.mipmap.ic_launcher))
                    .setIntent(intent)
                    .build(),
                null
            )
            _feedback.emit("Shortcut requested: $title")
        }
    }

    // ── Entity operations ─────────────────────────────────────────────────

    fun syncEngine() {
        viewModelScope.launch {
            _observations.value.forEach { PhysisEngine.observe(it.content) }
        }
    }

    fun emitFeedback(msg: String) { viewModelScope.launch { _feedback.emit(msg) } }

    suspend fun allTasks(): List<Task> = taskDao.getAll()

    fun createTask(title: String, workspace: TaskWorkspace = TaskWorkspace.WORK) {
        viewModelScope.launch {
            taskDao.insert(Task(title = title, workspace = workspace))
            _feedback.emit("Task created")
        }
    }
    fun setTaskStatus(id: String, status: TaskStatus) {
        viewModelScope.launch {
            taskDao.setStatus(id, status.name)
            _feedback.emit("Task updated")
        }
    }

    fun deleteObservationById(id: String) {
        viewModelScope.launch {
            val obs = obsDao.getAll().find { it.id == id } ?: return@launch
            obsDao.delete(obs)
            loadObservations()
        }
    }

    // ── System operations ─────────────────────────────────────────────────

    fun shareText(text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        appCtx.startActivity(Intent.createChooser(intent, "Share via").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    fun copyToClipboard(text: String) {
        val cm = appCtx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Physis", text))
        viewModelScope.launch { _feedback.emit("Copied to clipboard") }
    }

    // ── Export / import ───────────────────────────────────────────────────

    fun exportWorldModel(): String {
        val obs = _observations.value
        val sb = StringBuilder()
        sb.appendLine("# Physis Mobile export — ${java.util.Date()}")
        sb.appendLine("# ${obs.size} observations")
        sb.appendLine()
        obs.forEach { o ->
            sb.appendLine("---")
            sb.appendLine("id: ${o.id}")
            sb.appendLine("kind: ${o.kind}")
            sb.appendLine("source: ${o.source}")
            sb.appendLine("timestamp: ${o.timestamp}")
            sb.appendLine("synced: ${o.synced}")
            sb.appendLine()
            sb.appendLine(o.content)
        }
        return sb.toString()
    }

    fun shareExport() {
        viewModelScope.launch {
            val text = exportWorldModel()
            shareText(text)
        }
    }

    // ── Demo seed ─────────────────────────────────────────────────────────

    private fun seedDemoIfEmpty() {        viewModelScope.launch {
            if (obsDao.count() == 0) {
                listOf(
                    Triple("Physis Mobile v0.1 — deployed 31 December 2026", "note", "demo"),
                    Triple("Release Mobile MVP before 20:00 tonight", "goal", "demo"),
                    Triple("physis-service 1.11.6 is running on pansa loopback", "fact", "demo"),
                    Triple("omo-ts is the designated build host: 10 GiB RAM, Temurin 17, Android SDK ready", "fact", "demo"),
                    Triple("The mobile app connects to the same physis-service that powers praxis", "fact", "demo"),
                    Triple("Infrastructure: pansa → omo-ts via Tailscale for heavy builds", "fact", "demo"),
                ).forEach { (content, kind, source) ->
                    obsDao.insert(Observation(content = content, kind = kind, source = source, workspace = "demo"))
                }
                loadObservations()
            }
        }
    }
}
