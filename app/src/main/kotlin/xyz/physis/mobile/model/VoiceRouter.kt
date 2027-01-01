package xyz.physis.mobile.model

/**
 * Deterministic voice routing, adapted from aura-final's VoiceCommandRouter.
 * Pure text in, typed command out — no Android, no model calls. Anything not
 * matched here falls back to the existing IntentClassifier/dispatchIntent path.
 */
sealed interface VoiceCmd {
    data object Ignore : VoiceCmd
    data class Capture(val text: String) : VoiceCmd
    data class Open(val route: String) : VoiceCmd
    data class SwitchMode(val mode: String) : VoiceCmd
    data class Launch(val app: String) : VoiceCmd
    data class Fallback(val text: String) : VoiceCmd
}

object VoiceRouter {
    private val SCREENS = listOf(
        "lens", "inbox", "memory", "field", "world", "agents",
        "settings", "atlas", "studio", "home", "delta",
    )
    private val MODES = setOf(
        "scholar", "secretary", "companion", "walk", "work",
        "study", "train", "lift", "talk", "notes", "scout", "recon",
    )
    private val CAPTURE_PHRASES = listOf(
        "capture this", "save this", "remember this", "log this", "note this", "capture that",
    )
    private val OPEN_RE = Regex("""^(?:open|go to|show(?: me)?)\s+(lens|inbox|memory|field|world|agents|settings|atlas|studio|home|delta)\b""")
    private val MODE_RE = Regex("""^(?:switch(?: to)?|mode)\s+(?:to\s+)?([a-z]+)\b""")
    private val LAUNCH_RE = Regex("""^(?:launch|start)\s+(.+)$""")

    fun route(raw: String, lastHeard: String = ""): VoiceCmd {
        val text = raw.trim()
        if (text.isBlank() || text.equals(lastHeard, ignoreCase = true)) return VoiceCmd.Ignore
        val lower = text.lowercase()
        if (CAPTURE_PHRASES.any { lower.contains(it) }) return VoiceCmd.Capture(text)
        MODE_RE.find(lower)?.let { m ->
            val mode = m.groupValues[1]
            if (mode in MODES) return VoiceCmd.SwitchMode(mode)
        }
        OPEN_RE.find(lower)?.let { return VoiceCmd.Open(it.groupValues[1]) }
        LAUNCH_RE.find(lower)?.let { return VoiceCmd.Launch(it.groupValues[1].trim()) }
        return VoiceCmd.Fallback(text)
    }
}
