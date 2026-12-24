# توثيق واجهة برمجة التطبيقات (REST API v1)

القاعدة: `http://localhost:4000/api/v1` (أو `https://your-domain.dz/api/v1` في الإنتاج).

## 1. الواجهات العامة (للتطبيق والزوار)
- `GET /health` — حالة الخادم وأحدث `global_version`.
- `GET /categories` — قائمة الفئات الثنائية اللغة.
- `GET /places?category=<slug>&q=<search>&featured=1` — المعالم المنشورة مع متوسط التقييم المعتمد.
- `GET /places/:id` — تفاصيل المعلم + التقييمات المعتمدة + الوسائط الإضافية.
- `GET /itineraries` — المسارات السياحية مع محطاتها المرتبة.
- `GET /events` — التنبيهات الموسمية والفعاليات.
- `GET /emergency` — أرقام الطوارئ الوطنية والمحلية مرتبة حسب الأولوية.
- `GET /history` — الخط الزمني لتاريخ شطايبي.
- `GET /sync?sinceVersion=<N>` — المزامنة التفاضلية (تعيد فقط السجلات المعدّلة أو المحذوفة منطقياً بعد النسخة `N`).
- `POST /reviews` — إرسال تقييم (`status = pending` دائماً؛ يدعم `client_uuid` لمنع التكرار).
- `POST /reports` — إرسال بلاغ مجتمعي أو اقتراح معلم (يدعم `client_uuid`).

## 2. المصادقة (JWT HS256)
- `POST /auth/login` — `{ email, password }` → يعيد `{ token, expires_in, user }`. (محمي بـ Rate Limit).
- `GET /auth/me` — يتطلب `Authorization: Bearer <token>`.

## 3. لوحة الإدارة (محمية بـ JWT + RBAC)
- `GET /admin/stats` — مؤشرات اللوحة (كل الأدوار).
- `POST /admin/upload` — رفع صورة (`multipart/form-data`, حقل `image`, ≤5MB، JPEG/PNG/WebP فقط) (`super_admin`, `editor`).
- `GET /admin/places` — جميع المعالم غير المحذوفة.
- `POST /admin/places` / `PUT /admin/places/:id` (`super_admin`, `editor`).
- `DELETE /admin/places/:id` — حذف منطقي يظهر في المزامنة (`super_admin`).
- `GET / POST / DELETE /admin/itineraries` (انظر الصلاحيات في `src/routes/admin.js`).
- `GET / POST / DELETE /admin/events`.
- `GET / POST / DELETE /admin/emergency`.
- `GET /admin/reviews?status=pending|approved|rejected` + `PATCH /admin/reviews/:id` (`super_admin`, `editor`, `moderator`).
- `GET /admin/reports` + `PATCH /admin/reports/:id` (`super_admin`, `editor`, `moderator`).
- `GET / POST / PATCH /admin/users` (`super_admin` فقط).
- `GET /admin/audit-logs` (`super_admin` فقط).
