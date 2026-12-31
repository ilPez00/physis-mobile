package xyz.physis.mobile.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

// ── Local memory entry (Room) ────────────────────────────────────────────────

@Entity(tableName = "observations")
data class Observation(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val content: String,
    val source: String = "manual",        // manual | share | agent | api
    val kind: String = "fact",            // fact | hypothesis | goal | note
    val timestamp: Long = System.currentTimeMillis(),
    val synced: Boolean = false,
    val remoteId: String? = null,
    val workspace: String = "user"   // user | demo
)

// ── Agent conversation (Room) ────────────────────────────────────────────────

@Entity(tableName = "conversations")
data class Conversation(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val agentId: String,
    val agentName: String,
    val title: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "messages")
data class Message(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val conversationId: String,
    val role: String,          // user | assistant | system
    val content: String,
    val timestamp: Long = System.currentTimeMillis()
)

// ── API response models ──────────────────────────────────────────────────────

data class PhysisHealth(
    val status: String,
    val version: String? = null,
    val capabilities: Map<String, Boolean>? = null
)

data class MachineEntry(
    val name: String,
    val label: String? = null,
    val description: String? = null,
    val kind: String? = null
)

data class MachinesResponse(
    val machines: List<MachineEntry> = emptyList()
)

data class CoherenceNode(
    val id: String,
    val content: String,
    val kind: String? = null,
    val created_at: String? = null,
    val score: Double? = null
)

data class CoherenceNodesResponse(
    val nodes: List<CoherenceNode> = emptyList()
)

data class ObserveRequest(
    val content: String,
    val kind: String = "fact",
    val source: String = "physis-mobile"
)

data class ObserveResponse(
    val id: String? = null,
    val status: String = "ok"
)

data class ClassifyRequest(
    val text: String
)

data class ClassifyResponse(
    val domain: String? = null,
    val kind: String? = null,
    val score: Double? = null
)

data class ChatRequest(
    val messages: List<ChatMessage>,
    val model: String? = null,
    val stream: Boolean = false
)

data class ChatMessage(
    val role: String,
    val content: String
)

data class ChatResponse(
    val id: String? = null,
    val choices: List<ChatChoice>? = null,
    val content: String? = null   // flat variant
)

data class ChatChoice(
    val message: ChatMessage? = null,
    val delta: ChatMessage? = null
)

data class ProviderEntry(
    val id: String,
    val name: String,
    val kind: String? = null,
    val active: Boolean = false
)

data class ProvidersResponse(
    val providers: List<ProviderEntry> = emptyList()
)

// ── UI state helpers ─────────────────────────────────────────────────────────

sealed class ConnectionStatus {
    object Unknown : ConnectionStatus()
    object Connecting : ConnectionStatus()
    data class Connected(val version: String?) : ConnectionStatus()
    data class Error(val message: String) : ConnectionStatus()
}

data class AgentDef(
    val id: String,
    val name: String,
    val description: String,
    val icon: String,       // emoji
    val available: Boolean = true
)

val BUILT_IN_AGENTS = listOf(
    AgentDef("hermes",   "Hermes",   "Research and information retrieval",   "🔎"),
    AgentDef("opencode", "OpenCode", "Development and code generation",       "💻"),
    AgentDef("local",    "Local",    "Offline assistant — no network needed", "📱", available = true),
    AgentDef("physis",   "Physis",   "World-model reasoning and simulation",  "🌐")
)
