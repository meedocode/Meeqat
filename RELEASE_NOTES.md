# Meeqat v2.0.0 — Rebuilt Dual-Track Interactive Timeline

> **Suggested GitHub Tag:** `v2.0.0`
> **Release Title:** `Meeqat v2.0.0 — Dual-Track Timeline, Shared Time Axis & Smart Conflict Resolution`
> **APK File:** `Meeqat.apk` (also copied as `app-debug.apk`)
> **App Version:** `versionCode 2` · `versionName "2.0.0"`

---

## Highlights (English)

### Rebuilt Dual-Track Timeline (`TimelineEngine`)
- **Two Primary Tracks on One Shared Time Axis**:
  - **Track 1:** Prayer-linked tasks (`PRAYER_LINKED`) — never converted to fixed-time when dragged or resized.
  - **Track 2:** Fixed-time tasks (`FIXED`).
  - **Untimed tasks (`UNTIMED`)** stay in their own separate checklist section below the timeline without cluttering either track.
- **Horizontal & Vertical Views (Persisted)**:
  - **Horizontal:** Prayer-linked on top, Fixed-time on bottom, shared time axis in the middle.
  - **Vertical:** Prayer-linked on one side, Fixed-time on the other, shared time axis in the middle.
  - Orientation, view mode (`Timeline` / `List`), Fit mode, Zoom %, hour range, and snap interval persist across app restarts.
- **Independent Prayer Markers Layer**:
  - Spans across both tracks for *Fajr, Sunrise, Dhuhr, Asr, Maghrib, and Isha*.
  - The **pin head itself is the completion checkbox** (`48.dp` touch target) for obligatory prayers; tapping the line/label opens prayer details without accidentally toggling completion. *Sunrise* is a non-obligatory reference marker only. Markers cannot be dragged.
- **Smart Visual Conflict Resolution (Zero Data Mutation)**:
  - **Full containment:** Outer tasks visually split around nested inner task(s) while preserving a single `taskId`, completion status, and segment badge (`1/2`, `2/2`).
  - **Partial overlaps & 3+ clusters:** Distributed across inner sub-lanes inside the same primary track so no task is hidden.
- **Fit Timeline & Responsive Manual Zoom**:
  - `Fit` mode displays the configured hour range inside the viewport without horizontal/vertical scrolling.
  - Manual zoom scales task length, font size, padding, icons, and visible detail density harmoniously.
- **Drag, Resize, Snap, Undo & Recurring Edit Scope**:
  - Hold to move (keeps duration) and drag start/end handles to resize with live preview tooltip and selectable **`5m` / `1m`** snap precision.
  - Fixed a bug where dragging a prayer-linked task converted it to `FIXED` — prayer-linked moves and edge resizes now update `offsetDirection`/`offsetMinutes`/`durationMinutes` directly.
  - Instant **Undo** via both the timeline toolbar button and the `Snackbar` action.
  - Dragging a recurring task asks which scope to apply: **This instance only** (non-destructive date exclusion + one-time override), **This and future instances**, or **All instances**.

### Safe Upgrade & Preserved v1.2.0 Offline Features
- **Room Schema v5 (`MIGRATION_4_5`)**: Adds `excludedDatesCsv` safely with an empty default so installing `v2.0.0` over `v1.2.0` preserves all tasks, prayer logs, weekly snapshots, goals, and widgets (`applicationId: com.aistudio.meeqat.k7m2xp`).
- Keeps the classic **Vertical List** view, **100% offline** architecture (no `INTERNET` permission, zero API keys, zero Firebase runtime errors), and **Goals & Vision** (*Goal Prompt Builder*, *Planning Guide*, and *Paste-to-Auto-Fill Plan Importer*).

### Verification
- `compile_applet` and `:app:compileDebugKotlin` / `:app:compileDebugUnitTestKotlin` passed.
- **41/41 JVM unit tests passed** (`TimelineEngineUnitTest`: 13, `ExampleUnitTest`: 17, `GoalsVisionUnitTest`: 11).
- Built fresh `Meeqat.apk` and `app-debug.apk`.
- *Note:* Touch gestures, scroll feel, and RTL/dark-mode visual layout were not tested on a live emulator/device in the build environment — please sanity-check dragging and prayer pin targets on device after installing.

---

## أبرز التحديثات (العربية)

### إعادة بناء نظام الـTimeline ثنائي المسار (`v2.0.0`)
- **مساران رئيسيان فقط على محور زمني موحّد:**
  - **المسار الأول:** المهام المرتبطة بالصلاة (`PRAYER_LINKED`) دون تحويلها أبداً إلى مهام ثابتة.
  - **المسار الثاني:** المهام ذات الأوقات الثابتة (`FIXED`).
  - **المهام غير المحددة بوقت (`UNTIMED`)** تبقى في قسمها المستقل أسفل الـTimeline.
- **العرض الأفقي والعمودي مع حفظ التفضيل:**
  - تبديل واضح بين **أفقي** (أعلى/أسفل) و**عمودي** (يمين/يسار) مع محور زمني مشترك وتفضيلات محفوظة بعد إغلاق التطبيق.
- **طبقة علامات الصلاة المستقلة:**
  - تمتد عبر المسارين للصلوات الخمس والشروق. **رأس الدبوس نفسه هو مربع الإنجاز** (بهدف لمس `48.dp`)، بينما النقر على الخط/الوسم يعرض تفاصيل الصلاة فقط دون تغيير الإنجاز. الشروق مرجعي فقط، والعلامات غير قابلة للسحب.
- **حل التعارضات بصرياً دون تعديل البيانات:**
  - **الاحتواء الكامل:** تقسيم المهمة الكبرى بصرياً حول المهام الأصغر مع احتفاظها بنفس المعرّف وحالة الإنجاز.
  - **التداخل الجزئي (2 أو 3+ مهام):** توزيع المهام على مسارات فرعية داخل نفس المسار الرئيسي دون إخفاء أي مهمة.
- **الملاءمة والتكبير المتناسق:**
  - وضع **ملاءمة** يعرض النطاق الزمني كاملاً داخل المساحة المتاحة، والتكبير اليدوي يكيّف الحجم والخط والحواف والأيقونات ومستوى التفاصيل معاً.
- **السحب وتغيير الحجم والتراجع ونطاق التكرار:**
  - إصلاح الخطأ السابق الذي كان يحوّل المهام المرتبطة بالصلاة إلى ثابتة عند السحب.
  - ضغط مطوّل للتحريك وسحب الحواف لتغيير المدة/الإزاحة مع مؤشر حي ودقة **`5` أو `1` دقيقة**.
  - زر **تراجع (Undo)** فوري في الشريط العلوي وعبر شريط الإشعار (`Snackbar`).
  - خيارات نطاق تعديل المهام المتكررة: **هذه المرة فقط**، **هذه المرة والقادمة**، أو **جميع المرات**.

### ترقية آمنة والحفاظ على كل بيانات وميزات الإصدار السابق
- **قاعدة بيانات Room v5 (`MIGRATION_4_5`):** إضافة عمود `excludedDatesCsv` بشكل غير هدام للحفاظ على جميع المهام والصلوات والأهداف والويدجت عند التحديث من `v1.2.0`.
- الحفاظ الكامل على **عرض القائمة العمودي القديم**، والعمل **أوفلاين 100%** دون صلاحية إنترنت أو مفاتيح API، وميزة **الأهداف والرؤية** (منشئ البرومبت، دليل التخطيط، واستيراد الخطة باللصق).

### التحقق
- نجاح البناء وتجميع الكود الرئيسي والاختبارات.
- نجاح **41/41 اختبار وحدة (JVM)**: `TimelineEngineUnitTest` (13)، `ExampleUnitTest` (17)، و`GoalsVisionUnitTest` (11).
- *ملاحظة:* لم تُجرَ اختبارات لمس بصرية على محاكي أو هاتف حقيقي ضمن بيئة البناء؛ يُنصح بتجربة السحب ودبابيس الصلاة مباشرة بعد التثبيت.

---

## Previous Release History
- **v1.2.0:** 100% Offline Goals & Vision (*Goal Prompt Builder*, *Planning Guide*, *Paste-to-Auto-Fill Plan Importer*), removed in-app AI chatbot & Gemini API key settings, removed `INTERNET` permission.
