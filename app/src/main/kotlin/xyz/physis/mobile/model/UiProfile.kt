package xyz.physis.mobile.model

/**
 * Three interface profiles over the same application state and world model.
 *
 * SIMPLE  — large, stable, labeled controls. No gesture knowledge required.
 *           Testable offline. Default for first-run.
 * EVERYDAY — conventional smartphone UX augmented by contextual intelligence.
 * EXPERT  — full Physis: graphs, agents, Field, ontologies, terminals.
 *
 * The profile controls only presentation. Data, storage, and backend
 * connections are identical across all three.
 */
enum class UiProfile {
    SIMPLE,
    EVERYDAY,
    EXPERT;

    val label: String get() = when (this) {
        SIMPLE   -> "Simple"
        EVERYDAY -> "Everyday"
        EXPERT   -> "Expert"
    }

    val description: String get() = when (this) {
        SIMPLE   -> "Large controls, voice-friendly, works offline"
        EVERYDAY -> "Smart launcher with contextual intelligence"
        EXPERT   -> "Full world model, agents, Field and terminals"
    }
}
