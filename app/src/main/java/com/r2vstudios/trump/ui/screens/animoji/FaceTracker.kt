package com.r2vstudios.trump.ui.screens.animoji

import android.content.Context
import android.os.SystemClock
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mediapipe.framework.image.ByteBufferImageBuilder
import com.google.mediapipe.framework.image.MPImage
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.ImageProcessingOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarker
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarkerResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

data class FaceTrackingState(
    val isFaceDetected: Boolean = false,
    val blendshapes: Map<String, Float> = emptyMap(),
    /** Column-major 4x4 transform emitted by MediaPipe. */
    val transformationMatrix: FloatArray? = null,
    val errorMessage: String? = null
)

/** CameraX analyzer and MediaPipe live-stream tracker. Call close() when the screen leaves. */
class FaceTracker(context: Context) : ImageAnalysis.Analyzer, AutoCloseable {
    private val _state = MutableStateFlow(FaceTrackingState())
    val state: StateFlow<FaceTrackingState> = _state.asStateFlow()
    private val timestamp = AtomicLong(0L)
    private val pendingFrames = AtomicInteger(0)
    private val outstandingImages = ConcurrentHashMap<Long, MPImage>()
    private val landmarker: FaceLandmarker

    init {
        val options = FaceLandmarker.FaceLandmarkerOptions.builder()
            .setBaseOptions(
                BaseOptions.builder()
                    .setModelAssetPath("face_landmarker.task")
                    .build()
            )
            .setRunningMode(RunningMode.LIVE_STREAM)
            .setNumFaces(1)
            .setOutputFaceBlendshapes(true)
            .setOutputFacialTransformationMatrixes(true)
            .setResultListener { result, _ -> onResult(result) }
            .setErrorListener { error ->
                _state.value = _state.value.copy(errorMessage = error.message ?: "Face tracking failed.")
                releaseOutstandingImages()
            }
            .build()
        landmarker = FaceLandmarker.createFromOptions(context.applicationContext, options)
    }

    override fun analyze(image: ImageProxy) {
        // MediaPipe runs asynchronously. Bound retained frame memory if inference falls
        // behind the camera, even though CameraX itself keeps only the latest frame.
        if (pendingFrames.incrementAndGet() > MAX_PENDING_FRAMES) {
            pendingFrames.decrementAndGet()
            image.close()
            return
        }
        var mpImage: MPImage? = null
        var frameTimestamp = 0L
        try {
            // Pass a compact RGBA ByteBuffer to MediaPipe. This avoids both the rejected
            // YUV MediaImage path and Bitmap JNI path implicated by the device backtrace.
            val rgbaBuffer = copyRgbaPlane(image)
            mpImage = ByteBufferImageBuilder(
                rgbaBuffer,
                image.width,
                image.height,
                MPImage.IMAGE_FORMAT_RGBA
            ).build()
            frameTimestamp = timestamp.updateAndGet { maxOf(SystemClock.uptimeMillis(), it + 1L) }
            outstandingImages[frameTimestamp] = mpImage
            val processingOptions = ImageProcessingOptions.builder()
                .setRotationDegrees(image.imageInfo.rotationDegrees)
                .build()
            landmarker.detectAsync(mpImage, processingOptions, frameTimestamp)
        } catch (error: Throwable) {
            if (frameTimestamp != 0L) {
                releaseImage(frameTimestamp)
            } else {
                pendingFrames.decrementAndGet()
                mpImage?.close()
            }
            _state.value = _state.value.copy(errorMessage = error.message ?: "Unable to process camera frame.")
        } finally {
            image.close()
        }
    }

    private fun onResult(result: FaceLandmarkerResult) {
        val blendshapes = result.faceBlendshapes()
            .orElse(emptyList())
            .firstOrNull()
            .orEmpty()
            .associate { category -> category.categoryName() to category.score() }
        val matrix = result.facialTransformationMatrixes()
            .orElse(emptyList())
            .firstOrNull()
            ?.copyOf()
        _state.value = FaceTrackingState(
            isFaceDetected = result.faceLandmarks().isNotEmpty(),
            blendshapes = blendshapes,
            transformationMatrix = matrix
        )
        releaseImage(result.timestampMs())
    }

    private fun releaseImage(timestampMs: Long) {
        outstandingImages.remove(timestampMs)?.let { image ->
            image.close()
            pendingFrames.decrementAndGet()
        }
    }

    private fun releaseOutstandingImages() {
        outstandingImages.keys.toList().forEach(::releaseImage)
    }

    override fun close() {
        landmarker.close()
        releaseOutstandingImages()
    }

    private companion object {
        const val MAX_PENDING_FRAMES = 2
    }

    private fun copyRgbaPlane(image: ImageProxy): ByteBuffer {
        val plane = image.planes.firstOrNull() ?: error("CameraX returned no RGBA image plane.")
        val source = plane.buffer.duplicate()
        val width = image.width
        val height = image.height
        val pixelStride = plane.pixelStride
        val rowStride = plane.rowStride
        require(pixelStride >= 4) { "CameraX RGBA plane has an invalid pixel stride: $pixelStride" }

        val rgba = ByteBuffer.allocateDirect(width * height * 4)
        val baseOffset = source.position()
        for (y in 0 until height) {
            for (x in 0 until width) {
                val pixelOffset = baseOffset + y * rowStride + x * pixelStride
                require(pixelOffset + 4 <= source.limit()) { "CameraX returned an incomplete RGBA row." }
                source.position(pixelOffset)
                rgba.put(source.get())
                rgba.put(source.get())
                rgba.put(source.get())
                rgba.put(source.get())
            }
        }
        rgba.flip()
        return rgba
    }
}
