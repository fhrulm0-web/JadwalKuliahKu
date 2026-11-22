package com.jadwalkuliahku.app.domain.parser

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.jadwalkuliahku.app.domain.model.CourseCandidate
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.math.abs

data class OcrLineItem(
    val text: String,
    val top: Int,
    val left: Int,
    val height: Int = 24
)

class ScheduleOcrParser(
    private val textParser: ScheduleTextParser = ScheduleTextParser()
) {

    suspend fun parseFromImageUri(
        context: Context,
        imageUri: Uri,
        sourceIndex: Int = 0
    ): List<CourseCandidate> {
        val visionText = processImageUri(context, imageUri) ?: return emptyList()
        val ocrLines = visionText.textBlocks.flatMap { block ->
            block.lines.mapNotNull { line ->
                val box = line.boundingBox
                if (box != null && line.text.isNotBlank()) {
                    OcrLineItem(
                        text = line.text.trim(),
                        top = box.top,
                        left = box.left,
                        height = box.height()
                    )
                } else null
            }
        }

        if (ocrLines.isNotEmpty()) {
            val fromClustered = parseFromClusteredLines(ocrLines, sourceIndex)
            if (fromClustered.isNotEmpty()) {
                return fromClustered
            }
        }

        return parseFromRawText(visionText.text, sourceIndex)
    }

    fun clusterTextLinesToTable(lines: List<OcrLineItem>): String {
        if (lines.isEmpty()) return ""

        val medianHeight = lines.map { it.height }.sorted().let { sorted ->
            if (sorted.isEmpty()) 24 else sorted[sorted.size / 2]
        }
        val dynamicThresholdPx = (medianHeight * 0.6).toInt().coerceIn(16, 64)

        val sortedByTop = lines.sortedBy { it.top }
        val rows = mutableListOf<MutableList<OcrLineItem>>()

        for (item in sortedByTop) {
            val matchingRow = rows.find { row ->
                val avgTop = row.map { it.top }.average()
                abs(item.top - avgTop) <= dynamicThresholdPx
            }

            if (matchingRow != null) {
                matchingRow.add(item)
            } else {
                rows.add(mutableListOf(item))
            }
        }

        rows.sortBy { row -> row.map { it.top }.average() }

        val sb = StringBuilder()
        for (row in rows) {
            val rowItemsSortedByLeft = row.sortedBy { it.left }
            val rowString = rowItemsSortedByLeft.joinToString("\t") { it.text }
            sb.appendLine(rowString)
        }

        return sb.toString()
    }

    fun parseFromClusteredLines(lines: List<OcrLineItem>, sourceIndex: Int = 0): List<CourseCandidate> {
        val tableString = clusterTextLinesToTable(lines)
        val candidates = textParser.parse(tableString)
        return candidates.map { it.copy(sourceIndex = sourceIndex) }
    }

    fun parseFromRawText(rawText: String, sourceIndex: Int = 0): List<CourseCandidate> {
        val candidates = textParser.parse(rawText)
        return candidates.map { it.copy(sourceIndex = sourceIndex) }
    }

    private suspend fun processImageUri(
        context: Context,
        imageUri: Uri
    ): com.google.mlkit.vision.text.Text? = suspendCancellableCoroutine { continuation ->
        try {
            val image = InputImage.fromFilePath(context, imageUri)
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    continuation.resume(visionText)
                }
                .addOnFailureListener {
                    continuation.resume(null)
                }
        } catch (_: Exception) {
            continuation.resume(null)
        }
    }
}
