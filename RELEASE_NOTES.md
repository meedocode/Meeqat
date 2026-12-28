# Meeqat v1.1.1 — Personal Gemini API Key & Chat Keyboard Fix

> **Suggested GitHub Tag:** `v1.1.1`
> **Release Title:** `Meeqat v1.1.1 — Personal Gemini API Key & Full-Screen Coach Chat`
> **APK File:** `Meeqat.apk` (also copied as `app-debug.apk`)

---

## Highlights (English)

### Easy APK Sharing: Personal Gemini API Key in Settings (No Firebase App Check Blocker)
- **Settings → AI (Smart Goal Coach)** card lets each user paste their own free **Google Gemini API key** (with a direct link to Google AI Studio, show/hide toggle, **Save Key**, **Test Connection**, and **Remove**).
- **Direct HTTPS Gemini REST Client (`v1beta`)**: Calls `gemini-4-hydrogen` (primary) with automatic failover to `gemini-3.5-flash-lite` (fallback) over HTTPS — works seamlessly when `Meeqat.apk` is shared directly via **WhatsApp or GitHub**, with zero `Firebase App Check token is invalid` errors.
- **Security & Privacy First**:
  - Zero API keys are hardcoded or shipped inside the APK.
  - Each user's key is encrypted on-device with **Android Keystore (`AES/GCM/NoPadding`)**.
  - Stored in a dedicated preferences file excluded from **Android Auto Backup**, **device-to-device transfer**, and **JSON export/import**.
  - Sent exclusively via the **`x-goog-api-key`** HTTP header over HTTPS (never in URL query strings or logs).
- **Chat Missing-Key Banner**: Opening **«مدرب أهدافي الذكي»** without a configured key shows a clear banner with a one-tap button jumping straight to Settings.

### Fixed: Chat Keyboard Dark Gap & Bottom Navigation Bar
- **Full-Screen Chat Mode**: Hides the bottom `NavigationBar` (and tablet `NavigationRail`) while inside **«مدرب أهدافي الذكي»**.
- **Eliminated Double IME Padding**: Switched `Scaffold` `contentWindowInsets` to `WindowInsets.systemBars` with `.consumeWindowInsets(innerPadding)`, added `android:windowSoftInputMode="adjustResize"`, zeroed `TopAppBar` extra insets, and applied a single clean `.imePadding()` inside the chat screen.

### Included from v1.1.0: Goals & Vision (الأهداف والرؤية)
- Dedicated **«أهدافي»** dashboard with one transactional Primary Goal, drafts, active secondary, postponed, and completed goals.
- Guided **8-stage AI Goal Coach** (`10%` → `100%`) enforcing strict coaching rules and one question per turn, with retry deduplication and auto-saved drafts.
- **Manual Ready Plan Editor** (structured fields + If-Then rules + full raw text) and **Real Execution Tracking** (daily logs, 14-day grid, streak, weekly review).
- Non-destructive Room **v3 → v4** migration (`MIGRATION_3_4`) preserving all existing Meeqat schedule, prayer, stats, and widget data.

### Verification
- `compile_applet` succeeded.
- Unit tests passed: `ExampleUnitTest` and `GoalsVisionUnitTest` (including new `GeminiRestClient` payload and parser tests).
- Built fresh `Meeqat.apk` and `app-debug.apk` (`applicationId: com.aistudio.meeqat.k7m2xp`).

---

## أبرز التحديثات (العربية)

### مشاركة ملف APK بسهولة: مفتاح Gemini الشخصي في الإعدادات
- أضيفت بطاقة **«الذكاء الاصطناعي (مدرب أهدافي)»** في أعلى شاشة **الإعدادات** لإدخال مفتاح **Gemini API** الخاص بكل مستخدم، مع زر **إظهار/إخفاء**، **حفظ المفتاح**، **اختبار الاتصال**، **حذف المفتاح**، ورابط مباشر للحصول على مفتاح مجاني من Google AI Studio.
- يتصل التطبيق مباشرة بواجهة **Google Gemini REST API (`v1beta`)** عبر HTTPS (`gemini-4-hydrogen` مع بديل تلقائي `gemini-3.5-flash-lite`)، ما يُلغي تماماً خطأ `Firebase App Check token is invalid` عند تثبيت ومشاركة ملف `Meeqat.apk` عبر **واتساب أو GitHub**.
- **الخصوصية والأمان:**
  - لا يوجد أي مفتاح API مدمج داخل ملف APK.
  - يُشفَّر مفتاح كل مستخدم محلياً عبر **Android Keystore (`AES/GCM/NoPadding`)**.
  - ملف التفضيلات مستثنى من **النسخ الاحتياطي التلقائي** ومن **تصدير/استيراد JSON**.
  - يُرسل المفتاح فقط عبر ترويسة **`x-goog-api-key`** الآمنة داخل HTTPS (دون وضعه في الرابط أو السجلات).
- عند فتح **«مدرب أهدافي الذكي»** قبل إضافة المفتاح، تظهر لافتة واضحة مع زر **«إعداد المفتاح»** ينقلك مباشرة إلى الإعدادات.

### إصلاح مشكلة المساحة المعتمة فوق الكيبورد داخل المحادثة
- **إخفاء الشريط السفلي** (والقائمة الجانبية على الأجهزة اللوحية) داخل شاشة **«مدرب أهدافي الذكي»** لتوفير مساحة مريحة وكاملة للكتابة والقراءة.
- **إزالة الحشو المزدوج للكيبورد:** تحديث `windowInsets` في `Scaffold` إلى `WindowInsets.systemBars` مع `consumeWindowInsets` وإضافة `adjustResize` وتطبيق `imePadding()` واحد فقط داخل شاشة المحادثة، لإزالة الفراغ المعتم الذي كان يظهر فوق الكيبورد.

### كل مزايا Goals & Vision (من v1.1.0)
- لوحة **«أهدافي»** مع فرض هدف رئيسي واحد، ومدرب أهداف ذكي من **8 مراحل** بسؤال واحد في كل رسالة ومنع تكرار الرسائل عند إعادة المحاولة.
- نموذج **الخطة الجاهزة اليدوي** دون إنترنت، وتتبع الالتزام الفعلي (سجل يومي، شبكة 14 يوماً، سلسلة، مراجعة أسبوعية).
- الحفاظ الكامل على اسم الحزمة `com.aistudio.meeqat.k7m2xp` وعلى كافة بيانات المستخدم السابقة (ترقية Room الآمنة `v3 → v4`).
