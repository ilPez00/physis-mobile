package xyz.physis.mobile.engine

object PhysisEngine {
    init {
        System.loadLibrary("physis_mobile_engine")
    }

    @JvmStatic
    external fun version(): String
}
