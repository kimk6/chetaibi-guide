package dz.chetaibi.guide.data.local

/**
 * Default first-launch onboarding slides matching live D1 seed.
 * Fully customizable from the Admin Dashboard ("شاشة البداية").
 */
object OnboardingSeedData {
    val slides = listOf(
        OnboardingSlideEntity(
            id = "onb-1",
            badgeAr = "شطايبي · عنابة",
            badgeFr = "Chétaïbi · Annaba",
            titleAr = "مرحباً بك في شطايبي",
            titleFr = "Bienvenue à Chétaïbi",
            bodyAr = "اكتشف أجمل شواطئ وخلجان الساحل الشرقي الجزائري ومياهها الفيروزية المحاطة بغابات إيدوغ.",
            bodyFr = "Découvrez les plages et criques turquoise du littoral est algérien, bordées par le massif de l’Edough.",
            imageUrl = "",
            imageKey = "chetaibi_hero_baie",
            accentColor = "azure",
            sortOrder = 1,
            isPublished = true,
            version = 1,
        ),
        OnboardingSlideEntity(
            id = "onb-2",
            badgeAr = "الطقس والبحر المباشر",
            badgeFr = "Météo & mer en direct",
            titleAr = "تابع حالة البحر قبل انطلاقك",
            titleFr = "Consultez la mer avant de partir",
            bodyAr = "قراءات دقيقة للرياح والأمواج وتنبيهات ذكية لموسم الاصطياف الرسمي (2 جوان – 30 سبتمبر).",
            bodyFr = "Vent, houle et alertes saisonnières intelligentes pour la saison estivale (2 juin – 30 septembre).",
            imageUrl = "",
            imageKey = "chetaibi_sables_dor",
            accentColor = "emerald",
            sortOrder = 2,
            isPublished = true,
            version = 1,
        ),
        OnboardingSlideEntity(
            id = "onb-3",
            badgeAr = "البلدية والذاكرة",
            badgeFr = "Commune & mémoire",
            titleAr = "خدمات بلديتك وتاريخها بين يديك",
            titleFr = "Votre commune et son histoire",
            bodyAr = "دليل المرافق والمؤسسات، إعلانات البلدية، رؤساء المجلس، ومقارنة بين الأمس واليوم حتى دون إنترنت.",
            bodyFr = "Annuaire des services, avis communaux, présidents d’APC et comparateur Hier & Aujourd’hui hors ligne.",
            imageUrl = "",
            imageKey = "chetaibi_fishing_port",
            accentColor = "gold",
            sortOrder = 3,
            isPublished = true,
            version = 1,
        ),
    )
}
