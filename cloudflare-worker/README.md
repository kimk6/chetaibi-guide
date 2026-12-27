# دليل شطايبي السياحي — Cloudflare Workers + D1 + R2

نسخة السحابة المجانية (بدون خادم VPS) لخادم **دليل شطايبي السياحي** ولوحة الإدارة:

- **Worker & Static Assets:** `chetaibi-guide` (`https://chetaibi-guide.abdelhakim-kassis.workers.dev`)
- **D1 (SQLite):** `chetaibi-guide-db` (`0ef33547-9fab-45da-b579-9d079778fff4` — منطقة `WEUR`)
- **R2 (تخزين الصور):** `chetaibi-guide-media` (منطقة `WEUR`, `Standard`)
- **الأسرار (Secrets):** `JWT_SECRET` (محفوظ داخل Cloudflare Workers Secrets، وليس في الكود)

## هيكل المجلد
- `src/index.js`: جميع مسارات الـ API (العامة، التزامن التفاضلي `/sync`، المصادقة، المجتمع، الإدارة، ورفع/بث الصور من R2 عبر `/uploads/*`).
- `src/crypto.js`: تشفير كلمات المرور `PBKDF2-SHA256` (100,000 دورة) وتوقيع/التحقق من JWT `HS256` عبر Web Crypto.
- `src/validation.js`: التحقق من المدخلات بدون تبعيات خارجية (يمنع روابط `javascript:` ويتحقق من نطاق الإحداثيات).
- `schema.sql`: هيكل جداول D1.
- `seed.sql`: البيانات الأولية للمشروع (دون أي كلمات مرور).
- `public/`: نسخة مبنية من لوحة الإدارة (`admin-web/dist`) جاهزة للرفع كـ Workers Static Assets.
- `wrangler.jsonc`: إعداد النشر عبر Wrangler أو **Cloudflare Workers Builds (GitHub)**.

## إعادة النشر أو تحديث لوحة الإدارة
```bash
# 1) إعادة بناء لوحة الإدارة عند أي تعديل:
cd ../admin-web && npm run build
cd ../cloudflare-worker && rm -rf public && cp -r ../admin-web/dist public

# 2) النشر على Cloudflare (بعد تسجيل الدخول بـ npx wrangler login):
npx wrangler deploy
```

## إعدادات تطبيق Android
في شاشة **الإعدادات ← رابط الخادم** أدخل:
```
https://chetaibi-guide.abdelhakim-kassis.workers.dev/api/v1/
```
ولبناء APK يكون هذا الرابط فيه افتراضياً:
```bash
cd ../android-app
gradle assembleDebug -PAPI_BASE_URL=https://chetaibi-guide.abdelhakim-kassis.workers.dev/api/v1/
```

## ملاحظات أمنية
- لا ترفع أبداً `JWT_SECRET` أو كلمات المرور إلى Git.
- لتدوير السر: `npx wrangler secret put JWT_SECRET`.
- لتغيير كلمة سر المدير، يمكن فعل ذلك من لوحة التحكم (تبويب المستخدمين ← تحديث كلمة المرور).
'..
