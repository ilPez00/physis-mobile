package xyz.physis.mobile.ime

import android.inputmethodservice.InputMethodService
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import xyz.physis.mobile.ui.theme.PhysisMobileTheme

class PhysisImeService : InputMethodService() {
    override fun onCreateInputView(): View {
        return ComposeView(this).apply {
            setContent {
                PhysisMobileTheme {
                    Column(Modifier.fillMaxWidth().padding(8.dp)) {
                        // Ribbon
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            IconButton(onClick = { launchPhysis() }) { Text("P", color = androidx.compose.ui.graphics.Color(0xFF8064A6)) }
                            IconButton(onClick = { currentInputConnection?.commitText(" ", 1) }) { Text("Space") }
                            IconButton(onClick = { currentInputConnection?.deleteSurroundingText(1, 0) }) { Text("Del") }
                            IconButton(onClick = { currentInputConnection?.commitText("\n", 1) }) { Text("Enter") }
                        }
                        // Simple text field that commits on change
                        var text by remember { mutableStateOf("") }
                        OutlinedTextField(
                            value = text,
                            onValueChange = { newText ->
                                val diff = newText.removePrefix(text)
                                if (diff.isNotEmpty()) currentInputConnection?.commitText(diff, 1)
                                else if (newText.length < text.length) currentInputConnection?.deleteSurroundingText(1, 0)
                                text = newText
                            },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Type...") }
                        )
                    }
                }
            }
        }
    }

    private fun launchPhysis() {
        val intent = packageManager.getLaunchIntentForPackage("xyz.physis.mobile.debug") ?: packageManager.getLaunchIntentForPackage("xyz.physis.mobile")
        intent?.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
    }
}
