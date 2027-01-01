package xyz.physis.mobile.model

/**
 * The canonical view state for Physis Mobile.
 *
 * This is the single data structure that describes what the user is looking at,
 * at what level of detail, through which lens, and in which time scope.
 * Every screen and gesture translates into a mutation of this state.
 *
 * Maps to the interaction architecture described in the v0.2 spec:
 *   Focus  — what entity the view is centered on
 *   Zoom   — abstraction level (Overview → Entity → Evidence)
 *   Lens   — representation mode (Graph, List, Timeline, …)
 *   Time   — which temporal slice is visible
 *   Branch — observed world vs. a simulation fork
 */
data class ViewState(
    val focus: String? = null,            // EntityId or null = top-level
    val zoom: ZoomLevel = ZoomLevel.OVERVIEW,
    val lens: Lens = Lens.LIST,
    val time: TemporalScope = TemporalScope.Present,
    val branch: WorldBranch = WorldBranch.Observed,
    val selection: List<String> = emptyList(),
    val query: String = ""
)

/** Three discrete zoom levels for v0.2. Continuous zoom is v0.3+. */
enum class ZoomLevel {
    OVERVIEW,   // the whole graph — entities as nodes
    ENTITY,     // one entity — its properties, relations, machines
    EVIDENCE    // one claim — raw observations, sources, timestamps
}

enum class Lens {
    LIST,
    GRAPH,
    TIMELINE,
    TABLE,
    ATLAS
}

sealed class TemporalScope {
    object Present : TemporalScope()
    data class At(val epochMs: Long) : TemporalScope()
    data class Range(val fromMs: Long, val toMs: Long) : TemporalScope()
}

sealed class WorldBranch {
    object Observed : WorldBranch()           // the real, append-only world
    data class Fork(val id: String, val label: String) : WorldBranch()  // simulation
}

/** All semantic interactions reduce to one of these. */
sealed class PhysisInteraction {
    data class Focus(val entityId: String) : PhysisInteraction()
    object ZoomIn : PhysisInteraction()
    object ZoomOut : PhysisInteraction()
    data class ChangeLens(val lens: Lens) : PhysisInteraction()
    data class ScrubTime(val epochMs: Long) : PhysisInteraction()
    data class Select(val entityId: String) : PhysisInteraction()
    data class Deselect(val entityId: String) : PhysisInteraction()
    data class ProposeRelation(val from: String, val to: String) : PhysisInteraction()
    data class InspectEvidence(val entityId: String) : PhysisInteraction()
    object ForkWorld : PhysisInteraction()
    object MergeBack : PhysisInteraction()
    data class Delegate(val task: String, val agentId: String) : PhysisInteraction()
    data class Observe(val content: String, val kind: String = "fact") : PhysisInteraction()
    data class Query(val text: String) : PhysisInteraction()
}

/** Context menu actions available on any entity. Subset shown depends on object type. */
sealed class ContextAction {
    object Inspect : ContextAction()
    object Edit : ContextAction()
    data class Relate(val targetId: String? = null) : ContextAction()
    object Pin : ContextAction()
    object Share : ContextAction()
    object Delete : ContextAction()
    data class Delegate(val agentId: String? = null) : ContextAction()
    object ViewEvidence : ContextAction()
    object ForkWorld : ContextAction()
    object MakeShortcut : ContextAction()
    object WhatsMissing : ContextAction()
    object Carry : ContextAction()
    object CopyText : ContextAction()
}

/** Colour conventions from the v0.2 spec. */
object VisualPhysics {
    // Edge meaning by relationship kind
    fun edgeKindLabel(verb: String): String = when (verb) {
        "contains"   -> "contains"
        "depends_on" -> "depends on"
        "causes"     -> "causes"
        "contradicts"-> "contradicts"
        "supports"   -> "supports"
        "relates_to" -> "relates to"
        else         -> verb
    }
}
