package com.agiotagemltda.bipe

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import java.util.concurrent.Executors

@Composable
fun CameraScanner(
    modifier: Modifier = Modifier,
    analyzer: ImageAnalysis.Analyzer
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasCameraPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> hasCameraPermission = granted }
    )

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    if (hasCameraPermission) {
        Box(modifier = modifier) {
            // 1. A Câmera no fundo
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val previewView = PreviewView(ctx)
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                    cameraProviderFuture.addListener({
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.setSurfaceProvider(previewView.surfaceProvider)
                        }
                        val imageAnalyzer = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build().also {
                                it.setAnalyzer(Executors.newSingleThreadExecutor(), analyzer)
                            }

                        try {
                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageAnalyzer)
                        } catch (exc: Exception) {
                            exc.printStackTrace()
                        }
                    }, ContextCompat.getMainExecutor(ctx))
                    previewView
                }
            )

            // 2. A Mira (Overlay) desenhada por cima da câmera
            Canvas(modifier = Modifier.fillMaxSize()) {
                val canvasWidth = size.width
                val canvasHeight = size.height

                // Define o tamanho da mira (80% da largura e 60% da altura da view atual)
                val boxWidth = canvasWidth * 0.8f
                val boxHeight = canvasHeight * 0.6f

                // Tamanho da linha dos cantos e espessura
                val cornerLength = 60f
                val strokeWidth = 10f

                val left = (canvasWidth - boxWidth) / 2
                val top = (canvasHeight - boxHeight) / 2
                val right = left + boxWidth
                val bottom = top + boxHeight

                val path = Path().apply {
                    // Canto Superior Esquerdo
                    moveTo(left, top + cornerLength)
                    lineTo(left, top)
                    lineTo(left + cornerLength, top)

                    // Canto Superior Direito
                    moveTo(right - cornerLength, top)
                    lineTo(right, top)
                    lineTo(right, top + cornerLength)

                    // Canto Inferior Direito
                    moveTo(right, bottom - cornerLength)
                    lineTo(right, bottom)
                    lineTo(right - cornerLength, bottom)

                    // Canto Inferior Esquerdo
                    moveTo(left + cornerLength, bottom)
                    lineTo(left, bottom)
                    lineTo(left, bottom - cornerLength)
                }

                drawPath(
                    path = path,
                    color = Color(0xFFF38002), // Laranja Led Tools
                    style = Stroke(width = strokeWidth)
                )
            }
        }
    } else {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text("Permissão de câmera necessária.")
        }
    }
}