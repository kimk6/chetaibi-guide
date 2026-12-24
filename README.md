# دليل شطايبي السياحي | Chétaïbi Tourism Guide

منظومة سياحية متكاملة مخصصة لبلدية **شطايبي** بولاية عنابة (الجزائر)، مبنية وفق منهجية مرحلية صارمة (بحث وتحليل ← تخطيط معماري ← تصميم ← تطوير ← اختبار ← تسليم)، وتعمل بمبدأ **Offline-First** مع دعم كامل للغتين **العربية (RTL)** و**الفرنسية (LTR)**.

## مكونات المشروع

| المجلد | التقنية | الوصف |
|---|---|---|
| [`docs/`](docs/) | Markdown + Mermaid | تقارير المراحل 1–6، توثيق API، المخطط المعماري، الأمان ودليل النشر |
| [`backend/`](backend/) | Node.js 22 + Express + `node:sqlite` | خادم REST API، مزامنة تفاضلية، JWT + RBAC، رفع صور آمن، سجل تدقيق |
| [`admin-web/`](admin-web/) | React 18 + TypeScript + Vite | لوحة إدارة مستقلة ثنائية اللغة (AR RTL / FR LTR) متجاوبة على الهاتف والحاسوب |
| [`android-app/`](android-app/) | Kotlin + Jetpack Compose + Material 3 + Room + Retrofit + WorkManager | تطبيق Android Native حقيقي يعمل دون إنترنت مع خريطة متجهية لشبه جزيرة شطايبي |

## روابط سريعة للوثائق
- [المرحلة الأولى: البحث والتحليل](docs/01_phase1_research_analysis.md)
- [المرحلة الثانية: التخطيط المعماري](docs/02_phase2_architecture.md)
- [المرحلة الثالثة: نظام التصميم والهوية البصرية](docs/03_phase3_design_system.md)
- [توثيق واجهة برمجة التطبيقات API v1](docs/04_api_specification.md)
- [تقرير الاختبارات والأمان](docs/05_testing_and_security_report.md)
- [دليل التشغيل وبناء APK والنشر](docs/06_setup_and_deployment_guide.md)

## تشغيل سريع
1. الخادم + لوحة الإدارة:
   ```bash
   cd backend && npm install && npm run seed && npm start
   ```
   افتح `http://localhost:4000/admin/` (بيانات الدخول الافتراضية للتطوير في `backend/.env.example`).
2. اختبارات الخادم:
   ```bash
   cd backend && npm test
   ```
3. بناء تطبيق Android APK والاختبارات:
   ```bash
   cd android-app && gradle testDebugUnitTest assembleDebug
   ```
