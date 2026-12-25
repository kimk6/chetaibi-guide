package dz.chetaibi.guide.data.local

/**
 * Verified baseline directory entries strictly matching live D1 seed (zero fabricated phones/addresses).
 */
object DirectorySeedData {
    val items = listOf(
        DirectoryItemEntity("dir-apc", "مقر بلدية شطايبي (APC)", "Siège de l’APC de Chétaïbi", "admin", "الحالة المدنية، الوثائق الإدارية، والمصالح التقنية لبلدية شطايبي.", "État civil et services administratifs communaux.", "وسط شطايبي · الرمز البريدي 23014", "", "الأحد – الخميس: 08:00 – 16:30", 37.06504, 7.37998, 1, true, 12),
        DirectoryItemEntity("dir-civil", "الحماية المدنية", "Protection civile", "health", "التدخلات الاستعجالية والإسعاف وحماية الشواطئ والغابات.", "Urgences, secours et surveillance.", "شطايبي · رقم وطني 14", "14", "24/24 ساعة", null, null, 2, true, 12),
        DirectoryItemEntity("dir-samu", "الإسعاف والاستعجالات الطبية", "SAMU / Urgences médicales", "health", "خط الاستعجالات الطبية والإسعاف.", "Ligne nationale d’urgence médicale.", "رقم وطني 16", "16", "24/24 ساعة", null, null, 3, true, 12),
        DirectoryItemEntity("dir-gendarmerie", "الدرك الوطني", "Gendarmerie nationale", "admin", "الأمن والسلامة عبر الطرقات والمنطقة الساحلية.", "Sécurité routière et territoriale.", "رقم وطني 1055", "1055", "24/24 ساعة", null, null, 4, true, 12),
        DirectoryItemEntity("dir-police", "الأمن الوطني", "Sûreté nationale (Police)", "admin", "التبليغ والمساعدة الأمنية الفورية.", "Assistance et sécurité publique.", "رقم وطني 17", "17", "24/24 ساعة", null, null, 5, true, 12),
        DirectoryItemEntity("dir-transport", "محطة الحافلات والربط مع عنابة", "Transport Annaba ↔ Chétaïbi", "transport", "تبعد شطايبي نحو 60–62 كم شمال غرب عنابة عبر الطريق الولائي (نحو ساعة و10 دقائق بالسيارة). يُنصح بالتحقق من مواعيد الانطلاق اليومية.", "Liaison côtière vers Annaba (60–62 km).", "وسط شطايبي قرب مقر البلدية", "", "", 37.06504, 7.37998, 6, true, 12),
        DirectoryItemEntity("dir-port", "ميناء الصيد التقليدي", "Port de pêche artisanal", "tourism", "مرفأ الصيد التقليدي لشطايبي ونقطة انطلاق القوارب المحلية.", "Port de pêche et activités maritimes.", "واجهة شطايبي البحرية", "", "", 37.06379, 7.38348, 7, true, 12),
    )
}
