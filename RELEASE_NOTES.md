# Meeqat v1.1.0 — Goals & Vision (الأهداف والرؤية)

> **Suggested GitHub Tag:** `v1.1.0`
> **Release Title:** `Meeqat v1.1.0 — Goals & Vision & App Check Fix`
> **APK File:** `Meeqat.apk` (also copied as `app-debug.apk`)

---

## Highlights (English)

### New: Goals & Vision (الأهداف والرؤية)
- **«أهدافي» (My Goals) Dashboard**: Manage unlimited goals with **one single Primary Goal** enforced transactionally in Room, plus drafts, secondary active goals, postponed/paused goals, and completed goals.
- **Smart AI Goal Coach («مدرب أهدافي الذكي»)**:
  - Powered by **Gemini via Firebase AI Logic** (`gemini-4-hydrogen` primary, `gemini-3.5-flash-lite` fallback) with **Firebase App Check** — no API keys stored in the APK.
  - Strict coaching guidelines: asks **one question at a time**, challenges vague or unrealistic goals, checks available daily time, and skips already-answered stages.
  - Visual **8-stage setup progress tracker**: Collect (`10%`) → Priority (`20%`) → Outcome (`35%`) → Realism (`50%`) → Obstacles (`65%`) → If-Then Plan (`80%`) → First 20-Min Step (`90%`) → Review & Approve (`100%`).
  - Editable target year, daily minutes, and starter prompt template, plus auto-saved local drafts, stop/cancel generation, and approval dialog with primary/secondary saving options.
- **Manual Ready Plan Editor**: Add or edit plans offline using structured fields, dynamic If-Then rules, and/or full raw plan text.
- **Real Execution Tracking**: Kept strictly separate from plan setup progress. Features daily completion/missed logging with reason and minutes spent, an interactive **14-day commitment grid**, consecutive streak counter, weekly review with top missed reasons, and full progress history (shows `—` until real logs exist).

### Fixes & Improvements
- **Firebase App Check Standalone APK Fix**: On standalone APK installs launched outside the AI Studio preview (where no `FIREBASE_APPCHECK_DEBUG_TOKEN` intent extra is delivered), the app now uses **reCAPTCHA Enterprise App Check** instead of generating an unregistered random debug UUID.
- **No Duplicate Messages on Retry**: Tapping **Retry** now reuses the already-saved user message in Room instead of duplicating bubbles, and consecutive duplicate failed user prompts are deduplicated in the model history context.
- **Clearer Bilingual Error Banner**: App Check, access/403, and rate-limit errors now display localized Arabic/English explanations with an improved two-row layout so the Retry button and message wrap cleanly in RTL and LTR.

### Database & Migration
- Upgraded Room database from **v3 → v4** using non-destructive **`MIGRATION_3_4`** (all existing schedule, stats, prayer, and widget data is preserved).
- Added 7 new tables with cascade foreign keys and indices: `vision_goals`, `goal_plans`, `goal_if_then_rules`, `goal_chat_sessions`, `goal_chat_messages`, `goal_progress_entries`, and `goal_creation_stages`.

### Verification
- `compile_applet` succeeded.
- Unit tests passed: `ExampleUnitTest` and `GoalsVisionUnitTest`.
- Built fresh `Meeqat.apk` (`25M`, `applicationId: com.aistudio.meeqat.k7m2xp`).

---

## أبرز التحديثات (العربية)

### جديد: قسم الأهداف والرؤية
- **شاشة «أهدافي» الرئيسية:** إدارة عدد غير محدود من الأهداف مع فرض **هدف رئيسي واحد فقط**، وتصنيف المسودات، الأهداف النشطة الثانوية، المؤجلة/المتوقفة، والمكتملة.
- **«مدرب أهدافي الذكي» (Gemini عبر Firebase AI Logic):**
  - يعمل بدون أي مفتاح API داخل ملف الـ APK باستخدام Firebase App Check.
  - يلتزم بطرح **سؤال واحد فقط في كل رسالة**، ويعترض على الأهداف الغامضة أو غير الواقعية، ويحترم الوقت اليومي المتاح.
  - شريط تقدم مرئي من **8 مراحل** (`10%` ← `20%` ← `35%` ← `50%` ← `65%` ← `80%` ← `90%` ← `100%`).
  - سنة ووقت يومي ونص ابتدائي قابل للتعديل، حفظ تلقائي للمسودة، إيقاف التوليد، ونافذة مراجعة واعتماد للهدف الرئيسي وحفظ بقية الأهداف كمؤجلة/ثانوية.
- **نموذج الخطة الجاهزة اليدوي:** دعم الحقول المنفصلة، قواعد «إذا حدث كذا فإنني أفعل كذا»، أو إدخال النص الكامل للخطة دون إنترنت.
- **تتبع الالتزام الفعلي:** مفصول تماماً عن نسبة إعداد الخطة، مع تسجيل يومي للإنجاز أو سبب التعثر، وشبكة **آخر 14 يوماً** التفاعلية، والسلسلة، والمراجعة الأسبوعية، وسجل الإنجاز.

### الإصلاحات والتحسينات
- **إصلاح خطأ `Firebase App Check token is invalid`:** عند تثبيت ملف `Meeqat.apk` مباشرة على الهاتف خارج معاينة AI Studio، يستخدم التطبيق الآن مزوّد **reCAPTCHA Enterprise** بدلاً من رمز Debug عشوائي غير مسجل.
- **منع تكرار الرسائل عند «إعادة المحاولة»:** إعادة استخدام آخر رسالة محفوظة محلياً بدلاً من تكرارها في المحادثة أو في سياق الذكاء الاصطناعي.
- **تحسين لافتة الأخطاء:** رسائل واضحة بالعربية والإنجليزية وتخطيط أنظف في RTL لزر «إعادة المحاولة».

### ملاحظة مهمة
- قد يتطلب التحقق من أمان التطبيق (`App Check`) توفر اتصال إنترنت وخدمات Google Play محدّثة. إذا رفضت إعدادات Firebase في مشروعك نسخة APK المثبتة خارج المتجر، يمكنك تسجيل رمز الجهاز (Debug Token) أو النشر عبر نسخة Release في لوحة Firebase.
- تم الإبقاء على اسم الحزمة `com.aistudio.meeqat.k7m2xp` لضمان التحديث الآمن فوق النسخة السابقة وتوافق إعدادات Firebase.
