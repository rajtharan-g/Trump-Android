package com.r2vstudios.trump.ui.screens.animoji

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import android.util.Size
import androidx.core.app.ActivityCompat
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Face
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.google.android.filament.gltfio.FilamentInstance
import com.r2vstudios.trump.ui.components.BrandedLoadingScreen
import com.r2vstudios.trump.ui.theme.TrumpTheme
import io.github.sceneview.SceneView
import io.github.sceneview.math.Position
import io.github.sceneview.math.Rotation
import io.github.sceneview.model.engine
import io.github.sceneview.rememberModelInstance
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.asin
import kotlin.math.atan2

@Composable
fun AnimojiScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasRequestedCameraPermission by rememberSaveable { mutableStateOf(false) }
    var shouldShowPermissionRationale by remember { mutableStateOf(false) }
    var tracker by remember { mutableStateOf<FaceTracker?>(null) }
    var trackerRetry by remember { mutableStateOf(0) }
    var startupError by remember { mutableStateOf<String?>(null) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPermission = granted
        hasRequestedCameraPermission = true
        shouldShowPermissionRationale = !granted && context.shouldShowCameraPermissionRationale()
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            hasRequestedCameraPermission = true
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasCameraPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
                shouldShowPermissionRationale = !hasCameraPermission &&
                    context.shouldShowCameraPermissionRationale()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionBlocked = hasRequestedCameraPermission &&
        !hasCameraPermission && !shouldShowPermissionRationale

    LaunchedEffect(hasCameraPermission, trackerRetry) {
        if (hasCameraPermission && tracker == null) {
            runCatching { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { FaceTracker(context.applicationContext) } }
                .onSuccess { tracker = it }
                .onFailure { startupError = it.message ?: "Could not start face tracking." }
        }
    }

    DisposableEffect(tracker) {
        onDispose { tracker?.close() }
    }

    DisposableEffect(hasCameraPermission, tracker, lifecycleOwner) {
        val activeTracker = tracker
        if (!hasCameraPermission || activeTracker == null) {
            onDispose { }
        } else {
            val executor: ExecutorService = Executors.newSingleThreadExecutor()
            var isDisposed = false
            var provider: ProcessCameraProvider? = null
            var analysis: ImageAnalysis? = null
            val future = ProcessCameraProvider.getInstance(context)
            future.addListener({
                if (isDisposed) return@addListener
                runCatching {
                    provider = future.get()
                    analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        // Face tracking does not need full-resolution frames. Keeping this
                        // bounded avoids large per-frame bitmap allocations on older devices.
                        .setTargetResolution(Size(640, 480))
                        .build()
                        .also { useCase ->
                            useCase.setAnalyzer(executor, activeTracker)
                            val cameraProvider = provider ?: error("Camera provider is unavailable.")
                            analysis = useCase
                            cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_FRONT_CAMERA,
                                useCase
                            )
                        }
                    cameraError = null
                }.onFailure {
                    analysis?.clearAnalyzer()
                    analysis?.let { useCase -> provider?.unbind(useCase) }
                    executor.shutdown()
                    cameraError = it.message ?: "Unable to open the front camera."
                }
            }, ContextCompat.getMainExecutor(context))

            onDispose {
                isDisposed = true
                analysis?.clearAnalyzer()
                analysis?.let { provider?.unbind(it) }
                executor.shutdownNow()
            }
        }
    }

    val trackerState = tracker?.state?.collectAsStateWithLifecycle()
    val faceState = trackerState?.value ?: FaceTrackingState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF14182D), Color(0xFF070910))))
    ) {
        if (hasCameraPermission) {
            when {
                startupError != null -> CameraPermissionPanel(
                    message = "Face tracking couldn't start: $startupError",
                    primaryButtonLabel = "Retry",
                    onPrimaryAction = {
                        startupError = null
                        trackerRetry++
                    },
                    showSettingsAction = false,
                    onOpenSettings = {}
                )
                tracker != null -> AnimojiScene(faceState = faceState, modifier = Modifier.fillMaxSize())
                else -> BrandedLoadingScreen(message = "Preparing your live avatar…")
            }
        } else {
            CameraPermissionPanel(
                message = when {
                    permissionBlocked -> "Camera access is blocked. Enable it in Android Settings to use Live Animoji."
                    shouldShowPermissionRationale -> "Camera access is needed to track your expressions and animate the avatar."
                    else -> "Allow camera access to animate your avatar."
                },
                primaryButtonLabel = if (permissionBlocked) "Open settings" else "Enable camera",
                onPrimaryAction = {
                    if (permissionBlocked) {
                        val settingsIntent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null)
                        )
                        context.startActivity(settingsIntent)
                    } else {
                        hasRequestedCameraPermission = true
                        permissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                },
                showSettingsAction = !permissionBlocked && hasRequestedCameraPermission && !hasCameraPermission,
                onOpenSettings = {
                    val settingsIntent = Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null)
                    )
                    context.startActivity(settingsIntent)
                }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("LIVE ANIMOJI", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
                    Text("Your expressions, brought to life", color = Color.White.copy(alpha = 0.68f), fontSize = 12.sp)
                }
            }
        }

        if (hasCameraPermission && startupError == null) {
            TrackingStatus(
                isFaceDetected = faceState.isFaceDetected,
                detail = cameraError ?: faceState.errorMessage,
                modifier = Modifier.align(Alignment.BottomCenter).padding(20.dp)
            )
        }
    }
}

@Composable
private fun CameraPermissionPanel(
    message: String,
    primaryButtonLabel: String,
    onPrimaryAction: () -> Unit,
    showSettingsAction: Boolean,
    onOpenSettings: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = Color(0xFFE0B65B), modifier = Modifier.padding(bottom = 14.dp))
        Text(message, color = Color.White, fontSize = 15.sp)
        Button(onClick = onPrimaryAction, modifier = Modifier.padding(top = 16.dp)) { Text(primaryButtonLabel) }
        if (showSettingsAction) {
            TextButton(onClick = onOpenSettings) { Text("Open app settings") }
        }
    }
}

private fun Context.shouldShowCameraPermissionRationale(): Boolean {
    val activity = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
    return activity?.let {
        ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.CAMERA)
    } ?: false
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun TrackingStatus(isFaceDetected: Boolean, detail: String?, modifier: Modifier = Modifier) {
    val tc = TrumpTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = Color(0xE6141721),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.13f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Face, contentDescription = null, tint = if (isFaceDetected) Color(0xFF7FE0B0) else tc.gold)
            Column {
                Text(
                    text = if (isFaceDetected) "Face tracking active" else detail ?: "Center your face in the camera",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text("Camera processing stays on this device", color = Color.White.copy(alpha = 0.62f), fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun AnimojiScene(faceState: FaceTrackingState, modifier: Modifier = Modifier) {
    SceneView(modifier = modifier) {
        val modelInstance = rememberModelInstance(modelLoader, "models/avatar.glb")
        if (modelInstance != null) {
            val pose = headPose(faceState.transformationMatrix)
            val position = remember(pose.x, pose.y) { Position(x = pose.x, y = pose.y, z = 0f) }
            val rotation = remember(pose.pitch, pose.yaw, pose.roll) {
                Rotation(x = pose.pitch, y = pose.yaw, z = pose.roll)
            }
            SideEffect { applyBlendshapes(modelInstance, faceState.blendshapes) }
            ModelNode(
                modelInstance = modelInstance,
                scaleToUnits = 1.05f,
                position = position,
                rotation = rotation,
                autoAnimate = false
            )
        }
    }
}

private data class AvatarPose(val x: Float, val y: Float, val pitch: Float, val yaw: Float, val roll: Float)

private fun headPose(matrix: FloatArray?): AvatarPose {
    if (matrix == null || matrix.size < 16) return AvatarPose(0f, 0f, 0f, 0f, 0f)
    val pitch = Math.toDegrees(asin((-matrix[9]).coerceIn(-1f, 1f).toDouble())).toFloat()
    val yaw = Math.toDegrees(atan2(matrix[8].toDouble(), matrix[10].toDouble())).toFloat()
    val roll = Math.toDegrees(atan2(matrix[1].toDouble(), matrix[5].toDouble())).toFloat()
    val x = (-matrix[12] * 0.001f).coerceIn(-0.28f, 0.28f)
    val y = (matrix[13] * 0.001f).coerceIn(-0.28f, 0.28f)
    // Mirror head motion so the front-facing avatar behaves like a selfie.
    return AvatarPose(x, y, pitch, -yaw, -roll)
}

private fun applyBlendshapes(instance: FilamentInstance, scores: Map<String, Float>) {
    val renderableManager = instance.engine.renderableManager
    instance.entities.forEach { entity ->
        if (!renderableManager.hasComponent(entity)) return@forEach
        val renderable = renderableManager.getInstance(entity)
        val targetCount = renderableManager.getMorphTargetCount(renderable)
        if (targetCount == 0) return@forEach
        val weights = FloatArray(targetCount) { index ->
            val targetName = ARKitBlendshapeNames.getOrNull(index)
            if (targetName == null) 0f else scores[targetName]?.coerceIn(0f, 1f) ?: 0f
        }
        renderableManager.setMorphWeights(renderable, weights, 0)
    }
}

/** Target order matches `models/avatar.glb` and the 52 MediaPipe ARKit-compatible categories. */
private val ARKitBlendshapeNames = listOf(
    "browDownLeft", "browDownRight", "browInnerUp", "browOuterUpLeft", "browOuterUpRight",
    "cheekPuff", "cheekSquintLeft", "cheekSquintRight", "eyeBlinkLeft", "eyeBlinkRight",
    "eyeLookDownLeft", "eyeLookDownRight", "eyeLookInLeft", "eyeLookInRight", "eyeLookOutLeft", "eyeLookOutRight",
    "eyeLookUpLeft", "eyeLookUpRight", "eyeSquintLeft", "eyeSquintRight", "eyeWideLeft", "eyeWideRight",
    "jawForward", "jawLeft", "jawOpen", "jawRight", "mouthClose", "mouthDimpleLeft", "mouthDimpleRight",
    "mouthFrownLeft", "mouthFrownRight", "mouthFunnel", "mouthLeft", "mouthLowerDownLeft", "mouthLowerDownRight",
    "mouthPressLeft", "mouthPressRight", "mouthPucker", "mouthRight", "mouthRollLower", "mouthRollUpper",
    "mouthShrugLower", "mouthShrugUpper", "mouthSmileLeft", "mouthSmileRight", "mouthStretchLeft", "mouthStretchRight",
    "mouthUpperUpLeft", "mouthUpperUpRight", "noseSneerLeft", "noseSneerRight", "tongueOut"
)
