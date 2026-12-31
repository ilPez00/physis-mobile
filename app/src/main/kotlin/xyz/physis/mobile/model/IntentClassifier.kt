package xyz.physis.mobile.model

enum class IntentKind { OBSERVE, QUERY, LAUNCH, DELEGATE, DEFAULT }

object IntentClassifier {
    fun classify(raw: String): IntentKind {
        val lower = raw.trim().lowercase()
        return when {
            lower.startsWith("observe ") || lower.startsWith("remember ") -> IntentKind.OBSERVE
            lower.startsWith("query ") || lower.startsWith("what") || lower.startsWith("?") -> IntentKind.QUERY
            lower.startsWith("launch ") || lower.startsWith("open ") -> IntentKind.LAUNCH
            lower.startsWith("delegate ") -> IntentKind.DELEGATE
            else -> IntentKind.DEFAULT
        }
    }
}
