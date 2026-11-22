package com.jadwalkuliahku.app.domain.parser

import com.jadwalkuliahku.app.domain.model.CourseCandidate

class ScheduleTextParser {

    private val dayKeywords = mapOf(
        "senin" to 1, "sen" to 1, "sn" to 1, "monday" to 1, "mon" to 1,
        "selasa" to 2, "sel" to 2, "sl" to 2, "tuesday" to 2, "tue" to 2,
        "rabu" to 3, "rab" to 3, "rb" to 3, "wednesday" to 3, "wed" to 3,
        "kamis" to 4, "kam" to 4, "km" to 4, "thursday" to 4, "thu" to 4,
        "jumat" to 5, "jum'at" to 5, "jum" to 5, "jm" to 5, "friday" to 5, "fri" to 5,
        "sabtu" to 6, "sab" to 6, "sb" to 6, "saturday" to 6, "sat" to 6,
        "minggu" to 7, "min" to 7, "mg" to 7, "sunday" to 7, "sun" to 7
    )

    private val timeRangeRegex = Regex(
        """(?:\b|T)(\d{1,2})[:.](\d{2})\s*(?:-|–|—|s/?d|to)\s*(\d{1,2})[:.](\d{2})\b""",
        RegexOption.IGNORE_CASE
    )

    private val onlineKeywordsRegex = Regex(
        """\b(?:online|daring|zoom|google\s*meet|teams|webex|vclass|kuliah\s*daring)\b""",
        RegexOption.IGNORE_CASE
    )

    private val fillerWordsRegex = Regex(
        """\b(?:via|pada|di|kuliah)\b""",
        RegexOption.IGNORE_CASE
    )

    private val roomPrefixRegex = Regex(
        """\b(?:Ruang|R\.|Lab|Laboratorium|Gedung|Gd\.|Hall)\s*[A-Za-z0-9.\- /]+""",
        RegexOption.IGNORE_CASE
    )

    private val metadataTokensRegex = Regex(
        """\b(?:No|Kode|Mata\s*Kuliah|SKS|Hari|Jam|Ruangan|Kelas|Dosen|WIB|WITA|WIT)\b""",
        RegexOption.IGNORE_CASE
    )

    fun parse(rawText: String): List<CourseCandidate> {
        if (rawText.isBlank()) return emptyList()

        val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return emptyList()

        val results = mutableListOf<CourseCandidate>()

        // Check if tabular/single lines exist
        for (line in lines) {
            val candidate = parseSingleLine(line)
            if (candidate != null) {
                results.add(candidate)
            }
        }

        if (results.isNotEmpty()) {
            return results
        }

        // If no single-line matched, attempt multi-line block parsing
        return parseMultiLineBlocks(lines)
    }

    private fun parseSingleLine(line: String): CourseCandidate? {
        val timeMatch = timeRangeRegex.find(line) ?: return null
        val (startH, startM, endH, endM) = timeMatch.destructured
        val startMinutes = startH.toInt() * 60 + startM.toInt()
        val endMinutes = endH.toInt() * 60 + endM.toInt()

        if (startMinutes !in 0..1439 || endMinutes !in 0..1439 || endMinutes <= startMinutes) {
            return null
        }

        val dayOfWeek = findDayOfWeek(line) ?: return null

        val isOffline = !onlineKeywordsRegex.containsMatchIn(line)

        // Find room if any
        val roomMatch = roomPrefixRegex.find(line)
        val rawRoom = roomMatch?.value?.trim()

        // Extract title
        var cleaned = line
        cleaned = cleaned.replace(timeMatch.value, " ")
        if (rawRoom != null) {
            cleaned = cleaned.replace(rawRoom, " ")
        }
        cleaned = cleaned.replace(onlineKeywordsRegex, " ")
        cleaned = cleaned.replace(fillerWordsRegex, " ")
        cleaned = cleaned.replace(Regex("""\b(?:WIB|WITA|WIT)\b""", RegexOption.IGNORE_CASE), " ")

        // Remove the detected day tokens
        for (dayWord in dayKeywords.keys) {
            cleaned = cleaned.replace(Regex("""\b$dayWord\b[.,]?""", RegexOption.IGNORE_CASE), " ")
        }

        // Split by table delimiters if present, otherwise treat remaining text as course name
        val hasDelimiters = cleaned.contains("\t") || cleaned.contains("|") || cleaned.contains(";")
        val courseName = if (hasDelimiters) {
            val tokens = cleaned.split(Regex("""[\t|;]+"""))
                .map { it.trim() }
                .filter { token ->
                    token.isNotBlank() &&
                            !token.matches(Regex("""^\d+$""")) &&
                            !token.matches(Regex("""^[A-Z]{2,4}\d{3,5}$""")) &&
                            !metadataTokensRegex.matches(token)
                }
            tokens.firstOrNull { it.length > 2 }
        } else {
            cleaned.replace(Regex("""\s+"""), " ").trim().takeIf { it.length > 2 }
        } ?: return null

        return CourseCandidate(
            courseName = courseName.trim(),
            room = rawRoom,
            dayOfWeek = dayOfWeek,
            startTimeMinutes = startMinutes,
            endTimeMinutes = endMinutes,
            isOfflineClass = isOffline
        )
    }

    private fun parseMultiLineBlocks(lines: List<String>): List<CourseCandidate> {
        val candidates = mutableListOf<CourseCandidate>()
        var currentDay: Int? = null
        var currentStartTime: Int? = null
        var currentEndTime: Int? = null
        var currentTitle: String? = null
        var currentRoom: String? = null
        var currentIsOffline = true

        fun flushCandidate() {
            val day = currentDay
            val start = currentStartTime
            val end = currentEndTime
            val title = currentTitle
            if (day != null && start != null && end != null && !title.isNullOrBlank()) {
                candidates.add(
                    CourseCandidate(
                        courseName = title.trim(),
                        room = currentRoom,
                        dayOfWeek = day,
                        startTimeMinutes = start,
                        endTimeMinutes = end,
                        isOfflineClass = currentIsOffline
                    )
                )
            }
            currentDay = null
            currentStartTime = null
            currentEndTime = null
            currentTitle = null
            currentRoom = null
            currentIsOffline = true
        }

        for (line in lines) {
            val detectedDay = findDayOfWeek(line)
            val timeMatch = timeRangeRegex.find(line)

            if (detectedDay != null && timeMatch == null && currentDay == null) {
                currentDay = detectedDay
                continue
            }

            if (timeMatch != null) {
                val (startH, startM, endH, endM) = timeMatch.destructured
                currentStartTime = startH.toInt() * 60 + startM.toInt()
                currentEndTime = endH.toInt() * 60 + endM.toInt()
                if (detectedDay != null) {
                    currentDay = detectedDay
                }
                continue
            }

            if (onlineKeywordsRegex.containsMatchIn(line)) {
                currentIsOffline = false
            }

            val roomMatch = roomPrefixRegex.find(line)
            if (roomMatch != null) {
                currentRoom = roomMatch.value.trim()
                val rem = line.replace(roomMatch.value, "").trim()
                if (rem.length > 2 && currentTitle == null) {
                    currentTitle = rem
                }
                continue
            }

            if (currentTitle == null && line.length > 2 && !metadataTokensRegex.containsMatchIn(line)) {
                currentTitle = line
            } else if (currentDay != null && currentStartTime != null && currentTitle != null) {
                flushCandidate()
                if (detectedDay != null) {
                    currentDay = detectedDay
                }
            }
        }

        flushCandidate()
        return candidates
    }

    private fun findDayOfWeek(text: String): Int? {
        val words = text.lowercase().split(Regex("""[^a-z0-9']+"""))
        for (word in words) {
            val day = dayKeywords[word]
            if (day != null) return day
        }
        return null
    }
}
