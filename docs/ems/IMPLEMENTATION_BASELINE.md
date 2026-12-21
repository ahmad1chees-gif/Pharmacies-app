# جرد التنفيذ الفعلي (`IMPLEMENTATION_BASELINE.md`)

- **المرجع الأم:** [`EMS_OVERVIEW.md`](./EMS_OVERVIEW.md)
- **سجل القرارات المرتبط:** [`DECISION_REGISTER.md`](./DECISION_REGISTER.md)
- **المرجع التقني السابق:** [`../ARCHITECTURE.md`](../ARCHITECTURE.md) و[`../DATABASE_STRATEGY.md`](../DATABASE_STRATEGY.md)
- **تاريخ الفحص المباشر على القرص:** `2026-12-20`

> **القاعدة الأساسية:** لا يُعتبر وجود اسم حزمة أو تعليق توثيقي أو بطاقة محجوزة في الواجهة دليلاً على وجود وظيفة تجارية منفذة.

---

## 1. ملخص البنية والأدوات الموثقة على القرص

| البند | القيمة الموثقة من ملفات البناء | المصدر |
|---|---|---|
| `namespace` / `applicationId` | `com.example` / `com.aistudio.pharmaeco.qxmvrt` | `app/build.gradle.kts:9,13` |
| `minSdk` / `targetSdk` / `compileSdk` | `24` / `37` / `37` (`minorApiLevel = 0`) | `app/build.gradle.kts:10,14-15` |
| `versionCode` / `versionName` | `1` / `1.0` | `app/build.gradle.kts:16-17` |
| AGP / Kotlin / KSP | `9.1.1` / `2.4.21` / `2.3.14` | `gradle/libs.versions.toml:2,11,13` |
| Room | `2.7.0` (`runtime`, `ktx`, `compiler` via KSP) | `gradle/libs.versions.toml:15-17` |
| Compose BOM | `2026.06.01` | `gradle/libs.versions.toml:12` |
| Navigation Compose / Activity Compose / Core KTX | `2.8.9` / `1.10.1` / `1.18.0` | `gradle/libs.versions.toml:3,10,14` |
| Coroutines / Robolectric | `1.10.2` / `4.16.1` (`forkEvery = 1L`) | `gradle/libs.versions.toml:18,24-25,37`, `app/build.gradle.kts:66` |
| حجم الكود الرئيسي | **35 ملف Kotlin — 2,758 سطراً** | فحص مباشر `wc -l` |
| حجم كود الاختبارات | **6 ملفات Kotlin — 401 سطراً** (`app/src/test/`) | فحص مباشر `wc -l` |
| أذونات الإنترنت / Firebase | **معدومة** (لا `INTERNET` في `AndroidManifest.xml`؛ تبعيات Firebase/Retrofit معلّقة) | `AndroidManifest.xml`, `app/build.gradle.kts:92-134` |

---

## 2. مصفوفة التحقق للمجالات الأحد عشر المطلوبة

| المجال | حالة التنفيذ | حالة التحقق | الدليل الفعلي على القرص |
|---|---|---|---|
| **1. Room Database, Entities & DAOs** | `IMPLEMENTED` (تأسيسي فقط) / التجارية: `NOT IMPLEMENTED` | `VERIFIED` (تأسيسي فقط) | `PharmaDatabase.kt` يضم كياناً واحداً فقط: `SystemMetadataEntity` (`system_metadata`) وDAO واحداً (`SystemMetadataDao`: `observeAll`, `observeByKey`, `getByKey`, `upsertAll`, `count`). وضع `WRITE_AHEAD_LOGGING` و`PRAGMA foreign_keys = ON` داخل `DatabaseProvider.kt:35,45`. **صفر كيانات تجارية.** |
| **2. Schema v1 (`1.json`)** | **`IMPLEMENTED`** | `NOT VERIFIED` (لم تُقارن بعد عبر `MigrationTestHelper`) | **موجود فعلياً على القرص:** `app/schemas/com.example.database.PharmaDatabase/1.json` (`1,283` بايت، `formatVersion: 1`, `version: 1`, `identityHash: b50b27e67c69bd3fb0beb28890cc0f09`, جدول واحد: `system_metadata`). **تحديث `Phase A.1`:** تمت مواءمة `ARCHITECTURE.md` و`DATABASE_STRATEGY.md` و`ROADMAP.md` (`DOC-01` معالج). |
| **3. Database Version & Migrations** | `IMPLEMENTED` (الأساس `v1` فقط) / `Migration B`: `NOT IMPLEMENTED` | `NOT VERIFIED` (لا ترحيلات للاختبار) | `DatabaseMigrations.kt:16-19`: `DATABASE_NAME = "pharmaceutical_ecosystem.db"`, `DATABASE_VERSION = 1`, `ALL_MIGRATIONS = emptyArray()`. لا يوجد `fallbackToDestructiveMigration`. لا توجد أي ترحيلات `v1 -> v2`. |
| **4. المعاملات الذرية (Atomic Transactions)** | `NOT IMPLEMENTED` | `NOT VERIFIED` | صفر تطابق لـ `withTransaction` أو `@Transaction` في `app/src/main/`. `SystemStatusRepositoryImpl.ensureFoundationInitialized()` تنفذ `getByKey()` ثم `upsertAll()` خارج أي معاملة (`L46-L86`). |
| **5. Idempotency & `SHA-256` (`D28`)** | `NOT IMPLEMENTED` (تجاري) | `NOT VERIFIED` (تجاري) | صفر تطابق لـ `idempotency` أو `SHA-256` أو `sha256` أو `MessageDigest` في `app/src/main/`. الاستثناء التأسيسي الوحيد هو عدم الكتابة فوق `foundation.initialized_at_ms` إن وُجد (فحص بسيط خارج معاملة، ليس `idempotency` تجارياً). |
| **6. حركات المخزون (Inventory Movements)** | `NOT IMPLEMENTED` | `NOT VERIFIED` | صفر جداول أو نماذج أو DAOs للمنتجات أو الدفعات أو حركات المخزون أو `FEFO`. |
| **7. القيود المالية (Financial Postings)** | `NOT IMPLEMENTED` | `NOT VERIFIED` | صفر جداول أو خدمات للمبيعات أو المشتريات أو المدفوعات أو التخصيص أو الدفعات المقدمة (`D27`). |
| **8. سجل التدقيق (Audit Trail)** | `NOT IMPLEMENTED` | `NOT VERIFIED` | صفر تطابق لـ `audit_log` أو جدول تدقيق append-only في `app/src/main/`. |
| **9. دقة المبالغ (Money Precision)** | `NOT IMPLEMENTED` | `NOT VERIFIED` | صفر تطابق لـ `BigDecimal` أو `Double` أو `Float` أو أنواع `Money` مخصصة في `app/src/main/`. سياسة القطع/التقريب (`C-47`) غير محسومة. |
| **10. آلية إعادة المحاولة (Retry — `T38`)** | `NOT IMPLEMENTED` | `NOT VERIFIED` | صفر محرك `retry` بفاصل `0 / 25 / 75 / 150 ms` في `app/src/main/`. دالة `HomeViewModel.retry()` هي فقط لإعادة محاولة تحميل شاشة البداية (`UI`). |
| **11. تغطية الاختبارات (Test Coverage)** | `IMPLEMENTED` (`12` اختبار أساس) / `43` اختباراً مخططاً: `NOT IMPLEMENTED` | `VERIFIED` جزئياً (وفق التشغيل الموحد السابق) | توجد فعلياً **`12`** دالة `@Test` في `app/src/test/` (+ قالب `ExampleInstrumentedTest.kt` واحد في `androidTest/` غير مشغّل لعدم توفر emulator/ADB). راجع القسم 3 أدناه. |

---

## 3. جرد الاختبارات الفعلية الـ12 (`app/src/test/`)

| الملف | العدد | SDK / النوع | الأسماء الموثقة |
|---|---:|---|---|
| `FoundationRobolectricTest.kt` | `5` | Robolectric (`@Config(sdk = [36])`) | تحقق الهوية وRTL؛ تهيئة `system_metadata` وخلو DB من الجداول التجارية؛ `WAL` + `foreign_keys`؛ انتقال `HomeViewModel` إلى `Ready`؛ `HomeScreen` RTL |
| `AppStartupApi29RobolectricTest.kt` | `3` | Robolectric (`@Config(sdk = [29])`) | إطلاق `MainActivity` حتى `RESUMED`؛ عرض `NavigationBar` (`w412dp`)؛ عرض `NavigationRail` (`w840dp`) |
| `AppStartupApi36RobolectricTest.kt` | `1` | Robolectric (`@Config(sdk = [36])`) | إطلاق `MainActivity` حتى `RESUMED` |
| `AppDestinationUnitTest.kt` | `1` | JVM Unit Test | تحقق 3 عناصر غير `null` وغير مكررة بالترتيب |
| `ExampleRobolectricTest.kt` | `1` | Robolectric (`@Config(sdk = [36])`) | قراءة نص من `Context` (قالب) |
| `ExampleUnitTest.kt` | `1` | JVM Unit Test | `addition_isCorrect` (قالب) |
| **المجموع الفعلي** | **`12`** | JVM / Robolectric (`forkEvery = 1L`) | — |

> **ملاحظة مهمة:** لم يُعد تشغيل `./gradlew :app:testDebugUnitTest` خلال هذه المهمة لأنها مراجعة وثائقية `READ-ONLY` بلا أي تعديل كود؛ النتائج الخضراء (`12/12 PASS`) تعود للتشغيل الموحد السابق، كما لم تُجرَ اختبارات شاشات ثانوية (`SystemInfoScreen`, `DesignIdentityScreen`) أو اختبارات إغلاق/إعادة فتح قاعدة بيانات فعلية على القرص أو اختبار `sqlite_version()` على API 29.

---

## 4. ملاحظات صريحة على Manifest والأمان وإعدادات النسخ الاحتياطي
- **`AndroidManifest.xml:7`:** `android:allowBackup="true"` مع ملفي قواعد فارغين فعلياً (`backup_rules.xml` و`data_extraction_rules.xml` يحويان تعليقات قالب فقط). يُعد ذلك خطراً على سلامة لقطات SQLite/WAL وخصوصية بيانات الصيدلية مستقبلاً.
- **`SystemMetadataDao.kt:21`:** يستخدم `OnConflictStrategy.REPLACE` (مقبول مؤقتاً للجدول التقني البسيط فقط، وممنوع نسخه إلى الجداول العلائقية التجارية).
- **`SystemStatusRepositoryImpl.kt:88`:** يلتقط `catch (throwable: Throwable)` دون إعادة رمي `CancellationException`.
- **`SystemStatusRepositoryImpl.kt:36-37`:** يمرّر `isOfflineFirstOnly = true` و`commercialTablesCreated = false` كقيم ثابتة (`hardcoded`) بدلاً من فحص DB الفعلي.
- **مفتاح التوقيع المؤقت:** `debug.keystore` و`debug.keystore.base64` موجودان في الجذر (`android-debug-apk.yml` يولّد مفتاحاً مؤقتاً فقط في CI ولا يعتمد على `debug.keystore.base64`).
