package xyz.physis.mobile.engine

object PhysisEngine {
    init {
        System.loadLibrary("physis_mobile_engine")
    }

    @JvmStatic
    external fun version(): String

    @JvmStatic
    external fun observe(text: String): Long

    @JvmStatic
    external fun nodeCount(): Long
}
