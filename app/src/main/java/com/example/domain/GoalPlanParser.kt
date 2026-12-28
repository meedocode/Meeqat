package com.example.domain

import com.example.model.ManualGoalInput

data class ParsedGoalPlan(
    val input: ManualGoalInput,
    val matchedFieldsCount: Int,
    val matchedFields: List<String>,
    val missingFields: List<String>
)

/**
 * Pure-Kotlin flexible parser for pasting an external AI's final structured reply
 * back into Meeqat and auto-filling the Goal Editor fields.
 * Never discards user text: rawPlanText always preserves the complete pasted response.
 */
object GoalPlanParser {

    private enum class FieldKey {
        TITLE,
        DESCRIPTION,
        MOTIVATION,
        DESIRED_OUTCOME,
        TARGET_DATE,
        DAILY_MINUTES,
        EXECUTION_STEPS,
        WEEKLY_PLAN,
        OBSTACLES,
        IF_THEN_RULES,
        FIRST_STEP_20,
        NOTES
    }

    private data class LabelDef(
        val key: FieldKey,
        val aliases: List<String>
    )

    private val labelDefs = listOf(
        LabelDef(
            FieldKey.TITLE,
            listOf(
                "عنوان الهدف", "اسم الهدف", "الهدف الرئيسي", "الهدف المختار", "الهدف",
                "goal title", "primary goal", "selected goal", "title", "goal name", "goal"
            )
        ),
        LabelDef(
            FieldKey.DESCRIPTION,
            listOf("وصف الهدف", "الوصف", "description", "goal description", "summary")
        ),
        LabelDef(
            FieldKey.MOTIVATION,
            listOf(
                "الدافع (لماذا)", "لماذا أريد تحقيقه", "الدافع", "لماذا", "السبب",
                "motivation (why)", "motivation", "why"
            )
        ),
        LabelDef(
            FieldKey.DESIRED_OUTCOME,
            listOf(
                "النتيجة المطلوبة", "النتيجة المرجوة", "النتيجة القابلة للقياس", "النتيجة",
                "desired outcome", "measurable outcome", "outcome", "target result", "result"
            )
        ),
        LabelDef(
            FieldKey.TARGET_DATE,
            listOf("الموعد النهائي", "تاريخ الهدف", "تاريخ الانتهاء", "deadline", "target date", "due date")
        ),
        LabelDef(
            FieldKey.DAILY_MINUTES,
            listOf(
                "الوقت اليومي المتاح", "الوقت اليومي", "المدة اليومية", "الوقت المتاح",
                "daily available time", "daily time", "daily minutes", "time per day"
            )
        ),
        LabelDef(
            FieldKey.EXECUTION_STEPS,
            listOf(
                "خطوات التنفيذ اليومية", "خطوات التنفيذ", "الخطة اليومية", "الخطوات اليومية", "الخطوات",
                "daily execution steps", "execution steps", "daily plan", "action steps", "steps"
            )
        ),
        LabelDef(
            FieldKey.WEEKLY_PLAN,
            listOf("الخطة الأسبوعية", "خطة أسبوعية", "المراجعة الأسبوعية", "weekly plan", "weekly cadence", "weekly")
        ),
        LabelDef(
            FieldKey.OBSTACLES,
            listOf(
                "العقبات والحلول", "العقبات المتوقعة", "العقبات الحقيقية", "العقبات",
                "obstacles & solutions", "obstacles and solutions", "obstacles", "challenges"
            )
        ),
        LabelDef(
            FieldKey.IF_THEN_RULES,
            listOf(
                "قواعد إذا... فإن", "قواعد إذا… فإن", "قواعد إذا فإن", "قواعد إذا حدث كذا",
                "قواعد التنفيذ", "إذا... فإن", "if-then rules", "if then rules", "if-then plan", "if-then"
            )
        ),
        LabelDef(
            FieldKey.FIRST_STEP_20,
            listOf(
                "الخطوة الأولى (20 دقيقة)", "أول خطوة عملية", "الخطوة الأولى", "أول خطوة",
                "first step (20 min)", "first 20-min step", "first 20 minute step", "first step", "first action"
            )
        ),
        LabelDef(
            FieldKey.NOTES,
            listOf("ملاحظات إضافية", "ملاحظات", "الأهداف المؤجلة", "additional notes", "notes", "extra notes")
        )
    )

    private val isoDateRegex = Regex("""\b(20\d{2}-\d{2}-\d{2})\b""")
    private val numberRegex = Regex("""(\d+(?:\.\d+)?)""")
    private val bulletPrefixRegex = Regex("""^(\s*([-*•●▪◦]|\d+[.)]|[\u0660-\u0669]+[.)])\s+)""")
    private val headingPrefixRegex = Regex("""^#+\s*""")
    private val quotePrefixRegex = Regex("""^>\s*""")

    fun parse(
        rawText: String,
        defaultYear: Int,
        defaultDailyMinutes: Int = 60,
        isArabic: Boolean = true
    ): ParsedGoalPlan {
        val original = rawText.trim()
        val scopedText = extractBetweenMarkers(original)
        val sections = mutableMapOf<FieldKey, StringBuilder>()
        var currentKey: FieldKey? = null

        scopedText.lineSequence().forEach { rawLine ->
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) {
                if (currentKey != null && sections[currentKey]?.isNotEmpty() == true) {
                    sections[currentKey]?.append('\n')
                }
                return@forEach
            }
            if (isMarkerOrDivider(trimmed)) {
                return@forEach
            }

            val labelMatch = matchLabelLine(trimmed)
            if (labelMatch != null) {
                val (key, remainder) = labelMatch
                currentKey = key
                val sb = sections.getOrPut(key) { StringBuilder() }
                if (remainder.isNotBlank()) {
                    if (sb.isNotEmpty()) sb.append('\n')
                    sb.append(cleanMarkdownInline(remainder))
                }
            } else if (currentKey != null) {
                val cleanedLine = cleanBodyLine(trimmed)
                if (cleanedLine.isNotBlank()) {
                    val sb = sections.getOrPut(currentKey!!) { StringBuilder() }
                    if (sb.isNotEmpty() && sb.last() != '\n') sb.append('\n')
                    sb.append(cleanedLine)
                }
            }
        }

        fun getSection(key: FieldKey): String =
            sections[key]?.toString()?.trim()?.replace(Regex("\n{3,}"), "\n\n").orEmpty()

        val title = getSection(FieldKey.TITLE).lineSequence().firstOrNull()?.trim().orEmpty()
        val description = getSection(FieldKey.DESCRIPTION)
        val motivation = getSection(FieldKey.MOTIVATION)
        val desiredOutcome = getSection(FieldKey.DESIRED_OUTCOME)
        val rawDate = getSection(FieldKey.TARGET_DATE)
        val targetDateIso = isoDateRegex.find(rawDate)?.groupValues?.get(1)
            ?: rawDate.takeIf { it.isNotBlank() && it.length <= 20 }
        val targetYear = targetDateIso?.take(4)?.toIntOrNull() ?: defaultYear

        val rawDaily = getSection(FieldKey.DAILY_MINUTES)
        val dailyMinutes = parseDailyMinutes(rawDaily) ?: defaultDailyMinutes.coerceIn(5, 720)

        val executionSteps = getSection(FieldKey.EXECUTION_STEPS)
        val weeklyPlan = getSection(FieldKey.WEEKLY_PLAN)
        val obstacles = getSection(FieldKey.OBSTACLES)
        val rawIfThen = getSection(FieldKey.IF_THEN_RULES)
        val parsedRules = parseIfThenRules(rawIfThen)
        val firstStep20Min = getSection(FieldKey.FIRST_STEP_20)
        val notes = getSection(FieldKey.NOTES)

        val matched = mutableListOf<String>()
        val missing = mutableListOf<String>()
        fun check(present: Boolean, ar: String, en: String) {
            val label = if (isArabic) ar else en
            if (present) matched.add(label) else missing.add(label)
        }

        check(title.isNotBlank(), "عنوان الهدف", "Goal Title")
        check(description.isNotBlank(), "الوصف", "Description")
        check(motivation.isNotBlank(), "الدافع", "Motivation")
        check(desiredOutcome.isNotBlank(), "النتيجة المطلوبة", "Desired Outcome")
        check(!targetDateIso.isNullOrBlank(), "الموعد النهائي", "Deadline")
        check(rawDaily.isNotBlank(), "الوقت اليومي", "Daily Time")
        check(executionSteps.isNotBlank(), "خطوات التنفيذ", "Execution Steps")
        check(weeklyPlan.isNotBlank(), "الخطة الأسبوعية", "Weekly Plan")
        check(obstacles.isNotBlank(), "العقبات والحلول", "Obstacles & Solutions")
        check(parsedRules.isNotEmpty(), "قواعد إذا... فإن", "If-Then Rules")
        check(firstStep20Min.isNotBlank(), "الخطوة الأولى (20 دقيقة)", "First 20-Min Step")
        check(notes.isNotBlank(), "ملاحظات إضافية", "Additional Notes")

        val input = ManualGoalInput(
            existingGoalId = null,
            title = title,
            description = description,
            motivation = motivation,
            desiredOutcome = desiredOutcome,
            targetDateIso = targetDateIso,
            dailyMinutesAvailable = dailyMinutes,
            targetYear = targetYear,
            executionSteps = executionSteps,
            weeklyPlan = weeklyPlan,
            obstaclesAndSolutions = obstacles,
            ifThenRules = parsedRules,
            firstStep20Min = firstStep20Min,
            additionalNotes = notes,
            rawPlanText = original,
            setAsPrimary = true
        )

        return ParsedGoalPlan(
            input = input,
            matchedFieldsCount = matched.size,
            matchedFields = matched,
            missingFields = missing
        )
    }

    internal fun parseIfThenRules(block: String): List<Pair<String, String>> {
        if (block.isBlank()) return emptyList()
        val results = mutableListOf<Pair<String, String>>()
        val arRegex = Regex("""(?:إذا\s+(?:حدث\s+)?)(.+?)(?:،|,|\s+[-—]|)\s*(?:فإنني\s+أفعل|فإنني\s+سأفعل|فأفعل|فإن|فـ)\s*:?\s*(.+)""")
        val enRegex = Regex("""(?i)if\s+(.+?)(?:,|\s+[-—]|)\s+then\s+(?:i\s+will\s+|i'll\s+)?(.+)""")
        val arrowRegex = Regex("""(.+?)\s*(?:->|→|=>)\s*(.+)""")

        block.lineSequence().forEach { rawLine ->
            val cleaned = cleanMarkdownInline(
                rawLine.trim()
                    .replace(bulletPrefixRegex, "")
                    .replace(quotePrefixRegex, "")
            ).trim()
            if (cleaned.isBlank()) return@forEach

            val arMatch = arRegex.find(cleaned)
            if (arMatch != null) {
                val trig = arMatch.groupValues[1].trim().trimEnd('،', ',', ':', '-')
                val act = arMatch.groupValues[2].trim().trimEnd('.')
                if (trig.isNotBlank() && act.isNotBlank()) {
                    results.add("إذا $trig" to "فإنني $act")
                    return@forEach
                }
            }

            val enMatch = enRegex.find(cleaned)
            if (enMatch != null) {
                val trig = enMatch.groupValues[1].trim().trimEnd(',', ':', '-')
                val act = enMatch.groupValues[2].trim().trimEnd('.')
                if (trig.isNotBlank() && act.isNotBlank()) {
                    results.add("If $trig" to "Then I will $act")
                    return@forEach
                }
            }

            val arrowMatch = arrowRegex.find(cleaned)
            if (arrowMatch != null) {
                val trig = arrowMatch.groupValues[1].trim()
                val act = arrowMatch.groupValues[2].trim()
                if (trig.isNotBlank() && act.isNotBlank()) {
                    results.add(trig to act)
                }
            }
        }
        return results
    }

    internal fun parseDailyMinutes(raw: String): Int? {
        if (raw.isBlank()) return null
        val lower = normalizeArabicDigits(raw.lowercase())
        if ("ساعتين" in lower || "ساعتان" in lower) return 120
        if ("ساعة ونصف" in lower || "ساعه ونصف" in lower || "1.5 hour" in lower || "1.5h" in lower) return 90
        if ("نصف ساعة" in lower || "نصف ساعه" in lower || "half hour" in lower) return 30
        if ("ربع ساعة" in lower || "ربع ساعه" in lower) return 15
        if ("ساعة" in lower || "ساعه" in lower) {
            val num = numberRegex.find(lower)?.groupValues?.get(1)?.toDoubleOrNull()
            return if (num != null && num in 1.0..12.0) (num * 60).toInt().coerceIn(5, 720) else 60
        }
        if ("hour" in lower || "hr" in lower) {
            val num = numberRegex.find(lower)?.groupValues?.get(1)?.toDoubleOrNull()
            return if (num != null && num in 0.25..12.0) (num * 60).toInt().coerceIn(5, 720) else 60
        }
        val num = numberRegex.find(lower)?.groupValues?.get(1)?.toIntOrNull() ?: return null
        return num.coerceIn(5, 720)
    }

    private fun extractBetweenMarkers(text: String): String {
        val pairs = listOf(
            GoalPromptBuilder.AR_START_MARKER to GoalPromptBuilder.AR_END_MARKER,
            GoalPromptBuilder.EN_START_MARKER to GoalPromptBuilder.EN_END_MARKER
        )
        for ((start, end) in pairs) {
            val startIdx = text.indexOf(start, ignoreCase = true)
            if (startIdx >= 0) {
                val contentStart = startIdx + start.length
                val endIdx = text.indexOf(end, startIndex = contentStart, ignoreCase = true)
                return if (endIdx > contentStart) {
                    text.substring(contentStart, endIdx).trim()
                } else {
                    text.substring(contentStart).trim()
                }
            }
        }
        return text
    }

    private fun isMarkerOrDivider(line: String): Boolean {
        val stripped = line.replace("=", "").replace("-", "").replace("*", "").trim()
        return stripped.isEmpty() ||
            line.contains(GoalPromptBuilder.AR_START_MARKER) ||
            line.contains(GoalPromptBuilder.AR_END_MARKER) ||
            line.contains(GoalPromptBuilder.EN_START_MARKER, ignoreCase = true) ||
            line.contains(GoalPromptBuilder.EN_END_MARKER, ignoreCase = true)
    }

    private fun matchLabelLine(line: String): Pair<FieldKey, String>? {
        var stripped = line
            .replace(quotePrefixRegex, "")
            .replace(headingPrefixRegex, "")
            .replace(bulletPrefixRegex, "")
            .trim()
        stripped = stripped.replace("**", "").replace("__", "").trim()

        val colonIdx = stripped.indexOf(':')
        if (colonIdx <= 0) return null
        val candidateLabel = stripped.substring(0, colonIdx)
            .trim()
            .lowercase()
            .replace("…", "...")
            .replace(Regex("""\s+"""), " ")
        val remainder = stripped.substring(colonIdx + 1).trim()

        // Match longest alias first so "خطوات التنفيذ اليومية" wins over "خطوات التنفيذ"
        var bestKey: FieldKey? = null
        var bestLen = 0
        for (def in labelDefs) {
            for (alias in def.aliases) {
                val normAlias = alias.lowercase().replace("…", "...")
                if (candidateLabel == normAlias ||
                    (candidateLabel.startsWith(normAlias) && candidateLabel.length <= normAlias.length + 6)
                ) {
                    if (normAlias.length > bestLen) {
                        bestLen = normAlias.length
                        bestKey = def.key
                    }
                }
            }
        }
        return bestKey?.let { it to remainder }
    }

    private fun cleanBodyLine(line: String): String {
        val withoutQuote = line.replace(quotePrefixRegex, "").trim()
        return cleanMarkdownInline(withoutQuote)
    }

    private fun cleanMarkdownInline(text: String): String {
        return text
            .replace("**", "")
            .replace("__", "")
            .replace("`", "")
            .trim()
    }

    private fun normalizeArabicDigits(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            when (ch) {
                in '\u0660'..'\u0669' -> sb.append((ch - '\u0660').toString())
                in '\u06F0'..'\u06F9' -> sb.append((ch - '\u06F0').toString())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }
}
