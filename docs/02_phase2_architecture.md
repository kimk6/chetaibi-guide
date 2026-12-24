# المرحلة الثانية: التخطيط المعماري — منظومة شطايبي السياحية

## 1. هيكل المشروع الكامل (Monorepo)

```text
chetaibi-guide/
├── docs/                          # وثائق المراحل 1–6 وقرارات البنية وAPI والأمان
├── backend/                       # REST API (Node.js 22 + Express + SQLite / PostgreSQL-ready)
│   ├── src/
│   │   ├── config.js              # إعدادات البيئة والأمان دون أسرار مضمنة في الإنتاج
│   │   ├── db/
│   │   │   ├── schema.sql         # المخطط العلائقي والفهارس
│   │   │   ├── database.js        # طبقة الاتصال والتهيئة والمعاملات (Transactions)
│   │   │   └── seed.js            # بيانات شطايبي الموثقة + حساب مدير ابتدائي مشفر
│   │   ├── middleware/
│   │   │   ├── auth.js            # التحقق من JWT والأدوار (RBAC)
│   │   │   ├── security.js        # Rate Limiting، معالجة الأخطاء، Audit Logger
│   │   │   └── upload.js          # Multer مع فحص MIME والامتدادات والحجم الآمن
│   │   ├── utils/
│   │   │   └── validation.js      # مخططات Zod لجميع المدخلات
│   │   ├── routes/
│   │   │   ├── public.js          # القراءة العامة والمزامنة التفاضلية (/api/v1/sync)
│   │   │   ├── auth.js            # تسجيل الدخول والخروج وتغيير كلمة المرور والمعلومات
│   │   │   ├── community.js       # إرسال التقييمات والبلاغات واقتراح المعالم
│   │   │   └── admin.js           # CRUD الكامل + الاعتماد + المستخدمون + سجل التدقيق
│   │   └── server.js              # نقطة تشغيل Express وتثبيت Helmet/CORS/Static
│   ├── tests/                     # اختبارات API والأمان والمزامنة والـ RBAC الفعلية
│   ├── Dockerfile & .env.example
│   └── package.json
├── admin-web/                     # لوحة الإدارة المستقلة (React + TypeScript + Vite)
│   ├── src/
│   │   ├── api/client.ts          # عميل REST مع Authorization Bearer وإدارة انتهاء الجلسة
│   │   ├── i18n/translations.ts   # ترجمات كاملة AR (RTL) / FR (LTR)
│   │   ├── components/            # Sidebar/Drawer، KPI Cards، Modal، Status Badges، Charts
│   │   ├── pages/                 # Login، Dashboard، Places، Itineraries، Events، Emergency، Moderation، Users، AuditLogs، SyncStatus
│   │   ├── App.tsx & main.tsx
│   │   └── styles.css             # نظام التصميم المتجاوب (هاتف + حاسوب)
│   └── package.json
├── android-app/                   # تطبيق Android Native (Kotlin + Jetpack Compose + Material 3)
│   ├── app/src/main/java/dz/chetaibi/guide/
│   │   ├── data/
│   │   │   ├── local/             # Room DB + DAOs + Entities + Offline Seed Data
│   │   │   ├── remote/            # Retrofit API + DTOs + Sync Response Models
│   │   │   ├── preferences/       # DataStore (اللغة، آخر نسخة مزامنة، الإعدادات)
│   │   │   ├── sync/              # WorkManager SyncWorker (دلتا + رفع البلاغات المؤجلة)
│   │   │   └── repository/        # Offline-first repositories + Haversine utilities
│   │   ├── ui/
│   │   │   ├── theme/             # ألوان وخطوط وهوية شطايبي الساحلية
│   │   │   ├── navigation/        # BottomNav + Routes
│   │   │   ├── components/        # بطاقات، خريطة شبه الجزيرة التفاعلية، شريط عدم الاتصال، أيقونات
│   │   │   └── screens/           # 10+ شاشات أساسية ومتكاملة
│   │   ├── ChetaibiApp.kt & MainActivity.kt
│   ├── app/src/main/res/
│   │   ├── values/ & values-ar/ & values-fr/
│   │   └── drawable-nodpi/        # أصول بصرية مولّدة خاصة بهوية شطايبي
│   └── app/src/test/              # اختبارات JUnit للمستودع والمزامنة والمسافة والمنطق
└── docker-compose.yml             # تشغيل Backend + PostgreSQL مستقبلاً أو الإنتاج المحلي
```

---

## 2. مخطط الشاشات والتنقل في تطبيق Android

```mermaid
flowchart TD
    Splash["شاشة الترحيب (Splash)"] --> Onboarding["جولة تعريفية أول مرة (AR/FR)"]
    Onboarding --> Home["الرئيسية (Home)"]
    Splash --> Home

    subgraph BottomNav["شريط التنقل السفلي (5 وجهات)"]
        Home["الرئيسية"]
        Explore["استكشف (الفئات والبحث)"]
        Map["الخريطة التفاعلية"]
        Itineraries["المسارات والتراث"]
        More["المزيد (الطوارئ/المفضلة/الإعدادات)"]
    end

    Home --> PlaceDetail["تفاصيل المعلم / الشاطئ"]
    Explore --> PlaceDetail
    Map --> PlaceDetail
    PlaceDetail --> ReviewSheet["إضافة تقييم (طابور مزامنة)"]
    PlaceDetail --> ExternalNav["فتح الملاحة الخارجية (geo:)"]
    Itineraries --> ItineraryDetail["تفاصيل المسار ومحطاته"]
    ItineraryDetail --> PlaceDetail
    Itineraries --> HistoryTimeline["الخط الزمني لتاريخ شطايبي"]
    More --> Favorites["المفضلة المحفوظة"]
    More --> Emergency["الطوارئ والنقل والبحر"]
    More --> ReportForm["الإبلاغ أو اقتراح معلم"]
    More --> Settings["الإعدادات (العربية/الفرنسية، المزامنة، الخصوصية)"]
```

---

## 3. تصميم قاعدة البيانات والعلاقات (ERD)

```mermaid
erDiagram
    users ||--o{ audit_logs : performs
    users ||--o{ places : manages
    categories ||--o{ places : classifies
    places ||--o{ place_media : has
    places ||--o{ reviews : receives
    places ||--o{ itinerary_stops : included_in
    itineraries ||--o{ itinerary_stops : contains

    users {
        text id PK
        text email UK
        text full_name
        text password_hash
        text role "super_admin|editor|moderator"
        int is_active
        text created_at
    }
    categories {
        text id PK
        text slug UK
        text name_ar
        text name_fr
        text icon_key
        int sort_order
    }
    places {
        text id PK
        text category_id FK
        text slug UK
        text name_ar
        text name_fr
        text summary_ar
        text summary_fr
        text description_ar
        text description_fr
        text tips_ar
        text tips_fr
        real latitude
        real longitude
        text access_difficulty "easy|moderate|rugged"
        text swimming_status "allowed|caution|prohibited|not_applicable"
        text verification_status "verified|pending_field_check|seasonal_update"
        text source_note
        text phone
        text opening_hours
        text amenities_json
        text image_key
        text image_url
        int is_featured
        int is_published
        int version
        text updated_at
        text deleted_at
    }
    place_media {
        text id PK
        text place_id FK
        text url
        text caption_ar
        text caption_fr
        text license_note
        int sort_order
    }
    itineraries {
        text id PK
        text title_ar
        text title_fr
        text summary_ar
        text summary_fr
        real distance_km
        int duration_minutes
        text difficulty
        int is_published
        int version
        text updated_at
        text deleted_at
    }
    itinerary_stops {
        text id PK
        text itinerary_id FK
        text place_id FK
        int stop_order
        text note_ar
        text note_fr
    }
    events {
        text id PK
        text title_ar
        text title_fr
        text body_ar
        text body_fr
        text event_type "season|heritage|alert|festival"
        text starts_at
        text ends_at
        int is_published
        int version
        text updated_at
        text deleted_at
    }
    emergency_contacts {
        text id PK
        text label_ar
        text label_fr
        text number
        text category "civil_protection|police|gendarmerie|medical|maritime|municipality"
        text description_ar
        text description_fr
        int priority
        int version
        text updated_at
    }
    reviews {
        text id PK
        text place_id FK
        text author_name
        int rating
        text comment
        text status "pending|approved|rejected"
        text client_uuid UK
        text created_at
    }
    community_reports {
        text id PK
        text report_type "suggestion|issue|correction|safety"
        text place_id FK
        text title
        text details
        text reporter_contact
        real latitude
        real longitude
        text status "open|in_review|resolved|rejected"
        text admin_note
        text client_uuid UK
        text created_at
    }
    sync_meta {
        int id PK
        int global_version
        text last_changed_at
    }
    audit_logs {
        text id PK
        text actor_id FK
        text actor_email
        text action
        text entity_type
        text entity_id
        text details_json
        text created_at
    }
```

---

## 4. آلية الاتصال والمزامنة دون إنترنت (Offline-First & Delta Sync)

1. **التخزين المبدئي المضمن (Cold Start)**: يحتوي تطبيق Android على بذرة البيانات الموثقة محلياً (`ChetaibiSeedData`) تُحقن في Room عند أول تشغيل؛ يعمل التطبيق بالكامل من الثانية الأولى دون الحاجة لإنترنت.
2. **السحب التفاضلي (Pull Delta Sync)**:
   - يحتفظ التطبيق بـ `lastSyncVersion` في DataStore.
   - يطلب `GET /api/v1/sync?sinceVersion=<N>`.
   - يُرجع الخادم فقط السجلات التي تغيّر رقم نسختها (`version > N`) بما في ذلك السجلات المحذوفة منطقياً (`deleted_at IS NOT NULL`)، بالإضافة إلى `latestVersion`.
   - تُطبّق التعديلات داخل **Transaction** واحدة في Room ثم يُحدّث `lastSyncVersion`.
3. **الدفع المؤجل (Push Queue / Outbox)**:
   - عند إرسال تقييم أو بلاغ مجتمعي دون إنترنت، يُحفظ السجل في جدول `pending_submissions` محلياً مع معرّف فريد **`client_uuid` (Idempotency Key)** لمنع التكرار عند إعادة المحاولة.
   - يعمل **`WorkManager`** بقيد `NetworkType.CONNECTED` لرفع الطابور تلقائياً إلى الخادم وحذف السجلات المؤكدة من الطابور.
4. **حل التعارضات**:
   - **بيانات الدليل (Places / Events / Itineraries / Emergency)**: الخادم هو مصدر الحقيقة (Server-Authoritative Versioned Wins).
   - **المفضلة وإعدادات المستخدم**: محلية على الجهاز (Local-First) لا تتعطل أو تُمسح بالمزامنة.
   - **التقييمات والبلاغات**: الإدراج مضمون دون تكرار عبر `client_uuid` (`UNIQUE` في الخادم).

---

## 5. آلية الحماية والصلاحيات (Security & RBAC)

| الدور | الصلاحيات |
|---|---|
| **الزائر (Android App)** | قراءة البيانات المنشورة والمزامنة، إرسال تقييم/بلاغ (يخضع لمراجعة المشرف قبل النشر، ومحدود بـ Rate Limit) |
| **`moderator`** | عرض لوحة المعلومات، مراجعة التقييمات (اعتماد/رفض)، إدارة حالة البلاغات المجتمعية وإضافة ملاحظات إدارية |
| **`editor`** | صلاحيات `moderator` + إنشاء وتعديل ونشر المعالم والمسارات والفعاليات ورفع الصور وإدارة جهات الطوارئ |
| **`super_admin`** | جميع الصلاحيات + الحذف المنطقي + إدارة حسابات المشرفين والأدوار + عرض سجل التدقيق الكامل |

**ضوابط الأمن المطبقة فعلياً في الخادم**:
- تشفير كلمات المرور عبر `bcryptjs` (10 جولات salt).
- JWT (`HS256`) بصلاحية محدودة (`8h`) ومفتاح سري من متغير البيئة `JWT_SECRET` (مع توليد عشوائي آمن عند غيابه في بيئة التطوير فقط مع تحذير واضح).
- `helmet` لحماية ترويسات HTTP + سياسة `CORS` قابلة للضبط عبر `ALLOWED_ORIGINS`.
- تحديد المعدل (`express-rate-limit`): حد مشدد على `/auth/login` وحد معقول على إرسال التقييمات والبلاغات.
- التحقق الصارم من جميع المدخلات عبر **`zod`** ورفض الحقول غير الصالحة برسائل مهيكلة.
- جميع الاستعلامات **Parameterized SQL** (`?`) — صفر تركيب نصي لمدخلات المستخدم.
- رفع الصور (`multer`): حد حجم 5 MB، قائمة بيضاء لأنواع MIME والامتدادات (`jpeg`, `png`, `webp`)، إعادة تسمية عشوائية (`UUID`) لمنع `Path Traversal`.
- `audit_logs` يسجل تلقائياً كل عملية إنشاء/تعديل/حذف/اعتماد/دخول مع هوية الفاعل.
- على Android: عدم استخدام HTTP غير مشفر في الإنتاج (`usesCleartextTraffic="false"` في build الإصدار الإنتاجي مع سماح محلي فقط عبر `network_security_config` لاختبار المحاكي `10.0.2.2` / `localhost`).
