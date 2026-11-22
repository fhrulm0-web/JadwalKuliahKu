package com.jadwalkuliahku.app.domain.parser

import com.jadwalkuliahku.app.domain.model.CourseCandidate
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

class ScheduleDeduplicationEngine {

    companion object {
        private const val MAX_TIME_TOLERANCE_MINUTES = 15
        private const val MIN_NAME_SIMILARITY = 0.75
    }

    fun deduplicateAndMerge(candidates: List<CourseCandidate>): List<CourseCandidate> {
        val mergedList = mutableListOf<CourseCandidate>()

        for (candidate in candidates) {
            val existingMatchIndex = mergedList.indexOfFirst { existing ->
                isSameCourse(existing, candidate)
            }

            if (existingMatchIndex >= 0) {
                val existing = mergedList[existingMatchIndex]
                mergedList[existingMatchIndex] = mergeAttributes(existing, candidate)
            } else {
                mergedList.add(candidate)
            }
        }

        return mergedList.sortedWith(compareBy({ it.dayOfWeek }, { it.startTimeMinutes }))
    }

    private fun isSameCourse(a: CourseCandidate, b: CourseCandidate): Boolean {
        if (a.dayOfWeek != b.dayOfWeek) return false

        val startTimeDiff = abs(a.startTimeMinutes - b.startTimeMinutes)
        val endTimeDiff = abs(a.endTimeMinutes - b.endTimeMinutes)

        if (startTimeDiff > MAX_TIME_TOLERANCE_MINUTES || endTimeDiff > MAX_TIME_TOLERANCE_MINUTES) {
            return false
        }

        val similarity = calculateStringSimilarity(a.courseName, b.courseName)
        return similarity >= MIN_NAME_SIMILARITY
    }

    private fun mergeAttributes(a: CourseCandidate, b: CourseCandidate): CourseCandidate {
        val preferredName = if (b.courseName.length > a.courseName.length) b.courseName else a.courseName
        val preferredRoom = a.room?.takeIf { it.isNotBlank() } ?: b.room?.takeIf { it.isNotBlank() }
        val preferredIsOffline = a.isOfflineClass && b.isOfflineClass

        val preferredStart = min(a.startTimeMinutes, b.startTimeMinutes)
        val preferredEnd = max(a.endTimeMinutes, b.endTimeMinutes)

        return a.copy(
            courseName = preferredName,
            room = preferredRoom,
            startTimeMinutes = preferredStart,
            endTimeMinutes = preferredEnd,
            isOfflineClass = preferredIsOffline,
            isDuplicateMerged = true,
            mergedFromCount = a.mergedFromCount + b.mergedFromCount
        )
    }

    fun calculateStringSimilarity(s1: String, s2: String): Double {
        val n1 = s1.lowercase().replace(Regex("[^a-z0-9]"), "")
        val n2 = s2.lowercase().replace(Regex("[^a-z0-9]"), "")
        if (n1 == n2) return 1.0
        if (n1.isEmpty() || n2.isEmpty()) return 0.0

        if (n1.contains(n2) || n2.contains(n1)) {
            val shorter = min(n1.length, n2.length).toDouble()
            val longer = max(n1.length, n2.length).toDouble()
            return (shorter / longer).coerceAtLeast(0.80)
        }

        val distance = computeLevenshtein(n1, n2)
        val maxLen = max(n1.length, n2.length)
        return if (maxLen == 0) 1.0 else 1.0 - (distance.toDouble() / maxLen)
    }

    private fun computeLevenshtein(a: String, b: String): Int {
        val costs = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            costs[0] = i
            var nw = i - 1
            for (j in 1..b.length) {
                val cj = min(1 + min(costs[j], costs[j - 1]), if (a[i - 1] == b[j - 1]) nw else nw + 1)
                nw = costs[j]
                costs[j] = cj
            }
        }
        return costs[b.length]
    }
}
