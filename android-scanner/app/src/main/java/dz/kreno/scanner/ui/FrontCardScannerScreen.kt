package dz.kreno.scanner.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.PointF
import android.media.FaceDetector
import android.util.Base64
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.ByteArrayOutputStream
import java.util.concurrent.Executors

data class FrontCardResult(
    val photoBase64: String,
    val nin: String,
)

@Composable
fun FrontCardScannerScreen(
    onCaptured: (FrontCardResult) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val captureExecutor = remember { Executors.newSingleThreadExecutor() }
    val recognizer = remember { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }

    var cameraRef by remember { mutableStateOf<Camera?>(null) }
    var imageCaptureRef by remember { mutableStateOf<ImageCapture?>(null) }
    var torchOn by remember { mutableStateOf(false) }
    var isProcessing by remember { mutableStateOf(false) }
    var statusHint by remember { mutableStateOf("Cadrez le RECTO de la carte puis appuyez sur Capturer") }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { cameraRef?.cameraControl?.enableTorch(false) }
            runCatching { captureExecutor.shutdown() }
            runCatching { recognizer.close() }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val previewView = PreviewView(ctx).apply {
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }
                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                cameraProviderFuture.addListener({
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    val imageCapture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .build()
                    imageCaptureRef = imageCapture

                    try {
                        cameraProvider.unbindAll()
                        cameraRef = cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            imageCapture,
                        )
                    } catch (e: Exception) {
                        statusHint = "Erreur caméra: ${e.message}"
                    }
                }, ContextCompat.getMainExecutor(ctx))

                previewView
            },
        )

        // Top Bar with Flash toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilledTonalIconButton(onClick = onClose) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Fermer")
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text(
                        "Scanner Recto (Photo + NIN)",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }

            FilledTonalButton(
                onClick = {
                    val next = !torchOn
                    torchOn = next
                    cameraRef?.cameraControl?.enableTorch(next)
                },
            ) {
                Text(if (torchOn) "Flash ON" else "Flash OFF", fontSize = 12.sp)
            }
        }

        // Card Guide Frame in Center
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .border(3.dp, KrenoAccent, RoundedCornerShape(16.dp)),
            )
            Surface(
                color = Color.Black.copy(alpha = 0.72f),
                shape = RoundedCornerShape(10.dp),
            ) {
                Text(
                    text = statusHint,
                    color = Color.White,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }

        // Capture Button at Bottom
        Button(
            onClick = {
                val ic = imageCaptureRef ?: return@Button
                if (isProcessing) return@Button
                isProcessing = true
                statusHint = "Extraction de la photo et du NIN..."
                ic.takePicture(
                    captureExecutor,
                    object : ImageCapture.OnImageCapturedCallback() {
                        override fun onCaptureSuccess(imageProxy: ImageProxy) {
                            val bmp = imageProxyToRotatedBitmap(imageProxy)
                            imageProxy.close()
                            if (bmp == null) {
                                ContextCompat.getMainExecutor(context).execute {
                                    isProcessing = false
                                    statusHint = "Impossible de lire l'image. Réessayez."
                                }
                                return
                            }
                            processFrontBitmap(bmp, recognizer) { result ->
                                ContextCompat.getMainExecutor(context).execute {
                                    isProcessing = false
                                    onCaptured(result)
                                }
                            }
                        }

                        override fun onError(exception: ImageCaptureException) {
                            ContextCompat.getMainExecutor(context).execute {
                                isProcessing = false
                                statusHint = "Erreur capture: ${exception.message}"
                            }
                        }
                    },
                )
            },
            enabled = !isProcessing,
            colors = ButtonDefaults.buttonColors(containerColor = KrenoAccent),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(24.dp)
                .fillMaxWidth()
                .height(52.dp),
        ) {
            if (isProcessing) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
            } else {
                Text("Capturer le Recto", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

private fun imageProxyToRotatedBitmap(imageProxy: ImageProxy): Bitmap? {
    val buffer = imageProxy.planes[0].buffer
    val bytes = ByteArray(buffer.remaining())
    buffer.get(bytes)
    val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
    val rot = imageProxy.imageInfo.rotationDegrees
    if (rot == 0) return raw
    val matrix = Matrix().apply { postRotate(rot.toFloat()) }
    return Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
}

private fun cropPortraitWithAndroidFaceDetector(bmp: Bitmap): String {
    // Android's built-in FaceDetector requires RGB_565 and even width
    val w = if (bmp.width % 2 == 0) bmp.width else bmp.width - 1
    val h = bmp.height
    if (w < 40 || h < 40) return ""

    val rgb565 = Bitmap.createBitmap(bmp, 0, 0, w, h).copy(Bitmap.Config.RGB_565, false)
    val detector = FaceDetector(w, h, 3)
    val faces = arrayOfNulls<FaceDetector.Face>(3)
    val count = detector.findFaces(rgb565, faces)
    val best = (0 until count).mapNotNull { faces[it] }.maxByOrNull { it.eyesDistance() }
    rgb565.recycle()

    val cropped = if (best != null && best.eyesDistance() > 8f) {
        val mid = PointF()
        best.getMidPoint(mid)
        val d = best.eyesDistance()
        val left = (mid.x - 1.55f * d).toInt().coerceAtLeast(0)
        val right = (mid.x + 1.55f * d).toInt().coerceAtMost(bmp.width)
        val top = (mid.y - 1.75f * d).toInt().coerceAtLeast(0)
        val bottom = (mid.y + 2.35f * d).toInt().coerceAtMost(bmp.height)
        if (right > left && bottom > top) {
            Bitmap.createBitmap(bmp, left, top, right - left, bottom - top)
        } else null
    } else null

    val target = cropped ?: return ""
    val maxSide = 260
    val ratio = minOf(maxSide.toFloat() / target.width, maxSide.toFloat() / target.height, 1f)
    val scaled = if (ratio < 1f) {
        Bitmap.createScaledBitmap(
            target,
            (target.width * ratio).toInt().coerceAtLeast(1),
            (target.height * ratio).toInt().coerceAtLeast(1),
            true,
        )
    } else target

    val out = ByteArrayOutputStream()
    scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
    return "data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
}

private fun processFrontBitmap(
    bmp: Bitmap,
    recognizer: com.google.mlkit.vision.text.TextRecognizer,
    onDone: (FrontCardResult) -> Unit,
) {
    val photoB64 = runCatching { cropPortraitWithAndroidFaceDetector(bmp) }.getOrDefault("")
    val input = InputImage.fromBitmap(bmp, 0)
    var ninFound = ""

    recognizer.process(input)
        .addOnSuccessListener { visionText ->
            val raw = visionText.text
            val compactDigits = raw.replace(" ", "").replace("-", "")
            ninFound = Regex("[12]\\d{17}").find(compactDigits)?.value.orEmpty()
        }
        .addOnCompleteListener {
            onDone(FrontCardResult(photoBase64 = photoB64, nin = ninFound))
        }
}
