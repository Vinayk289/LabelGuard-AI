package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.example.model.PackagingSlot
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.max

private const val TAG = "PackagingOcrExtractor"
private const val OCR_MAX_BITMAP_DIM = 1920
internal const val DEFAULT_MAX_OCR_CHARS = 6_000

class EmptyOcrTextException(message: String) : IllegalStateException(message)

interface OcrTextExtractor {
    suspend fun extractCompactText(images: Map<PackagingSlot, String>): String
}

class PackagingOcrExtractor(
    private val context: Context
) : OcrTextExtractor {

    override suspend fun extractCompactText(images: Map<PackagingSlot, String>): String {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            val slotTexts = linkedMapOf<PackagingSlot, String>()
            for (slot in PackagingSlot.entries) {
                val pathOrUri = images[slot] ?: continue
                val inputImage = withContext(Dispatchers.IO) {
                    loadInputImage(pathOrUri)
                } ?: continue

                val recognizedText = recognizer.process(inputImage).awaitResult().text
                if (recognizedText.isNotBlank()) {
                    slotTexts[slot] = recognizedText
                }
            }

            val merged = compactAndMergeOcrText(slotTexts)
            if (merged.isBlank()) {
                throw EmptyOcrTextException(
                    "No readable text was detected by on-device OCR. Ensure bright lighting and sharp focus on the label, then retry or use the Sample Biscuit Demo."
                )
            }
            return merged
        } finally {
            recognizer.close()
        }
    }

    private fun loadInputImage(pathOrUri: String): InputImage? {
        return try {
            val resolvedUri: Uri? = when {
                pathOrUri.startsWith("content://") || pathOrUri.startsWith("file://") -> Uri.parse(pathOrUri)
                else -> {
                    val file = File(pathOrUri)
                    if (file.exists()) Uri.fromFile(file) else null
                }
            }

            if (resolvedUri != null) {
                try {
                    return InputImage.fromFilePath(context, resolvedUri)
                } catch (e: Exception) {
                    Log.w(TAG, "InputImage.fromFilePath failed for $pathOrUri; falling back to bitmap decode", e)
                }
            }

            val bitmap = loadScaledBitmap(pathOrUri) ?: return null
            InputImage.fromBitmap(bitmap, 0)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to prepare InputImage for $pathOrUri", e)
            null
        }
    }

    private fun loadScaledBitmap(pathOrUri: String): Bitmap? {
        return try {
            val rawBytes: ByteArray = if (pathOrUri.startsWith("content://") || pathOrUri.startsWith("file://")) {
                val uri = Uri.parse(pathOrUri)
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            } else {
                val file = File(pathOrUri)
                if (file.exists()) file.readBytes() else null
            } ?: return null

            if (rawBytes.isEmpty()) return null

            val boundsOptions = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOptions)
            if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) return null

            var sampleSize = 1
            while ((boundsOptions.outWidth / sampleSize) > OCR_MAX_BITMAP_DIM * 2 ||
                (boundsOptions.outHeight / sampleSize) > OCR_MAX_BITMAP_DIM * 2
            ) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val sampled = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOptions)
                ?: return null

            val longest = max(sampled.width, sampled.height)
            if (longest > OCR_MAX_BITMAP_DIM) {
                val ratio = OCR_MAX_BITMAP_DIM.toFloat() / longest.toFloat()
                Bitmap.createScaledBitmap(
                    sampled,
                    (sampled.width * ratio).toInt().coerceAtLeast(1),
                    (sampled.height * ratio).toInt().coerceAtLeast(1),
                    true
                ).also {
                    if (it !== sampled) sampled.recycle()
                }
            } else {
                sampled
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error decoding bitmap from $pathOrUri", e)
            null
        }
    }

    private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { continuation ->
        addOnSuccessListener { result ->
            if (continuation.isActive) {
                continuation.resume(result)
            }
        }
        addOnFailureListener { exception ->
            if (continuation.isActive) {
                continuation.resumeWithException(exception)
            }
        }
        addOnCanceledListener {
            continuation.cancel()
        }
    }

    companion object {
        private val multiWhitespaceRegex = Regex("""[ \t\u00A0]+""")

        /**
         * Normalizes whitespace, removes duplicate OCR lines across multi-angle shots,
         * and enforces a hard character budget to minimize Groq API latency and token usage.
         */
        internal fun compactAndMergeOcrText(
            slotTexts: Map<PackagingSlot, String>,
            maxTotalChars: Int = DEFAULT_MAX_OCR_CHARS
        ): String {
            if (slotTexts.isEmpty() || maxTotalChars <= 0) return ""

            val seenNormalizedLines = HashSet<String>()
            val sections = mutableListOf<String>()

            for (slot in PackagingSlot.entries) {
                val raw = slotTexts[slot] ?: continue
                val cleanedLines = raw.lineSequence()
                    .map { line -> line.replace(multiWhitespaceRegex, " ").trim() }
                    .filter { line -> line.isNotEmpty() }
                    .filter { line ->
                        val dedupKey = line.lowercase()
                        if (dedupKey.length >= 6) {
                            seenNormalizedLines.add(dedupKey)
                        } else {
                            true
                        }
                    }
                    .toList()

                if (cleanedLines.isNotEmpty()) {
                    sections.add("[${slot.name}]\n${cleanedLines.joinToString("\n")}")
                }
            }

            if (sections.isEmpty()) return ""
            val combined = sections.joinToString("\n\n")
            return if (combined.length <= maxTotalChars) {
                combined
            } else {
                combined.take(maxTotalChars).trimEnd()
            }
        }
    }
}
