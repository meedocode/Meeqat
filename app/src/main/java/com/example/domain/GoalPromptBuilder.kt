package com.example.domain

/**
 * Generates a strict, structured coaching prompt containing the user's own candidate goals
 * for use in any external AI assistant (ChatGPT, Gemini, Claude, etc.), plus a standardized
 * final-output template that Meeqat can parse automatically when pasted back.
 */
object GoalPromptBuilder {

    const val AR_START_MARKER = "=== خطة ميقات النهائية ==="
    const val AR_END_MARKER = "=== نهاية الخطة ==="
    const val EN_START_MARKER = "=== MEEQAT FINAL PLAN ==="
    const val EN_END_MARKER = "=== END PLAN ==="

    fun formatDailyTime(minutes: Int, isArabic: Boolean): String {
        val safe = minutes.coerceIn(5, 720)
        return if (isArabic) {
            when (safe) {
                15 -> "15 دقيقة يومياً"
                20 -> "20 دقيقة يومياً"
                30 -> "30 دقيقة يومياً"
                45 -> "45 دقيقة يومياً"
                60 -> "ساعة واحدة يومياً (60 دقيقة)"
                90 -> "ساعة ونصف يومياً (90 دقيقة)"
                120 -> "ساعتان يومياً (120 دقيقة)"
                else -> if (safe % 60 == 0) "${safe / 60} ساعات يومياً ($safe دقيقة)" else "$safe دقيقة يومياً"
            }
        } else {
            when (safe) {
                60 -> "1 hour/day (60 minutes)"
                90 -> "1.5 hours/day (90 minutes)"
                120 -> "2 hours/day (120 minutes)"
                else -> "$safe minutes/day"
            }
        }
    }

    fun buildBlankOutputTemplate(targetYear: Int, dailyMinutes: Int, isArabic: Boolean): String {
        return if (isArabic) {
            """
$AR_START_MARKER
عنوان الهدف: [اكتب عنواناً محدداً وواضحاً]
وصف الهدف: [وصف مختصر للهدف]
الدافع (لماذا): [السبب الحقيقي لأهمية هذا الهدف]
النتيجة المطلوبة: [نتيجة ملموسة وقابلة للقياس]
الموعد النهائي: $targetYear-12-31
الوقت اليومي: $dailyMinutes دقيقة
خطوات التنفيذ اليومية:
- [الخطوة 1]
- [الخطوة 2]
الخطة الأسبوعية: [وتيرة المراجعة أو التوزيع الأسبوعي]
العقبات والحلول: [أهم العقبات الواقعية وكيف سأتعامل معها]
قواعد إذا... فإن:
- إذا [حدث الظرف أو العقبة]، فإنني أفعل [السلوك المحدد]
- إذا [حدث الظرف الثاني]، فإنني أفعل [السلوك المحدد]
الخطوة الأولى (20 دقيقة): [خطوة عملية واحدة يمكن إنهاؤها اليوم خلال 20 دقيقة]
ملاحظات إضافية: [أي أهداف مؤجلة أو ملاحظات مهمة]
$AR_END_MARKER
            """.trimIndent()
        } else {
            """
$EN_START_MARKER
Goal Title: [Clear, specific goal title]
Description: [Short summary of the goal]
Motivation (Why): [Real reason this goal matters]
Desired Outcome: [Concrete, measurable end result]
Deadline: $targetYear-12-31
Daily Time: $dailyMinutes minutes
Daily Execution Steps:
- [Step 1]
- [Step 2]
Weekly Plan: [Weekly rhythm or review cadence]
Obstacles & Solutions: [Likely real-life obstacles and practical responses]
If-Then Rules:
- If [trigger or obstacle happens], then I will [specific action]
- If [second trigger happens], then I will [specific action]
First Step (20 min): [One concrete action you can finish today in 20 minutes]
Additional Notes: [Postponed secondary goals or helpful notes]
$EN_END_MARKER
            """.trimIndent()
        }
    }

    fun buildExternalCoachPrompt(
        goals: List<String>,
        targetYear: Int,
        dailyMinutes: Int,
        constraintsNote: String,
        isArabic: Boolean
    ): String {
        val cleanGoals = goals.map { it.trim() }.filter { it.isNotEmpty() }
        val formattedTime = formatDailyTime(dailyMinutes, isArabic)
        val cleanConstraints = constraintsNote.trim()
        val template = buildBlankOutputTemplate(targetYear, dailyMinutes.coerceIn(5, 720), isArabic)

        return if (isArabic) {
            val goalsBlock = if (cleanGoals.isEmpty()) {
                "- (لم أضف أهدافي بعد — اسألني عنها في أول رسالة)"
            } else {
                cleanGoals.mapIndexed { idx, g -> "${idx + 1}. $g" }.joinToString("\n")
            }
            val constraintsLine = if (cleanConstraints.isNotEmpty()) {
                "\n- الالتزامات والقيود الحالية: $cleanConstraints"
            } else {
                ""
            }
            """
أنت مدرب أهداف واقعي وصارم، ولست مجرد مشجّع عام. مهمتك مساعدتي على اختيار هدف رئيسي واحد فقط لعام $targetYear وبناء خطة واقعية قابلة للتنفيذ.

بياناتي الأساسية:
- السنة المستهدفة: $targetYear
- الوقت المتاح يومياً: $formattedTime$constraintsLine

قائمة أهدافي التي أريد مناقشتها:
$goalsBlock

قواعد الحوار الإلزامية (التزم بها بدقة):
1. لا توافق على كل ما أقوله، ولا تمدح الأهداف لمجرد أنني اخترتها.
2. اعترض بوضوح واحترام عندما يكون أي هدف غامضاً أو مبالغاً فيه أو لا يناسب وقتي اليومي ($formattedTime).
3. افحص الوقت المتاح والالتزامات والموارد الحقيقية قبل اقتراح أي خطة.
4. لا تسمح لي بتحديد أكثر من هدف رئيسي واحد إذا كان وقتي لا يسمح؛ واحفظ البقية كأهداف مؤجلة أو ثانوية.
5. ساعدني على التمييز بين الهدف الأساسي والعادات اليومية والمشاريع الجانبية.
6. لا تفرض عليّ أهدافاً لا أريدها، ولا تتخذ القرار النهائي نيابة عني.
7. لا تتسرع في كتابة الخطة قبل فهم الهدف والنتيجة القابلة للقياس.
8. لا تقدّم خطة مثالية يصعب تطبيقها في الحياة الواقعية.
9. اربط كل توصية بما قلته فعلياً، ولا تعِد طرح سؤال سبق أن أجبت عنه.
10. أهم قاعدة: اسألني سؤالاً واحداً فقط في كل رسالة (لا تضع عدة أسئلة في نفس الرد).
11. اختصر النقاش وتجاوز أي خطوة قدّمتُ معلوماتها بالفعل.

مسار الجلسة المطلوب:
1) مناقشة القائمة واختيار أولوية واحدة واضحة مع الدافع الحقيقي.
2) تحويل الهدف إلى نتيجة محددة وقابلة للقياس مع موعد نهائي.
3) اختبار الواقعية مقابل وقتي ($formattedTime) والتزاماتي، وتعديل النطاق إن لزم.
4) تحديد العقبات الحقيقية المحتملة وحلولها العملية.
5) بناء قواعد واضحة بصيغة: "إذا حدث كذا، فإنني أفعل كذا".
6) تحديد أول خطوة عملية واحدة أستطيع إنهاءها اليوم خلال 20 دقيقة أو أقل.

تنسيق الخطة النهائية (مهم جداً):
بعد أن أوافق على الخطة النهائية فقط، اطبعها في ردك الأخير بهذا القالب الحرفي بالضبط (دون تغيير أسماء الحقول) حتى أنسخه وأحفظه تلقائياً داخل تطبيق Meeqat:

$template

ابدأ الآن بطرح سؤالك الأول فقط بناءً على الأهداف المكتوبة أعلاه.
            """.trimIndent()
        } else {
            val goalsBlock = if (cleanGoals.isEmpty()) {
                "- (No goals added yet — ask me for them in your first message)"
            } else {
                cleanGoals.mapIndexed { idx, g -> "${idx + 1}. $g" }.joinToString("\n")
            }
            val constraintsLine = if (cleanConstraints.isNotEmpty()) {
                "\n- Current commitments & constraints: $cleanConstraints"
            } else {
                ""
            }
            """
You are a strict, honest, realistic goal coach — NOT a generic motivational cheerleader. Your job is to help me pick ONE primary goal for $targetYear and build a plan I can actually execute.

My Context:
- Target Year: $targetYear
- Daily Available Time: $formattedTime$constraintsLine

My Candidate Goals:
$goalsBlock

Mandatory Rules (Follow Strictly):
1. Do NOT agree with everything I say or flatter goals just because I picked them.
2. Push back clearly and respectfully whenever a goal is vague, oversized, or unrealistic for $formattedTime.
3. Inspect my available time, current commitments, and real constraints before proposing any plan.
4. Do NOT allow multiple competing primary goals when my time cannot support them; keep the rest postponed.
5. Help distinguish between core goals, daily habits, and side projects.
6. Never impose goals I don't want, and never make the final decision on my behalf.
7. Do NOT rush to write a plan before clarifying the goal and its measurable outcome.
8. Do NOT create idealistic, fragile plans that fail in real life.
9. Ground every observation in what I actually said, and never re-ask an already answered question.
10. CRITICAL RULE: Ask AT MOST ONE clear question per message.
11. Keep the conversation focused and skip steps whose details I already provided.

Conversation Flow:
1) Review my list and narrow down to ONE priority with its true motivation.
2) Turn that goal into a specific, measurable outcome with a clear deadline.
3) Stress-test realism against my daily time ($formattedTime) and constraints.
4) Identify real-life obstacles and practical responses.
5) Build concrete rules in the exact format: "If X happens, then I will do Y".
6) Define ONE actionable first step I can finish today in 20 minutes or less.

Final Output Format (Very Important):
ONLY after I approve the final plan, output it using this exact template (keep the field labels unchanged) so I can paste and auto-import it into Meeqat:

$template

Start now by asking your single first question based on the goals listed above.
            """.trimIndent()
        }
    }
}
