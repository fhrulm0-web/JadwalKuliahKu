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
        """(?:\b|T)(\d{1,2})[:.](\d{2})\s*(?:-|–|—|s/?d|s\.d|to)\s*(\d{1,2})[:.](\d{2})(?:\s*(?:WIB|WITA|WIT))?\b""",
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
        """\b(?:Ruang|R\.|Lab|Laboratorium|Gedung|Gd\.|Hall|Kelas)\s*[A-Za-z0-9.\- /]+""",
        RegexOption.IGNORE_CASE
    )

    private val atRoomRegex = Regex(
        """@\s*([A-Za-z0-9.\- /]+)""",
        RegexOption.IGNORE_CASE
    )

    private val upperRoomRegex = Regex(
        """\b(?:LAB\s+[A-Za-z0-9.\- /]+|KELAS\s+[A-Za-z0-9.\- /]+)\b"""
    )

    private val academicTitlesRegex = Regex(
        """\b(?:Prof\.|Dr\.|Dra\.|Drs\.|Ir\.|M\.Kom|S\.Kom|M\.Cs|M\.T\.|S\.T\.|S\.ST|M\.Sc|Ph\.D|M\.Pd|S\.Pd|M\.Si|S\.Si)\b""",
        RegexOption.IGNORE_CASE
    )

    private val portalNoiseRegex = Regex(
        """\b(?:check_circle|Pertemuan\s+ke\s+\d+|Hadir\s*(?:\([^)]*\))?|Kehadiran\s+Belum\s+Tercatat|Total\s+SKS.*|Batas\s+SKS.*|SIAKAD|KRS)\b""",
        RegexOption.IGNORE_CASE
    )

    private val sksNoiseRegex = Regex(
        """\b\d+\s*SKS\b""",
        RegexOption.IGNORE_CASE
    )

    private val metadataTokensRegex = Regex(
        """\b(?:No|Kode|Mata\s*Kuliah|Nama\s*Kelas|SKS|Hari|Jam|Jadwal|Ruangan|Ruang|Kelas|Dosen|Dosen\s*Pengajar|Keterangan|WIB|WITA|WIT)\b""",
        RegexOption.IGNORE_CASE
    )

    fun parse(rawText: String): List<CourseCandidate> {
        if (rawText.isBlank()) return emptyList()

        val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return emptyList()

        // 1. Try Tabular KRS Strategy (Tab / Pipe / Semicolon separated table with header or @ room)
        val krsCandidates = parseKrsTable(lines)
        if (krsCandidates.isNotEmpty()) {
            return krsCandidates
        }

        // 2. Try Day-Grouped Card / Feed Strategy (Senin, 16 November 2026 ...)
        val cardCandidates = parseDayGroupedCards(lines)
        if (cardCandidates.isNotEmpty()) {
            return cardCandidates
        }

        // 3. Fallback to Line-by-Line heuristics
        val lineResults = mutableListOf<CourseCandidate>()
        for (line in lines) {
            val candidate = parseSingleLine(line)
            if (candidate != null) {
                lineResults.add(candidate)
            }
        }
        if (lineResults.isNotEmpty()) {
            return lineResults
        }

        // 4. Fallback to generic multi-line blocks
        return parseGenericMultiLineBlocks(lines)
    }

    private fun parseKrsTable(lines: List<String>): List<CourseCandidate> {
        val candidates = mutableListOf<CourseCandidate>()

        var courseNameColIdx = -1
        var scheduleColIdx = -1
        var dayColIdx = -1
        var timeColIdx = -1
        var roomColIdx = -1

        for (line in lines) {
            val hasDelimiter = line.contains("\t") || line.contains("|") || line.contains(";")
            if (!hasDelimiter) continue

            val tokens = line.split(Regex("""[\t|;]+""")).map { it.trim() }
            if (tokens.size < 2) continue

            // Check if this line is header row
            val isHeader = tokens.any { token ->
                token.equals("Mata Kuliah", ignoreCase = true) ||
                        token.equals("Nama Matakuliah", ignoreCase = true) ||
                        token.equals("MK", ignoreCase = true)
            }

            if (isHeader) {
                tokens.forEachIndexed { index, token ->
                    val lower = token.lowercase()
                    if (lower.contains("mata kuliah") || lower == "mk") courseNameColIdx = index
                    if (lower.contains("jadwal")) scheduleColIdx = index
                    if (lower.contains("hari")) dayColIdx = index
                    if (lower.contains("jam") || lower.contains("waktu")) timeColIdx = index
                    if (lower.contains("ruang") || lower.contains("ruangan")) roomColIdx = index
                }
                continue
            }

            // Skip footer summary lines like "Total SKS" or "Batas SKS"
            if (portalNoiseRegex.containsMatchIn(line)) continue

            var courseName: String? = null
            var dayOfWeek: Int? = null
            var startMinutes: Int? = null
            var endMinutes: Int? = null
            var room: String? = null
            var isOffline = true

            // If we have an explicit schedule column (e.g. "Kamis, 07:30 s.d 08:20 @ TI11")
            if (scheduleColIdx in tokens.indices) {
                val scheduleText = tokens[scheduleColIdx]
                val timeMatch = timeRangeRegex.find(scheduleText)
                if (timeMatch != null) {
                    val (sH, sM, eH, eM) = timeMatch.destructured
                    startMinutes = sH.toInt() * 60 + sM.toInt()
                    endMinutes = eH.toInt() * 60 + eM.toInt()
                    dayOfWeek = findDayOfWeek(scheduleText)

                    val atMatch = atRoomRegex.find(scheduleText)
                    if (atMatch != null) {
                        room = atMatch.groupValues[1].trim()
                    }
                    if (onlineKeywordsRegex.containsMatchIn(scheduleText)) {
                        isOffline = false
                    }
                }
            }

            // Fallback for time/day/room across row tokens
            if (startMinutes == null || dayOfWeek == null) {
                for (tok in tokens) {
                    val timeMatch = timeRangeRegex.find(tok)
                    if (timeMatch != null && startMinutes == null) {
                        val (sH, sM, eH, eM) = timeMatch.destructured
                        startMinutes = sH.toInt() * 60 + sM.toInt()
                        endMinutes = eH.toInt() * 60 + eM.toInt()
                    }
                    val foundDay = findDayOfWeek(tok)
                    if (foundDay != null && dayOfWeek == null) {
                        dayOfWeek = foundDay
                    }
                    val atMatch = atRoomRegex.find(tok)
                    if (atMatch != null && room == null) {
                        room = atMatch.groupValues[1].trim()
                    }
                    if (onlineKeywordsRegex.containsMatchIn(tok)) {
                        isOffline = false
                    }
                }
            }

            if (courseNameColIdx in tokens.indices) {
                courseName = tokens[courseNameColIdx].trim()
            } else {
                // Infer course name token
                val candidateTokens = tokens.filter { tok ->
                    tok.length > 2 &&
                            !tok.matches(Regex("""^\d+$""")) &&
                            !tok.matches(Regex("""^[A-Za-z0-9]{4,10}$""")) &&
                            !timeRangeRegex.containsMatchIn(tok) &&
                            findDayOfWeek(tok) == null &&
                            !roomPrefixRegex.matches(tok) &&
                            !upperRoomRegex.matches(tok) &&
                            !atRoomRegex.matches(tok) &&
                            !metadataTokensRegex.matches(tok) &&
                            !academicTitlesRegex.containsMatchIn(tok)
                }
                courseName = candidateTokens.firstOrNull()
            }

            if (room == null && roomColIdx in tokens.indices) {
                room = tokens[roomColIdx].trim().takeIf { it.isNotBlank() }
            }

            if (room == null) {
                // Check all tokens for room pattern
                for (tok in tokens) {
                    val atM = atRoomRegex.find(tok)
                    val pM = roomPrefixRegex.find(tok)
                    val uM = upperRoomRegex.find(tok)
                    val candidateRoom = atM?.groupValues?.get(1)?.trim() ?: pM?.value?.trim() ?: uM?.value?.trim()
                    if (candidateRoom != null) {
                        room = candidateRoom
                        break
                    }
                }
            }

            if (courseName != null && dayOfWeek != null && startMinutes != null && endMinutes != null && endMinutes > startMinutes) {
                val cleanedName = cleanCourseTitle(courseName)
                candidates.add(
                    CourseCandidate(
                        courseName = cleanedName,
                        room = room,
                        dayOfWeek = dayOfWeek,
                        startTimeMinutes = startMinutes,
                        endTimeMinutes = endMinutes,
                        isOfflineClass = isOffline
                    )
                )
            }
        }

        return candidates
    }

    private fun parseDayGroupedCards(lines: List<String>): List<CourseCandidate> {
        val candidates = mutableListOf<CourseCandidate>()
        var activeDay: Int? = null

        var currentTitle: String? = null
        var currentStartTime: Int? = null
        var currentEndTime: Int? = null
        var currentRoom: String? = null
        var currentIsOffline = true

        fun flushCurrentCandidate() {
            val day = activeDay
            val title = currentTitle
            val start = currentStartTime
            val end = currentEndTime

            if (day != null && title != null && start != null && end != null && end > start) {
                candidates.add(
                    CourseCandidate(
                        courseName = cleanCourseTitle(title),
                        room = currentRoom,
                        dayOfWeek = day,
                        startTimeMinutes = start,
                        endTimeMinutes = end,
                        isOfflineClass = currentIsOffline
                    )
                )
            }

            currentTitle = null
            currentStartTime = null
            currentEndTime = null
            currentRoom = null
            currentIsOffline = true
        }

        var i = 0
        while (i < lines.size) {
            val line = lines[i]

            // Check if line is a Day Header (e.g. "Senin, 16 November 2026" or "Senin")
            val isDayHeader = isDayHeaderLine(line)
            if (isDayHeader != null) {
                flushCurrentCandidate()
                activeDay = isDayHeader
                i++
                continue
            }

            // Skip portal noise
            if (portalNoiseRegex.containsMatchIn(line) || sksNoiseRegex.matches(line)) {
                i++
                continue
            }

            // Check if line contains a time range
            val timeMatch = timeRangeRegex.find(line)
            if (timeMatch != null) {
                // If we already have start time recorded, flush before starting new time
                if (currentStartTime != null && currentTitle != null) {
                    flushCurrentCandidate()
                }

                val (sH, sM, eH, eM) = timeMatch.destructured
                currentStartTime = sH.toInt() * 60 + sM.toInt()
                currentEndTime = eH.toInt() * 60 + eM.toInt()
                if (onlineKeywordsRegex.containsMatchIn(line)) {
                    currentIsOffline = false
                }
                i++
                continue
            }

            // Check for room patterns
            val atMatch = atRoomRegex.find(line)
            val prefixRoomMatch = roomPrefixRegex.find(line)
            val upperRoomMatch = upperRoomRegex.find(line)

            val matchedRoom = atMatch?.groupValues?.get(1)?.trim()
                ?: prefixRoomMatch?.value?.trim()
                ?: upperRoomMatch?.value?.trim()

            if (matchedRoom != null) {
                currentRoom = matchedRoom
                i++
                continue
            }

            // Check if line is a lecturer name (contains academic titles)
            if (academicTitlesRegex.containsMatchIn(line)) {
                i++
                continue
            }

            // If line is non-metadata text
            if (line.length > 2 && !metadataTokensRegex.containsMatchIn(line)) {
                // If previous course has title and time, this new text indicates the start of the next course
                if (currentTitle != null && currentStartTime != null) {
                    flushCurrentCandidate()
                }
                if (currentTitle == null) {
                    currentTitle = line
                }
                i++
                continue
            }

            i++
        }

        flushCurrentCandidate()
        return candidates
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
        val atMatch = atRoomRegex.find(line)
        val prefixRoomMatch = roomPrefixRegex.find(line)
        val upperRoomMatch = upperRoomRegex.find(line)

        val rawRoom = atMatch?.groupValues?.get(1)?.trim()
            ?: prefixRoomMatch?.value?.trim()
            ?: upperRoomMatch?.value?.trim()

        var cleaned = line
        cleaned = cleaned.replace(timeMatch.value, " ")
        if (rawRoom != null) {
            cleaned = cleaned.replace(rawRoom, " ")
        }
        cleaned = cleaned.replace("@", " ")
        cleaned = cleaned.replace(onlineKeywordsRegex, " ")
        cleaned = cleaned.replace(fillerWordsRegex, " ")
        cleaned = cleaned.replace(academicTitlesRegex, " ")
        cleaned = cleaned.replace(sksNoiseRegex, " ")
        cleaned = cleaned.replace(portalNoiseRegex, " ")
        cleaned = cleaned.replace(Regex("""\b(?:WIB|WITA|WIT)\b""", RegexOption.IGNORE_CASE), " ")

        // Remove detected day tokens
        for (dayWord in dayKeywords.keys) {
            cleaned = cleaned.replace(Regex("""\b$dayWord\b[.,]?""", RegexOption.IGNORE_CASE), " ")
        }

        val hasDelimiters = cleaned.contains("\t") || cleaned.contains("|") || cleaned.contains(";")
        val courseName = if (hasDelimiters) {
            val tokens = cleaned.split(Regex("""[\t|;]+"""))
                .map { it.trim() }
                .filter { token ->
                    token.isNotBlank() &&
                            !token.matches(Regex("""^\d+$""")) &&
                            !token.matches(Regex("""^[A-Za-z0-9]{4,10}$""")) &&
                            !metadataTokensRegex.matches(token)
                }
            tokens.firstOrNull { it.length > 2 }
        } else {
            cleaned.replace(Regex("""\s+"""), " ").trim().takeIf { it.length > 2 }
        } ?: return null

        return CourseCandidate(
            courseName = cleanCourseTitle(courseName),
            room = rawRoom,
            dayOfWeek = dayOfWeek,
            startTimeMinutes = startMinutes,
            endTimeMinutes = endMinutes,
            isOfflineClass = isOffline
        )
    }

    private fun parseGenericMultiLineBlocks(lines: List<String>): List<CourseCandidate> {
        val candidates = mutableListOf<CourseCandidate>()
        var activeDay: Int? = null
        var currentStartTime: Int? = null
        var currentEndTime: Int? = null
        var currentTitle: String? = null
        var currentRoom: String? = null
        var currentIsOffline = true

        fun flushCandidate() {
            val day = activeDay
            val start = currentStartTime
            val end = currentEndTime
            val title = currentTitle
            if (day != null && start != null && end != null && !title.isNullOrBlank() && end > start) {
                candidates.add(
                    CourseCandidate(
                        courseName = cleanCourseTitle(title),
                        room = currentRoom,
                        dayOfWeek = day,
                        startTimeMinutes = start,
                        endTimeMinutes = end,
                        isOfflineClass = currentIsOffline
                    )
                )
            }
            // Retain activeDay across courses under the same day header
            currentStartTime = null
            currentEndTime = null
            currentTitle = null
            currentRoom = null
            currentIsOffline = true
        }

        for (line in lines) {
            val dayHeader = isDayHeaderLine(line)
            if (dayHeader != null) {
                flushCandidate()
                activeDay = dayHeader
                continue
            }

            val detectedDay = findDayOfWeek(line)
            val timeMatch = timeRangeRegex.find(line)

            if (detectedDay != null && timeMatch == null && activeDay == null) {
                activeDay = detectedDay
                continue
            }

            if (timeMatch != null) {
                if (currentStartTime != null && currentTitle != null) {
                    flushCandidate()
                }
                val (startH, startM, endH, endM) = timeMatch.destructured
                currentStartTime = startH.toInt() * 60 + startM.toInt()
                currentEndTime = endH.toInt() * 60 + endM.toInt()
                if (detectedDay != null) {
                    activeDay = detectedDay
                }
                continue
            }

            if (onlineKeywordsRegex.containsMatchIn(line)) {
                currentIsOffline = false
            }

            val atMatch = atRoomRegex.find(line)
            val roomMatch = roomPrefixRegex.find(line)
            val upperRoomMatch = upperRoomRegex.find(line)
            val matchedRoom = atMatch?.groupValues?.get(1)?.trim()
                ?: roomMatch?.value?.trim()
                ?: upperRoomMatch?.value?.trim()

            if (matchedRoom != null) {
                currentRoom = matchedRoom
                continue
            }

            if (academicTitlesRegex.containsMatchIn(line) || portalNoiseRegex.containsMatchIn(line) || sksNoiseRegex.matches(line)) {
                continue
            }

            if (currentTitle != null && currentStartTime != null) {
                flushCandidate()
            }

            if (currentTitle == null && line.length > 2 && !metadataTokensRegex.containsMatchIn(line)) {
                currentTitle = line
            }
        }

        flushCandidate()
        return candidates
    }

    private fun isDayHeaderLine(line: String): Int? {
        val trimmed = line.trim()
        val firstToken = trimmed.split(Regex("""[^a-zA-Z]+""")).firstOrNull()?.lowercase() ?: return null
        return dayKeywords[firstToken]
    }

    private fun findDayOfWeek(text: String): Int? {
        val words = text.lowercase().split(Regex("""[^a-z0-9']+"""))
        for (word in words) {
            val day = dayKeywords[word]
            if (day != null) return day
        }
        return null
    }

    private fun cleanCourseTitle(title: String): String {
        var cleaned = title.trim()
        // Strip trailing class tag like "(5A)" or "- 5A"
        cleaned = cleaned.replace(Regex("""\s*\([A-Za-z0-9\- ]+\)$"""), "")
        cleaned = cleaned.replace(Regex("""\s*-\s*[A-Za-z0-9]{1,4}$"""), "")
        // Clean leading numbering like "1.", "1	", "01 "
        cleaned = cleaned.replace(Regex("""^\d+[\s.)\-]+"""), "")
        // Clean course codes like "IF210 " or "PTIM030 " if attached at start
        cleaned = cleaned.replace(Regex("""^[A-Z]{2,4}\d{3,5}[A-Z]?\s+"""), "")
        return cleaned.trim().ifBlank { title.trim() }
    }
}
