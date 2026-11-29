# معماری هوش مصنوعی روزیار — Phase 1

وضعیت: **طراحی** (قراردادها، بدون وابستگی به مدل). کد فقط وقتی نوشته می‌شود که طبق بخش ۸ مرحله‌اش برسد.
مبنا: `docs/AI_READINESS.md` و «نقشه راه جامع AI».

## ۱. اصول (غیرقابل تغییر بدون تأیید)

1. **مدل پیشنهاد می‌دهد، کد اجرا می‌کند.** هیچ مدل (قواعد/محلی/ابری) به دیتابیس یا Repository دسترسی ندارد؛ فقط
   «فراخوانی ابزار» ساختارمند تولید می‌کند و Action Engine آن را اعتبارسنجی و اجرا می‌کند.
2. **Local-first.** هر پردازشی که با مدل محلی/قواعد ممکن است، محلی انجام شود. ابر فقط اختیاری و با رضایت جدا.
3. **سه محور مستقل مجوز:** بخش داده × سطح دسترسی (خواندن/تحلیل/اجرا) × مقصد (محلی/ابری). انتخاب یک بخش برای
   دسترسی محلی هیچ‌گاه به معنی اجازه ارسال به ابر نیست.
4. **یک مسیر اجرا.** رابط کاربری و AI از **همان use caseها** استفاده می‌کنند (پیش‌نیاز G1)؛ یادآوری‌ها، تاریخچه
   و سابقه عملیات همیشه یک‌سان ثبت می‌شوند.
5. **هر تغییر: پیش‌نمایش ← تأیید ← اجرا ← بازخوانی از دیتابیس ← ثبت سابقه.** «انجام شد» فقط پس از بازخوانی.
6. **جواب‌های عددی را کد می‌دهد.** آمار، برنامه‌ریزی و گزارش از توابع خالص موجود می‌آید؛ مدل فقط بیان و انتخاب ابزار.
7. **شکست امن:** خروجی نامعتبر، کمبود منابع یا قطع مدل ← بازگشت به Provider قواعد‌محور یا پیام روشن؛ هرگز حدس و اجرا.
8. **قابل تعویض:** Provider، مدل و ابزارها پشت قرارداد؛ هیچ کلاسی از معماری به یک مدل خاص وابسته نیست.

## ۲. نمودار

```mermaid
flowchart LR
  UI[رابط: گفت‌وگو / صدا / پیشنهاد فعال] --> Core[Assistant Core]
  Core --> Ctx[Context Providers]
  Core --> Prov[Model Provider: قواعد | محلی | ابری]
  Core --> Eng[Action Engine]
  Ctx --> Perm[Permission Engine]
  Prov --> Perm
  Eng --> Perm
  Eng --> Tools[Tools]
  Tools --> UC[Use cases]
  UC --> Repo[Repositories]
  Repo --> DB[(Room)]
  Eng --> Log[(Action Log)]
  Core --> Mem[Living Memory]
  Mem --> Perm
  Beh[Behavior Engine] --> Ctx
  Pro[Proactive Engine] --> Core
  Beh --> DB
```

## ۳. نقشه بسته‌ها

```
domain/ai/
  core/        AssistantRequest, AssistantResponse, Conversation, ContextBudget
  provider/    ModelProvider, ModelRequest, ModelResult, ProviderInfo
  tool/        ToolSpec, ToolCall, Tool, Preview, ToolOutcome, UndoRecipe
  permission/  DataScope, AccessLevel, Destination, PermissionGrant, PermissionEngine, Decision
  action/      ActionPlan, ActionEngine, ApprovalPolicy
  memory/      MemoryItem, MemoryKind, MemoryStore            (Phase 2)
  context/     ContextProvider, ContextBlock, Redaction
data/ai/       پیاده‌سازی‌ها (Room/DataStore)، RulesProvider، (بعداً LocalProvider، CloudProvider)
feature/ai/    صفحه گفت‌وگو، مدیریت مجوزها، مدیریت حافظه، سابقه عملیات
```

دستیار قواعد‌محور موجود (`domain/ai/RuleBasedParser`، `feature/ai/AssistantViewModel`) در Phase 1 به `RulesProvider` و
ابزارهای ثبت‌شده منتقل می‌شود؛ رفتار و آزمون‌هایش حفظ می‌شود.

## ۴. قراردادها (امضای Kotlin، شکل نهایی در پیاده‌سازی)

### ۴.۱ مجوزها
```kotlin
enum class DataScope { TASKS, HABITS, GOALS, CALENDAR, PLANNER, JOURNAL, FOCUS, REPORTS, SETTINGS, PROFILE_NAME }
enum class AccessLevel { READ, ANALYZE, EXECUTE }          // هر سطح جدا و مستقل
enum class Destination { LOCAL, CLOUD }

data class PermissionGrant(val scope: DataScope, val level: AccessLevel, val destination: Destination,
                           val grantedAt: Instant)          // پیش‌فرض: هیچ grantی وجود ندارد

sealed interface Decision {
    data object Allowed : Decision
    data class Denied(val reason: String) : Decision
    data class NeedsConsent(val scope: DataScope, val level: AccessLevel, val destination: Destination,
                            val whatWillBeShared: String) : Decision   // برای ابر: هر بار/هر نوع
}
interface PermissionEngine {
    fun check(scope: DataScope, level: AccessLevel, destination: Destination): Decision
    suspend fun grant(g: PermissionGrant); suspend fun revoke(scope: DataScope, level: AccessLevel, destination: Destination)
    fun observeGrants(): Flow<List<PermissionGrant>>
}
```
قواعد: ژورنال پیش‌فرض بدون هیچ دسترسی؛ `PROFILE_NAME` فقط نام نمایشی (ایمیل/تلفن هیچ‌وقت)؛ ابر برای همه بخش‌ها
پیش‌فرض خاموش؛ `ANALYZE` بدون `READ` معنی ندارد؛ `EXECUTE` بدون `READ` رد می‌شود؛ لغو فوراً اثر می‌کند و ثبت می‌شود.

### ۴.۲ Model Provider
```kotlin
enum class ProviderKind { RULES, LOCAL, CLOUD }
data class ProviderInfo(val id: String, val kind: ProviderKind, val displayName: String,
                        val needsNetwork: Boolean, val supportsToolCalls: Boolean, val maxContextTokens: Int)

data class ModelRequest(val messages: List<ChatTurn>, val context: List<ContextBlock>,
                        val tools: List<ToolSpec>, val maxOutputTokens: Int, val timeoutMs: Long,
                        val destination: Destination)       // CLOUD فقط با رضایت صادرشده
sealed interface ModelResult {
    data class Text(val text: String) : ModelResult
    data class ToolCalls(val calls: List<ToolCall>, val reasoning: String? = null) : ModelResult
    data class Failure(val kind: FailureKind, val detail: String?) : ModelResult
}
enum class FailureKind { UNAVAILABLE, RESOURCE_LIMIT, INVALID_OUTPUT, TIMEOUT, CANCELLED, NOT_PERMITTED }
interface ModelProvider { val info: ProviderInfo; suspend fun generate(request: ModelRequest): ModelResult
                          suspend fun release() /* آزادسازی RAM */ }
```
زنجیره شکست: `LOCAL` ← خطا ← `RULES` ← پیام روشن. `CLOUD` هرگز خودکار جایگزین `LOCAL` نمی‌شود مگر رضایت صادر شده باشد.

### ۴.۳ ابزار (Tool)
```kotlin
enum class Risk { LOW, MEDIUM, HIGH }                       // HIGH: حذف، عملیات گروهی، تغییر تنظیمات حساس
data class ToolSpec(val id: String, val title: String, val modelDescription: String,
                    val params: JsonSchema, val scope: DataScope, val level: AccessLevel,
                    val risk: Risk, val reversible: Boolean)
data class ToolCall(val toolId: String, val args: JsonObject)

interface Tool {
    val spec: ToolSpec
    suspend fun validate(args: JsonObject): ValidationResult              // نوع، بازه، موجودیت
    suspend fun preview(args: JsonObject): Preview                        // آنچه تغییر می‌کند، به زبان کاربر
    suspend fun execute(args: JsonObject): ToolOutcome                    // فقط از use caseها
    suspend fun undo(recipe: UndoRecipe): ToolOutcome                     // اگر reversible
}
data class Preview(val lines: List<ChangeLine>, val warnings: List<String>, val affectedCount: Int)
data class ToolOutcome(val verified: Boolean, val message: String, val undo: UndoRecipe?)
```
`verified` یعنی نتیجه از دیتابیس بازخوانی و با درخواست مطابق شد. ابزار خواندنی `preview` ندارد و خروجی‌اش متن/عدد محاسبه‌شده است.

### ۴.۴ Action Engine و سیاست تأیید
```kotlin
data class ActionPlan(val calls: List<ToolCall>, val source: ActionSource /* USER | AI | SYSTEM */)
interface ActionEngine {
    suspend fun prepare(plan: ActionPlan): PreparedPlan          // validate + permission + preview تجمیعی
    suspend fun execute(prepared: PreparedPlan, approval: Approval): List<ToolOutcome>
    suspend fun undo(logId: Long): ToolOutcome
}
```
| نوع عملیات | سیاست |
|---|---|
| خواندن/تحلیل (LOW، بدون تغییر) | بدون تأیید؛ ثبت در سابقه اختیاری |
| نوشتن عادی (ثبت/ویرایش، قابل بازگشت) | پیش‌نمایش + تأیید |
| MEDIUM چندمرحله‌ای | **یک** پیش‌نمایش تجمیعی از همه مراحل + یک تأیید؛ اجرا ترتیبی؛ در اولین شکست توقف و گزارش |
| HIGH (حذف، گروهی، تنظیمات حساس) | پیش‌نمایش با تعداد دقیق + تأیید صریح جدا (مثلاً تایپ/نگه‌داشتن)؛ هرگز در طرح چندمرحله‌ای مخفی نشود |
| ابری + داده شخصی | رضایت جدا با نمایش دقیق «چه چیزی ارسال می‌شود» پیش از هر ارسال |

هر اجرا یک ردیف `action_log` (✓ جدول آماده است) با منبع، ابزار، پارامترها، نتیجه و `undoJson` می‌نویسد. لغو از همین ردیف انجام و علامت می‌خورد.

### ۴.۵ Context
```kotlin
data class ContextBlock(val scope: DataScope, val title: String, val text: String, val approxTokens: Int,
                        val fields: Set<String> /* برای شفافیت: چه فیلدهایی آمده */)
interface ContextProvider { val scope: DataScope
    suspend fun build(query: String, budget: Int, destination: Destination): ContextBlock? } // null = دسترسی نیست
```
- هر Provider قبل از ساخت، از `PermissionEngine` می‌پرسد؛ بدون `READ` برای آن مقصد ← `null`.
- سهم هر بخش از بودجه توکن محدود؛ اولویت با نزدیک‌ترین زمان و مرتبط‌ترین به پرسش.
- فیلتر ابر سخت‌گیرانه‌تر: عنوان‌ها کوتاه‌شده، بدون متن ژورنال/توضیحات، بدون شناسه‌های داخلی.
- Context خلاصه ساختارمند است (نه dump جدول)، و برای کاربر قابل نمایش («AI این‌ها را دید»).

### ۴.۶ حافظه (Phase 2؛ قرارداد از حالا ثابت)
```kotlin
enum class MemoryKind { FACT, PREFERENCE, INFERENCE }
data class MemoryItem(val id: Long, val kind: MemoryKind, val text: String, val source: MemorySource /* USER_STATED | CONFIRMED | OBSERVED */,
                      val confidence: Float, val createdAt: Instant, val confirmedAt: Instant?, val expiresAt: Instant?)
```
فقط `FACT`/`PREFERENCE` **تأییدشده** وارد Prompt می‌شوند. `INFERENCE` فقط به‌صورت «آیا درست است؟» به کاربر نمایش داده می‌شود
و پس از تأیید به PREFERENCE/FACT تبدیل می‌شود. بازیابی با جست‌وجوی متنی Room (FTS) ؛ حذف/ویرایش توسط کاربر فوری و کامل.

## ۵. نمونه: «برنامه فردام رو سبک‌تر کن»

1. **Core** درخواست را با Context مجاز (`PLANNER`/`TASKS`/`CALENDAR` با `READ`) به Provider می‌دهد.
2. Provider ابزارهای خواندنی را می‌خواهد: `planner.analyzeDay(فردا)` ← خروجی محاسبه‌شده (بار، تعارض، وظایف کم‌اولویت) از `planDay`.
3. Provider طرح پیشنهاد می‌دهد: `tasks.move(id…, به پس‌فردا)` برای ۳ وظیفه کم‌اولویت.
4. **Action Engine** اعتبارسنجی، بررسی `EXECUTE` روی `TASKS`، و **یک پیش‌نمایش تجمیعی** («۳ وظیفه از فردا به پس‌فردا می‌روند، بار روز ۶.۵ ← ۳ ساعت») می‌سازد.
5. کاربر تأیید می‌کند ← اجرا از طریق `SaveTaskUseCase` (یادآوری/تاریخچه خودکار) ← بازخوانی ← ثبت `action_log` با `undoJson`.
6. پیام نهایی فقط بر پایه‌ی بازخوانی؛ دکمه «بازگردانی» از سابقه.

## ۶. خطا، منابع و هم‌زمانی

- هم‌زمان فقط **یک** استنتاج؛ درخواست بعدی صف یا لغو می‌شود. لغو با Coroutine cancellation.
- مهلت (timeout) هر درخواست؛ بیش از آن ← `TIMEOUT` و بازگشت به قواعد.
- مدل فقط هنگام نیاز بارگذاری؛ پس از بی‌کاری (قابل‌تنظیم) `release()`؛ در فشار حافظه فوراً.
- بودجه Context ثابت و تخمینی؛ تجاوز ← خلاصه‌سازی، نه برش بی‌هدف.
- هیچ پردازش سنگین AI در پس‌زمینه بدون تنظیم صریح کاربر؛ پیش‌قدمی (Phase 8) با سقف روزانه و ساعت سکوت.
- خطاها به زبان ساده برای کاربر؛ جزئیات فنی فقط در سابقه.

## ۷. برنامه تست

| لایه | آزمون |
|---|---|
| Permission Engine | ماتریس کامل بخش × سطح × مقصد؛ ابر پیش‌فرض بسته؛ لغو فوری؛ ژورنال بسته |
| Tool | اعتبارسنجی پارامتر، پیش‌نمایش = آنچه اجرا می‌شود، بازخوانی، undo |
| Action Engine | سیاست تأیید برای هر Risk؛ توقف در اولین شکست؛ طرح چندمرحله‌ای؛ لاگ و لغو |
| Provider | آزمون قرارداد مشترک (Fake/Rules/بعدی‌ها): خروجی نامعتبر ← `INVALID_OUTPUT`، timeout، cancel |
| Context | رعایت مجوز و بودجه؛ فیلتر ابر؛ عدم نشت ایمیل/تلفن |
| سراسری | جریان کامل با Provider جعلی که ابزار فراخوانی می‌کند، تا لاگ و لغو |
| دستگاه (Phase 3+) | Benchmark فارسی، RAM/باتری/دما، پایداری طولانی |

## ۸. مراحل تحویل Phase 1 (هر مرحله مستقل، قابل‌تست، با CI سبز)

| گام | خروجی | معیار پذیرش |
|---|---|---|
| 1a ✓ | G3 تاریخچه وظایف (`completedAt`, `task_events`) و G2 جدول `action_log` + پشتیبان | Migration ۷←۸ و آزمون‌ها سبز |
| 1b | G1 لایه عملیات یکپارچه: use case برای عادت/هدف/ژورنال/رویداد/تمرکز؛ ViewModelها بدون تغییر رفتار از آن‌ها استفاده کنند | آزمون‌های موجود سبز + آزمون جدید use caseها (یادآوری و تاریخچه همان‌جا) |
| 1c | G4 رجیستری تنظیمات تایپ‌دار + صفحه تنظیمات | هر تنظیم: کلید، نوع، بازه، «قابل‌تغییر توسط AI؟» |
| 1d | قراردادهای §۴ به‌صورت کد خالص + Provider جعلی برای آزمون | آزمون قرارداد Provider |
| 1e | Permission Engine + ذخیره‌سازی + صفحه «مجوزهای هوش مصنوعی» | ماتریس آزمون کامل؛ لغو فوری |
| 1f | Action Engine + ابزارهای فعلی دستیار (ثبت/انتقال/انجام/یادداشت) + RulesProvider + سابقه عملیات با لغو | جریان سراسری با لاگ و بازگردانی |

## ۹. موارد باز (نیاز به تأیید شما؛ مانع شروع Phase 1 نیستند)

- **سیاست تأیید §۴.۴** (به‌ویژه «یک تأیید تجمیعی برای طرح چندمرحله‌ای» و «HIGH جدا»).
- **فهرست بخش‌های `DataScope`** و پیش‌فرض‌ها (ژورنال بسته، ابر بسته).
- **مجوز اینترنت (D2)** قبل از Phase 3؛ **رویکرد ابر (D3)** قبل از Phase 9؛ **حدود پیش‌قدمی (D4)** قبل از Phase 8.
