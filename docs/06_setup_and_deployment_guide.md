# دليل التشغيل والإعداد والنشر — منظومة شطايبي السياحية

## 1. المتطلبات المسبقة
- **الخادم (Backend)**: Node.js 22+ (يدعم `node:sqlite` مدمجاً دون تجميع إضافي).
- **لوحة الإدارة (Admin Web)**: Node.js 20+ وnpm.
- **تطبيق Android Native**: Android Studio (Koala/Ladybug+) أو Gradle 8.8 + JDK 17/21 + Android SDK `35`.

---

## 2. تشغيل الخادم ولوحة الإدارة محلياً

```bash
# 1) تهيئة وتشغيل الخادم (المنفذ 4000)
cd backend
cp .env.example .env
# عدّل JWT_SECRET و BOOTSTRAP_ADMIN_PASSWORD في بيئة الإنتاج!
npm install
npm run seed
npm start
```

- فحص صحة الخادم: `http://localhost:4000/api/v1/health`
- لوحة الإدارة (مبنية ومقدّمة مباشرة من الخادم): `http://localhost:4000/admin/`
- أو تشغيل لوحة الإدارة في وضع التطوير المستقل:
  ```bash
  cd admin-web
  npm install
  npm run dev   # http://localhost:5173
  ```

### بيانات الدخول الافتراضية لبيئة التطوير (غيّرها فوراً!)
- البريد الإلكتروني: `admin@chetaibi-guide.dz`
- كلمة المرور: عبر متغير البيئة `BOOTSTRAP_ADMIN_PASSWORD` (في `.env.example`: `ChangeMe@Chetaibi2026!`)

---

## 3. بناء وتشغيل تطبيق Android Native وإنتاج APK

```bash
cd android-app
# بناء APK للتطوير (يرتبط بمحاكي Android عبر http://10.0.2.2:4000/api/v1/)
gradle testDebugUnitTest assembleDebug

# أو لبناء نسخة مرتبطة بخادم HTTPS حقيقي:
gradle assembleDebug -PAPI_BASE_URL=https://api.chetaibi-guide.dz/api/v1/

# مسار ملف APK الناتج:
# app/build/outputs/apk/debug/app-debug.apk
```

### التوقيع الإنتاجي (Release APK / AAB)
1. أنشئ مفتاح توقيع خاص:
   `keytool -genkey -v -keystore chetaibi-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias chetaibi`
2. لا ترفع ملف `.jks` أو كلمات المرور إلى Git.
3. أضف `signingConfigs` عبر متغيرات البيئة ثم شغّل `gradle assembleRelease -PAPI_BASE_URL=https://...`.

---

## 4. النشر الإنتاجي (Self-Hosted عبر Docker + HTTPS)
1. جهّز خادماً بنظام Linux مع Nginx/Caddy لإنهاء TLS/HTTPS تلقائياً.
2. أنشئ ملف `.env` بجوار `docker-compose.yml` يحتوي على:
   - `JWT_SECRET` (بطول 64 حرفاً عشوائياً عبر `node -e "console.log(require('crypto').randomBytes(48).toString('hex'))"`)
   - `BOOTSTRAP_ADMIN_PASSWORD` (كلمة مرور قوية)
   - `ALLOWED_ORIGINS=https://admin.your-domain.dz`
3. شغّل `docker compose up -d --build`.
4. للترقية من SQLite إلى PostgreSQL عند تضخم عدد المستخدمين المتزامنين: استبدل طبقة الاتصال في `backend/src/db/database.js` بنفس مخطط الجداول الوارد في `schema.sql` مع تعديل أنواع `TEXT/REAL/INTEGER` القياسية.

---

## 5. ما تم تنفيذه فعلياً وما يحتاج إعداداً خارجياً

### منفّذ ومختبَر فعلياً
- قاعدة بيانات علائقية كاملة + بذرة بيانات حقيقية وموثقة لبلدية شطايبي (12 معلماً، 3 مسارات، 3 فعاليات/تنبيهات، 7 أرقام طوارئ وطنية، 5 محطات تاريخية).
- خادم REST API متكامل مع JWT، RBAC، Rate Limiting، Helmet، Zod، رفع صور آمن، سجل تدقيق، ومزامنة تفاضلية.
- لوحة إدارة مستقلة ثنائية اللغة (عربي RTL / فرنسي LTR) متجاوبة على الهاتف والحاسوب.
- تطبيق Android Native (Kotlin + Jetpack Compose + Material 3 + Room + Retrofit + WorkManager + DataStore + خريطة متجهية دون إنترنت + تبديل AR/FR لحظي).

### يحتاج إعداداً خارجياً قبل الإطلاق الرسمي للجمهور
1. **اسم نطاق وشهادة HTTPS/TLS** وخادم استضافة دائم (VPS أو سحابة).
2. **التصوير الميداني الرسمي والمرخّص** لرفع صور حقيقية عبر لوحة الإدارة بدل الرسومات التوضيحية المضمنة.
3. **التحقق الميداني من البيانات التجارية والموسمية**: الفنادق والمنازل المؤجرة، أرقام المطاعم، مواعيد الحافلات المحدثة، وقرار الولاية السنوي للشواطئ المسموحة للسباحة.
4. **مفتاح توقيع Release Keystore** وحساب Google Play Console إذا رغبتم بالنشر في المتجر.
5. *(اختياري لاحقاً)*: مزود إشعارات فورية (Firebase Cloud Messaging) أو خدمة تخزين وسائط S3/R2، وبلاطات خرائط MBTiles محلية إضافية.
