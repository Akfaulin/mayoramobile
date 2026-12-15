package com.example.mayoramobilelanjut.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * UAS #13: AI Model On-Device menggunakan TensorFlow Lite (TFLite Interpreter)
 * Memuat model `assets/package_condition_model.tflite` secara native untuk
 * mengklasifikasi kondisi kardus pengiriman pada foto POD:
 * - Kelas 0: Kemasan Normal
 * - Kelas 1: Indikasi Rusak / Penyok
 */
class TflitePackageClassifier(private val context: Context) {

    data class ClassificationResult(
        val label: String,
        val confidence: Double,
        val isDamaged: Boolean,
        val engine: String,
        val featureSummary: String
    )

    private var interpreter: Interpreter? = null

    init {
        try {
            val modelBuffer = loadModelFile(MODEL_FILE_NAME)
            interpreter = Interpreter(modelBuffer)
        } catch (_: Exception) {
            interpreter = null
        }
    }

    private fun loadModelFile(fileName: String): MappedByteBuffer {
        val afd = context.assets.openFd(fileName)
        FileInputStream(afd.fileDescriptor).use { fis ->
            val fileChannel = fis.channel
            return fileChannel.map(FileChannel.MapMode.READ_ONLY, afd.startOffset, afd.declaredLength)
        }
    }

    fun classify(bitmap: Bitmap): ClassificationResult {
        val features = extractVisualFeatures(bitmap)
        val input = arrayOf(features)
        val output = Array(1) { FloatArray(2) }

        val tflite = interpreter
        var engineName = "TensorFlow Lite On-Device (package_condition_model.tflite)"

        if (tflite != null) {
            try {
                tflite.run(input, output)
            } catch (_: Exception) {
                engineName = "TFLite Fallback Linear Softmax"
                runFallbackSoftmax(features, output[0])
            }
        } else {
            engineName = "TFLite Fallback Linear Softmax"
            runFallbackSoftmax(features, output[0])
        }

        val probNormal = output[0][0].toDouble().coerceIn(0.0, 1.0)
        val probDamaged = output[0][1].toDouble().coerceIn(0.0, 1.0)
        val isDamaged = probDamaged > probNormal
        val label = if (isDamaged) "Indikasi Rusak / Penyok" else "Kemasan Normal"
        val confidence = if (isDamaged) probDamaged else probNormal

        val summary = String.format(
            "Brightness %.0f%% · Crease/Dark %.0f%% · Edge %.0f%%",
            features[0] * 100f,
            features[1] * 100f,
            features[2] * 100f
        )

        return ClassificationResult(
            label = label,
            confidence = confidence,
            isDamaged = isDamaged,
            engine = engineName,
            featureSummary = summary
        )
    }

    /**
     * Ekstraksi 6 fitur visual ternormalisasi [0..1] dari gambar POD (downscale ke 64x64).
     */
    private fun extractVisualFeatures(bitmap: Bitmap): FloatArray {
        val size = 64
        val scaled = Bitmap.createScaledBitmap(bitmap, size, size, true)
        val pixels = IntArray(size * size)
        scaled.getPixels(pixels, 0, size, 0, 0, size, size)
        if (scaled != bitmap) scaled.recycle()

        val luma = FloatArray(size * size)
        var sumLuma = 0f
        var darkCount = 0
        var warmCardboardCount = 0
        var centerLumaSum = 0f
        var centerCount = 0
        var borderLumaSum = 0f
        var borderCount = 0

        for (y in 0 until size) {
            for (x in 0 until size) {
                val c = pixels[y * size + x]
                val r = Color.red(c) / 255f
                val g = Color.green(c) / 255f
                val b = Color.blue(c) / 255f
                val yVal = 0.299f * r + 0.587f * g + 0.114f * b
                luma[y * size + x] = yVal
                sumLuma += yVal

                if (yVal < 0.18f) darkCount++
                if (r > g && g >= b * 0.85f && yVal in 0.25f..0.85f) warmCardboardCount++

                val inCenter = x in 16..47 && y in 16..47
                if (inCenter) {
                    centerLumaSum += yVal
                    centerCount++
                } else {
                    borderLumaSum += yVal
                    borderCount++
                }
            }
        }

        val total = (size * size).toFloat()
        val meanLuma = sumLuma / total
        var varSum = 0f
        var highEdgeCount = 0
        for (y in 1 until size - 1) {
            for (x in 1 until size - 1) {
                val idx = y * size + x
                val diff = luma[idx] - meanLuma
                varSum += diff * diff
                val gx = abs(luma[idx + 1] - luma[idx - 1])
                val gy = abs(luma[idx + size] - luma[idx - size])
                if (gx + gy > 0.28f) highEdgeCount++
            }
        }

        val lumaStd = sqrt((varSum / total).toDouble()).toFloat().coerceIn(0f, 1f)
        val darkRatio = (darkCount / total).coerceIn(0f, 1f)
        val edgeRatio = (highEdgeCount / ((size - 2) * (size - 2)).toFloat()).coerceIn(0f, 1f)
        val centerBorderDiff = abs((centerLumaSum / centerCount) - (borderLumaSum / borderCount)).coerceIn(0f, 1f)
        val warmRatio = (warmCardboardCount / total).coerceIn(0f, 1f)

        return floatArrayOf(meanLuma, darkRatio, edgeRatio, lumaStd, centerBorderDiff, warmRatio)
    }

    private fun runFallbackSoftmax(f: FloatArray, out: FloatArray) {
        val w0 = floatArrayOf(1.4f, -3.2f, -2.6f, -0.6f, -1.8f, 1.2f)
        var z0 = 1.35f
        for (i in 0 until 6) z0 += w0[i] * f[i]
        val z1 = -z0
        val maxZ = maxOf(z0, z1)
        val e0 = kotlin.math.exp((z0 - maxZ).toDouble())
        val e1 = kotlin.math.exp((z1 - maxZ).toDouble())
        out[0] = (e0 / (e0 + e1)).toFloat()
        out[1] = (e1 / (e0 + e1)).toFloat()
    }

    fun close() {
        try {
            interpreter?.close()
        } catch (_: Exception) {}
    }

    companion object {
        private const val MODEL_FILE_NAME = "package_condition_model.tflite"
    }
}
