package xyz.physis.mobile

import org.junit.Assert.assertEquals
import org.junit.Test
import xyz.physis.mobile.model.VoiceCmd
import xyz.physis.mobile.model.VoiceRouter

class VoiceRouterTest {
    @Test
    fun blankAndDuplicateAreIgnored() {
        assertEquals(VoiceCmd.Ignore, VoiceRouter.route("  "))
        assertEquals(VoiceCmd.Ignore, VoiceRouter.route("hello", lastHeard = "HELLO"))
    }

    @Test
    fun capturePhrasesCaptureLocally() {
        assertEquals(VoiceCmd.Capture("capture this: invoice 42"), VoiceRouter.route("capture this: invoice 42"))
        assertEquals(VoiceCmd.Capture("Please save this note"), VoiceRouter.route("Please save this note"))
    }

    @Test
    fun screenOpensRoute() {
        assertEquals(VoiceCmd.Open("lens"), VoiceRouter.route("open lens"))
        assertEquals(VoiceCmd.Open("inbox"), VoiceRouter.route("show me inbox"))
    }

    @Test
    fun knownModesSwitch() {
        assertEquals(VoiceCmd.SwitchMode("walk"), VoiceRouter.route("switch to walk mode"))
        assertEquals(VoiceCmd.SwitchMode("scholar"), VoiceRouter.route("mode scholar"))
    }

    @Test
    fun unknownModeFallsBack() {
        assertEquals(VoiceCmd.Fallback("switch to moon mode"), VoiceRouter.route("switch to moon mode"))
    }

    @Test
    fun launchAndFallback() {
        assertEquals(VoiceCmd.Launch("camera"), VoiceRouter.route("launch camera"))
        assertEquals(VoiceCmd.Fallback("what is physis"), VoiceRouter.route("what is physis"))
    }
}
