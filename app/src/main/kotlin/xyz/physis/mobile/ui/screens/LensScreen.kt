package xyz.physis.mobile.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import xyz.physis.mobile.MainViewModel

@androidx.annotation.OptIn(androidx.camera.core.ExperimentalGetImage::class)
@Composable
fun LensScreen(vm: MainViewModel) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var active by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    var fromCamera by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Scan one frame, then review the text before saving.") }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        active = granted
        if (!granted) message = "Camera permission denied. You can still type a note."
    }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        if (!active) {
            Text(message)
            OutlinedTextField(draft, { draft = it }, label = { Text("Local draft") }, maxLines = 6)
            if (draft.isNotEmpty()) {
                Button(enabled = draft.isNotBlank(), onClick = {
                    vm.captureLocal(draft, if (fromCamera) "camera" else "type")
                    fromCamera = false
                    draft = ""
                }) { Text("Save to local inbox") }
                TextButton(onClick = { draft = ""; fromCamera = false }) { Text("Discard draft") }
            } else {
                Button(onClick = {
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                        active = true
                    } else permission.launch(Manifest.permission.CAMERA)
                }) { Text("Start camera") }
            }
            return@Column
        }

        val view = remember { PreviewView(context) }
        val analysis = remember { ImageAnalysis.Builder().build() }
        val recognizer = remember { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
        val main = ContextCompat.getMainExecutor(context)
        var ready by remember { mutableStateOf(false) }
        var scanning by remember { mutableStateOf(false) }
        var disposed by remember { mutableStateOf(false) }
        DisposableEffect(owner) {
            val future = ProcessCameraProvider.getInstance(context)
            val preview = Preview.Builder().build().also { it.setSurfaceProvider(view.surfaceProvider) }
            var camera: ProcessCameraProvider? = null
            future.addListener({
                if (!disposed && active) {
                    try {
                        val provider = future.get()
                        camera = provider
                        provider.bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
                        ready = true
                    } catch (_: Exception) {
                        message = "Camera unavailable. Retry or type a note."
                        active = false
                    }
                }
            }, main)
            onDispose {
                disposed = true
                analysis.clearAnalyzer()
                camera?.unbind(preview, analysis)
                recognizer.close()
            }
        }
        Text(if (scanning) "Reading one frame…" else "Camera preview · no recording")
        AndroidView(factory = { view }, modifier = Modifier.fillMaxWidth().weight(1f))
        Button(enabled = ready && !scanning, onClick = {
            scanning = true
            analysis.setAnalyzer(main) { frame ->
                analysis.clearAnalyzer()
                try {
                    val image = InputImage.fromMediaImage(checkNotNull(frame.image), frame.imageInfo.rotationDegrees)
                    recognizer.process(image).addOnCompleteListener(main) { task ->
                        frame.close()
                        if (!disposed && active) {
                            draft = if (task.isSuccessful) task.result.text else ""
                            fromCamera = draft.isNotBlank()
                            message = if (draft.isBlank()) "No readable text. Try again." else "Review OCR · not yet saved"
                            active = false
                        }
                    }
                } catch (_: Exception) {
                    frame.close()
                    message = "Could not read the frame. Try again."
                    active = false
                }
            }
        }) { Text("Scan text") }
        TextButton(onClick = { active = false }) { Text("Stop camera") }
    }
}
