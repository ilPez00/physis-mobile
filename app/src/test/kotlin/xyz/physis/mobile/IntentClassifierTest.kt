package xyz.physis.mobile

import org.junit.Assert.assertEquals
import org.junit.Test
import xyz.physis.mobile.model.IntentClassifier
import xyz.physis.mobile.model.IntentKind

class IntentClassifierTest {
    @Test
    fun observe() = assertEquals(IntentKind.OBSERVE, IntentClassifier.classify("observe hello"))
    @Test
    fun remember() = assertEquals(IntentKind.OBSERVE, IntentClassifier.classify("remember x"))
    @Test
    fun query() = assertEquals(IntentKind.QUERY, IntentClassifier.classify("what is physis"))
    @Test
    fun launch() = assertEquals(IntentKind.LAUNCH, IntentClassifier.classify("open camera"))
    @Test
    fun delegate() = assertEquals(IntentKind.DELEGATE, IntentClassifier.classify("delegate research"))
    @Test
    fun default() = assertEquals(IntentKind.DEFAULT, IntentClassifier.classify("hello world"))
}
