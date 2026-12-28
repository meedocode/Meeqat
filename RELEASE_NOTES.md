# Meeqat v1.2.0 — 100% Offline Goal Prompt Builder & Smart Plan Import

> **Suggested GitHub Tag:** `v1.2.0`
> **Release Title:** `Meeqat v1.2.0 — Goal Prompt Builder, Guide & Auto-Fill Import (Zero API Keys)`
> **APK File:** `Meeqat.apk` (also copied as `app-debug.apk`)

---

## Highlights (English)

### New Offline Goals Workflow (Zero In-App Chatbot, Zero API Keys)
- **Removed In-App AI Chat & Gemini API Key Settings**: No more `Firebase App Check` token errors, API key setup, or chat keyboard glitches — `Meeqat.apk` works identically on every phone when shared via **WhatsApp or GitHub**.
- **Goal Prompt Builder («منشئ برومبت الأهداف»)**:
  - Write your own **dynamic list of candidate goals** (add/edit/remove unlimited items), choose your **target year**, **daily available minutes**, and optional **commitments/constraints**.
  - Generates a strict Arabic or English coaching prompt (asking one question at a time, challenging vague/oversized goals, building If-Then rules & a 20-minute first step) containing your exact goals and ending with a standardized output block.
  - One-tap **Copy Prompt** or **Share** to any external AI (ChatGPT, Gemini, Claude, etc.).
- **Planning Guide («دليل التخطيط والتعليمات»)**:
  - Clear 4-step walkthrough with **vague vs. clear goal phrasing examples** and a copyable blank plan template.
- **Paste-to-Auto-Fill Plan Importer («استيراد الخطة النهائية»)**:
  - Paste the external AI's final reply from clipboard → Meeqat parses sections locally (Arabic & English labels, Markdown-tolerant, `إذا… فإن` / `If… then` rules, daily minutes, target date) → shows a preview count of matched fields → opens the **Goal Editor** pre-filled for final review & offline saving while keeping the full original text as reference.

### Lighter, More Private App
- Removed `INTERNET` and `ACCESS_NETWORK_STATE` permissions — Meeqat is now **100% offline**!
- Commented out unused `firebase-ai` and `firebase-appcheck` dependencies to reduce APK size and speed up builds.
- Preserved **Room v4** schema and `applicationId: com.aistudio.meeqat.k7m2xp` so installing over earlier builds keeps every goal, draft, schedule, prayer log, and widget intact.

### Verification
- `compile_applet` succeeded.
- Unit tests passed: `ExampleUnitTest` and `GoalsVisionUnitTest` (including new `GoalPromptBuilder` and `GoalPlanParser` tests).
- Built fresh `Meeqat.apk` and `app-debug.apk`.

---

## أبرز التحديثات (العربية)

### سير عمل جديد 100% دون إنترنت (بدون شات داخلي وبدون مفاتيح API)
- **إلغاء الشات بوت الداخلي وإعدادات مفتاح Gemini بالكامل:** وداعاً لأخطاء `Firebase App Check` أو إدخال مفاتيح API أو مشاكل الكيبورد داخل المحادثة — يعمل ملف `Meeqat.apk` فوراً وبنفس الكفاءة على كل هاتف عند مشاركته عبر **واتساب أو GitHub**.
- **منشئ برومبت الأهداف:**
  - يكتب المستخدم **قائمة أهدافه بنفسه** (إضافة وحذف بلا حدود)، ويضبط **السنة المستهدفة**، **الوقت اليومي المتاح**، و**الالتزامات والقيود الحالية (اختياري)**.
  - يولّد التطبيق برومبت تدريبي دقيق (بالعربية أو الإنجليزية) يضم أهداف المستخدم نفسه والقواعد الصارمة (سؤال واحد في كل رسالة، الاعتراض على الأهداف الغامضة أو غير الواقعية، خطة «إذا… فإن»، وأول خطوة خلال 20 دقيقة)، ويطلب إنهاء المحادثة بقالب موحّد سهل الاستيراد.
  - أزرار **نسخ البرومبت** و**مشاركة** مباشرة لأي ذكاء اصطناعي خارجي (ChatGPT، Gemini، Claude، وغيرها).
- **صفحة دليل التخطيط والتعليمات:**
  - شرح هادئ في 4 خطوات مع **أمثلة مقارنة (صياغة غامضة مقابل واضحة)** وقالب نهائي فارغ جاهز للنسخ.
- **استيراد الخطة النهائية وتعبئة الحقول تلقائياً:**
  - الصق رد الذكاء الاصطناعي النهائي ← يحلّل التطبيق النص محلياً (يدعم العناوين العربية والإنجليزية وقواعد «إذا… فإن» ويتجاهل رموز Markdown) ← يعرض معاينة الحقول المستخرجة ← يفتح **نموذج الهدف** مُعبّأً بالكامل للمراجعة والتعديل والحفظ مع حفظ النص الأصلي كاملاً كمرجع.

### تطبيق أخف وأكثر خصوصية
- إزالة صلاحيتَي `INTERNET` و`ACCESS_NETWORK_STATE` ليصبح التطبيق **أوفلاين بالكامل**.
- تعطيل حزم `firebase-ai` و`firebase-appcheck` غير المستخدمة لتقليل حجم التطبيق وتسريع البناء.
- الحفاظ الكامل على قاعدة البيانات **Room v4** واسم الحزمة `com.aistudio.meeqat.k7m2xp` لضمان التحديث الآمن دون فقدان أي هدف أو مسودة أو جدول أو إحصائيات سابقة.
