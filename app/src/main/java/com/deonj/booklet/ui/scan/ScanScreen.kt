package com.deonj.booklet.ui.scan

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.deonj.booklet.data.lookup.Isbn
import com.deonj.booklet.ui.components.BookletButton
import com.deonj.booklet.ui.components.ButtonStyle
import com.deonj.booklet.ui.components.EmptyState
import com.deonj.booklet.ui.components.Fa
import com.deonj.booklet.ui.components.ScreenHeader
import com.deonj.booklet.ui.theme.BookletColors
import com.deonj.booklet.ui.theme.BookletType
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun ScanScreen(onBack: () -> Unit, onScanned: (String) -> Unit) {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var asked by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { result ->
        granted = result
        asked = true
    }

    LaunchedEffect(Unit) {
        if (!granted) launcher.launch(Manifest.permission.CAMERA)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = "Scan ISBN", onBack = onBack)
        if (granted) {
            CameraPane(onScanned = onScanned, modifier = Modifier.fillMaxSize())
        } else if (asked) {
            EmptyState(
                message = "Booklet needs the camera to scan barcodes.",
                modifier = Modifier.padding(16.dp),
            ) {
                BookletButton(
                    text = "Allow Camera",
                    onClick = { launcher.launch(Manifest.permission.CAMERA) },
                    style = ButtonStyle.Primary,
                    icon = Fa.Camera,
                )
            }
        }
    }
}

@Composable
private fun CameraPane(onScanned: (String) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current
    val currentOnScanned by rememberUpdatedState(onScanned)
    val executor = remember { Executors.newSingleThreadExecutor() }
    val analyzer = remember {
        IsbnAnalyzer { isbn ->
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            currentOnScanned(isbn)
        }
    }
    val cameraController = remember {
        LifecycleCameraController(context).apply {
            cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
            setEnabledUseCases(CameraController.IMAGE_ANALYSIS)
            setImageAnalysisAnalyzer(executor, analyzer)
        }
    }

    DisposableEffect(lifecycleOwner) {
        cameraController.bindToLifecycle(lifecycleOwner)
        onDispose { cameraController.unbind() }
    }

    DisposableEffect(Unit) {
        onDispose {
            cameraController.clearImageAnalysisAnalyzer()
            analyzer.close()
            executor.shutdown()
        }
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { viewContext ->
                PreviewView(viewContext).apply {
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                    controller = cameraController
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(width = 280.dp, height = 150.dp)
                .border(2.dp, BookletColors.Accent),
        )
        Text(
            text = "Point the camera at the barcode on the back of the book.",
            style = BookletType.Secondary,
            color = BookletColors.TextPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(24.dp)
                .background(BookletColors.Scrim)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}

private class IsbnAnalyzer(private val onIsbn: (String) -> Unit) : ImageAnalysis.Analyzer {

    private val scanner = BarcodeScanning.getClient(
        BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_EAN_13).build()
    )
    private val found = AtomicBoolean(false)

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(image: ImageProxy) {
        val media = image.image
        if (media == null || found.get()) {
            image.close()
            return
        }
        scanner.process(InputImage.fromMediaImage(media, image.imageInfo.rotationDegrees))
            .addOnSuccessListener { codes ->
                val isbn = codes.firstNotNullOfOrNull { code ->
                    code.rawValue?.takeIf { it.startsWith("978") || it.startsWith("979") }?.let { Isbn.normalize(it) }
                }
                if (isbn != null && found.compareAndSet(false, true)) onIsbn(isbn)
            }
            .addOnCompleteListener { image.close() }
    }

    fun close() {
        scanner.close()
    }
}