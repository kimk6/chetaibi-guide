const crypto = require('node:crypto');
const bcrypt = require('bcryptjs');
const { runInTransaction } = require('./database');

const SEED_CATEGORIES = [
  { id: 'cat-beaches', slug: 'beaches', name_ar: 'الشواطئ والخلجان', name_fr: 'Plages & Criques', icon_key: 'beach', sort_order: 1 },
  { id: 'cat-nature', slug: 'nature', name_ar: 'الجزر والطبيعة', name_fr: 'Îles & Nature', icon_key: 'forest', sort_order: 2 },
  { id: 'cat-heritage', slug: 'heritage', name_ar: 'التراث والتاريخ', name_fr: 'Patrimoine & Histoire', icon_key: 'history', sort_order: 3 },
  { id: 'cat-harbor', slug: 'harbor', name_ar: 'الميناء والأنشطة', name_fr: 'Port & Activités', icon_key: 'port', sort_order: 4 },
  { id: 'cat-services', slug: 'services', name_ar: 'الخدمات والمرافق', name_fr: 'Services & Repères', icon_key: 'services', sort_order: 5 },
  { id: 'cat-food', slug: 'food', name_ar: 'المطاعم والمقاهي', name_fr: 'Restaurants & Cafés', icon_key: 'food', sort_order: 6 },
];

const SEED_PLACES = [
  {
    id: 'plc-baie-ouest',
    category_id: 'cat-beaches',
    slug: 'baie-ouest-chetaibi',
    name_ar: 'شاطئ الخليج الغربي',
    name_fr: 'La Baie Ouest',
    summary_ar: 'أحد أجمل خلجان الساحل الجزائري بمياه فيروزية محاطة بالغابات الصخرية.',
    summary_fr: 'L’une des plus belles baies du littoral algérien aux eaux turquoise.',
    description_ar: 'يُعد الخليج الغربي الواجهة الأبرز لبلدية شطايبي؛ يجمع بين صفاء المياه المتوسطية والمنحدرات الخضراء المتصلة بكتلة إيدوغ. مناسب لعشاق السباحة الهادئة والتصوير الفوتوغرافي والمشي الساحلي.',
    description_fr: 'La Baie Ouest est la vitrine emblématique de Chétaïbi, réunissant eaux translucides de la Méditerranée et falaises boisées prolongées par le massif de l’Edough. Idéale pour la baignade, la photographie et la découverte côtière.',
    tips_ar: 'الوصول المبكر صيفاً يضمن الهدوء ومكاناً لركن السيارة. أحضر معك ماءً كافياً وواقي شمس وتأكد من راية الأمان.',
    tips_fr: 'Arrivez tôt en été pour profiter du calme et du stationnement. Emportez eau et protection solaire et vérifiez le drapeau de baignade.',
    latitude: 37.0680,
    longitude: 7.3450,
    coordinates_verified: 0,
    access_difficulty: 'moderate',
    swimming_status: 'caution',
    verification_status: 'pending_field_check',
    source_note: 'مذكور في Wikipedia وTahwissa؛ الإحداثيات الدقيقة للشاطئ تحتاج تأكيداً ميدانياً.',
    phone: '',
    opening_hours: 'مفتوح طوال اليوم (الحراسة موسمية)',
    amenities_json: JSON.stringify(['nature', 'photography', 'seasonal_supervision']),
    image_key: 'chetaibi_hero_baie',
    is_featured: 1,
  },
  {
    id: 'plc-sables-dor',
    category_id: 'cat-beaches',
    slug: 'plage-sables-dor',
    name_ar: 'شاطئ الرمال الذهبية',
    name_fr: 'Plage des Sables d’Or',
    summary_ar: 'شاطئ رملي واسع وهادئ تحيط به التلال الخضراء وموقف سيارات ومرافق موسمية.',
    summary_fr: 'Grande plage de sable doré entourée de collines boisées avec parking.',
    description_ar: 'من أشهر شواطئ شطايبي وأكثرها ملاءمة للعائلات، يتميز برماله الذهبية ومياهه الصافية. يوجد بالقرب منه موقف سيارات ومطعم محلي ونقاط للحماية المدنية والدرك الوطني خلال موسم الاصطياف.',
    description_fr: 'Parmi les plages les plus réputées et familiales de Chétaïbi, avec sable fin doré et eaux claires. À proximité : parking, restaurant local et postes saisonniers de Protection civile et Gendarmerie.',
    tips_ar: 'مناسب للعائلات صباحاً. يُنصح بتفقد حالة الأمواج وقرار الولاية السنوي للشواطئ المسموحة للسباحة.',
    tips_fr: 'Très appréciée des familles le matin. Vérifiez l’état de la mer et l’arrêté annuel des plages autorisées à la baignade.',
    latitude: 37.06657,
    longitude: 7.35010,
    coordinates_verified: 1,
    access_difficulty: 'easy',
    swimming_status: 'allowed',
    verification_status: 'verified',
    source_note: 'OpenStreetMap way 394987121 (Mapcarta) + Wikipedia.',
    phone: '',
    opening_hours: 'مفتوح يومياً — الحراسة في موسم الاصطياف',
    amenities_json: JSON.stringify(['parking', 'restaurant_nearby', 'civil_protection_post', 'gendarmerie_post', 'family_friendly']),
    image_key: 'chetaibi_sables_dor',
    is_featured: 1,
  },
  {
    id: 'plc-plage-chetaibi',
    category_id: 'cat-beaches',
    slug: 'plage-de-chetaibi',
    name_ar: 'شاطئ شطايبي (المركز)',
    name_fr: 'Plage de Chétaïbi',
    summary_ar: 'شاطئ البلدة الرئيسي القريب من المسجد ومكتب البريد ومحطة الحافلات والميناء.',
    summary_fr: 'Plage centrale proche de la mosquée, de la poste, de la gare routière et du port.',
    description_ar: 'يقع مباشرة عند مركز بلدية شطايبي مما يسهّل الوصول إليه دون سيارة. يجاوره مسجد إسماعيل، ومقر الدرك الوطني، ومكتب بريد شطايبي، ومحطة الحافلات، والمقاهي المحلية.',
    description_fr: 'Située au cœur du village de Chétaïbi, facilement accessible à pied sans voiture. Proche de la mosquée Ismaïl, de la Gendarmerie nationale, de la poste, de la gare routière et des cafés.',
    tips_ar: 'أفضل خيار للزوار القادمين بالحافلة أو التاكسي من عنابة.',
    tips_fr: 'Option la plus pratique pour les visiteurs arrivant en bus ou taxi depuis Annaba.',
    latitude: 37.06529,
    longitude: 7.38211,
    coordinates_verified: 1,
    access_difficulty: 'easy',
    swimming_status: 'allowed',
    verification_status: 'verified',
    source_note: 'OpenStreetMap way 339403841 (Mapcarta).',
    phone: '',
    opening_hours: 'مفتوح يومياً',
    amenities_json: JSON.stringify(['public_transport', 'mosque_nearby', 'post_office_nearby', 'cafes', 'family_friendly']),
    image_key: 'chetaibi_sables_dor',
    is_featured: 0,
  },
  {
    id: 'plc-oued-el-ghenem',
    category_id: 'cat-beaches',
    slug: 'oued-el-ghenem',
    name_ar: 'شاطئ واد الغنم',
    name_fr: 'Plage d’Oued El Ghenem',
    summary_ar: 'خليج طبيعي هادئ شرق المركز تحيط به المسالك الجبلية والمناظر البرية.',
    summary_fr: 'Crique sauvage et paisible à l’est du bourg, bordée de reliefs verdoyants.',
    description_ar: 'شاطئ طبيعي يبعد نحو 2.5 كم جنوب شرق مركز شطايبي، يُعرف بهدوئه وجمال مياهه. على بُعد قريب توجد قرية الزاوية وبريد الزاوية وصيدلية أمل.',
    description_fr: 'Plage naturelle située à environ 2,5 km au sud-est du centre de Chétaïbi, appréciée pour son calme. À quelques kilomètres vers l’ouest : village et poste de Zaouia et pharmacie Amel.',
    tips_ar: 'مرافقه محدودة جداً؛ يُنصح بأخذ الماء والمؤن وتوخي الحذر على الطريق المتعرج.',
    tips_fr: 'Équipements très limités : prévoyez eau et provisions, prudence sur la route sinueuse.',
    latitude: 37.04000,
    longitude: 7.40868,
    coordinates_verified: 1,
    access_difficulty: 'moderate',
    swimming_status: 'caution',
    verification_status: 'verified',
    source_note: 'OpenStreetMap way 435556110 (Mapcarta).',
    phone: '',
    opening_hours: 'مفتوح يومياً',
    amenities_json: JSON.stringify(['nature', 'quiet', 'pharmacy_3km']),
    image_key: 'chetaibi_hero_baie',
    is_featured: 0,
  },
  {
    id: 'plc-sidi-akkacha',
    category_id: 'cat-beaches',
    slug: 'sidi-akkacha-bay',
    name_ar: 'خليج وقرية سيدي عكاشة',
    name_fr: 'Baie & Village de Sidi Akkacha',
    summary_ar: 'خليج بري وموقع تاريخي روماني قديم (Muharur) ذو مكانة روحية عند السكان.',
    summary_fr: 'Crique préservée et ancien relais romain (Muharur), lieu chargé d’histoire locale.',
    description_ar: 'تقع سيدي عكاشة غرب شطايبي بنحو 8 كم، وتجمع بين شاطئها البكر وذاكرتها التاريخية؛ فقد كانت محطة رومانية على الطريق الساحلي نحو رأس الحديد ومأوى خلال مقاومة سي زغدود عام 1841، وتضم ضريح سيدي عكاشة.',
    description_fr: 'Située à environ 8 km à l’ouest de Chétaïbi, Sidi Akkacha mêle plage sauvage et mémoire historique : ancienne étape romaine vers Cap de Fer et refuge lors de la révolte de Si Zeghdoud en 1841, avec son mausolée respecté localement.',
    tips_ar: 'حافظ على حرمة المكان والنظافة التامة. التغطية الهاتفية قد تضعف في المنحدرات؛ حمّل الخريطة قبل الانطلاق.',
    tips_fr: 'Respectez le caractère du lieu et la propreté. Le réseau mobile peut être faible : consultez le guide hors ligne.',
    latitude: 37.07435,
    longitude: 7.28992,
    coordinates_verified: 1,
    access_difficulty: 'rugged',
    swimming_status: 'caution',
    verification_status: 'verified',
    source_note: 'OpenStreetMap node 13355907079 (Mapcarta) + Wikipedia EN/FR.',
    phone: '',
    opening_hours: 'مفتوح يومياً',
    amenities_json: JSON.stringify(['heritage', 'nature', 'post_office', 'low_signal']),
    image_key: 'chetaibi_hero_baie',
    is_featured: 1,
  },
  {
    id: 'plc-fontaine-romaine',
    category_id: 'cat-heritage',
    slug: 'fontaine-romaine',
    name_ar: 'النافورة الرومانية وصخرة رأس الأسد',
    name_fr: 'Fontaine Romaine & Rocher Tête de Lion',
    summary_ar: 'خليج صخري وتكوين طبيعي فريد ارتبط بالوجود الروماني في تاكاتوا القديمة.',
    summary_fr: 'Crique rocheuse célèbre pour son rocher sculpté et ses traces antiques.',
    description_ar: 'من المعالم الساحلية المحبوبة لدى سكان وزوار شطايبي، تجمع بين المياه الصافية والشكل الصخري المعروف بـ «رأس الأسد» (Tête de Lion) الذي يستحضر تاريخ تاكاتوا الرومانية ومقالع الحجارة التي كانت تُصدّر عبر البحر المتوسط.',
    description_fr: 'Site côtier emblématique reliant criques limpides et la formation rocheuse surnommée « Tête de Lion », en écho au passé romain de Tacatua et de ses carrières exportées vers la Méditerranée.',
    tips_ar: 'ملاحظة: الإحداثيات الدقيقة مدوّنة كنطاق تقريبي في انتظار تثبيتها ميدانياً عبر لوحة الإدارة. ارتدِ حذاءً مناسبًا للصخور.',
    tips_fr: 'Note : coordonnées indicatives à affiner sur le terrain depuis l’admin. Portez des chaussures adaptées aux rochers.',
    latitude: 37.0695,
    longitude: 7.3620,
    coordinates_verified: 0,
    access_difficulty: 'rugged',
    swimming_status: 'caution',
    verification_status: 'pending_field_check',
    source_note: 'مذكور في Wikipedia وأرشيف Chetaïbi المحلي؛ الموقع الدقيق يحتاج تحقق GPS.',
    phone: '',
    opening_hours: 'مفتوح يومياً (بحذر على الصخور)',
    amenities_json: JSON.stringify(['heritage', 'photography', 'rocky_coast']),
    image_key: 'chetaibi_tacatua_heritage',
    is_featured: 1,
  },
  {
    id: 'plc-ile-sainte-piastre',
    category_id: 'cat-nature',
    slug: 'ile-sainte-piastre-kaf-ammar',
    name_ar: 'جزيرة كاف عمار (تكوش / سانت بياستر)',
    name_fr: 'Île de Sainte-Piastre (Kaf Ammar)',
    summary_ar: 'جزيرة صخرية غير مأهولة من صخر الديوريت وموئل للطيور البحرية قبالة الخليج.',
    summary_fr: 'Îlot rocheux inhabité de diorite, refuge d’oiseaux marins face à la baie.',
    description_ar: 'تقع الجزيرة شمال غرب شطايبي وتطل على الخليج والميناء. يبلغ طولها قرابة 340 متراً وعرضها نحو 130 متراً وارتفاعها قرابة 15–20 متراً، وهي مكونة تقريباً بالكامل من صخر الديوريت وتُعد من أجمل المناظر البحرية في المنطقة.',
    description_fr: 'Située au nord-ouest de Chétaïbi face à la baie et au port. Mesurant environ 340 m de long sur 130 m de large (altitude ~15–20 m), elle est presque entièrement constituée de diorite et abrite de nombreux oiseaux marins.',
    tips_ar: 'تنبيه توثيقي: تُشير ويكيبيديا الفرنسية إلى مساحة 1.2 كم² مقارنة بأبعاد 340×130 م (~0.044 كم²). لا تقترب من الجرف عند اضطراب البحر.',
    tips_fr: 'Note documentaire : la surface de 1,2 km² citée par Wikipédia FR contraste avec les dimensions 340×130 m (~0,044 km²). Évitez l’approche par mer agitée.',
    latitude: 37.08500,
    longitude: 7.33139,
    coordinates_verified: 1,
    access_difficulty: 'rugged',
    swimming_status: 'caution',
    verification_status: 'verified',
    source_note: 'GeoNames 2478411 / Wikidata Q23786974 / Wikipedia FR.',
    phone: '',
    opening_hours: 'مشاهدة من الساحل أو عبر قوارب مرخصة',
    amenities_json: JSON.stringify(['birdwatching', 'photography', 'boat_view']),
    image_key: 'chetaibi_sainte_piastre',
    is_featured: 1,
  },
  {
    id: 'plc-fishing-port',
    category_id: 'cat-harbor',
    slug: 'port-de-peche-chetaibi',
    name_ar: 'ميناء الصيد التقليدي لشطايبي',
    name_fr: 'Port de pêche de Chétaïbi',
    summary_ar: 'قلب الحياة البحرية المحلية ومرفأ قوارب الصيد والسردين.',
    summary_fr: 'Cœur maritime authentique du village et port des sardiniers.',
    description_ar: 'ميناء صيد تقليدي يمتد جذور دوره البحري إلى المرفأ الطبيعي لتاكاتوا الرومانية. يُعد نقطة مثالية لمشاهدة عودة قوارب الصيد واكتشاف المأكولات البحرية الطازجة وأجواء القرية الأصيلة.',
    description_fr: 'Port de pêche traditionnel héritier du mouillage naturel de l’antique Tacatua. Un lieu incontournable pour observer le retour des barques, l’ambiance villageoise et les produits de la mer.',
    tips_ar: 'أجمل وقت للتصوير والتمشية هو قبيل الغروب. التزم بتوجيهات حرس السواحل والسلطات المينائية.',
    tips_fr: 'Lumière idéale en fin d’après-midi. Respectez la signalisation portuaire et des garde-côtes.',
    latitude: 37.06628,
    longitude: 7.38543,
    coordinates_verified: 1,
    access_difficulty: 'easy',
    swimming_status: 'prohibited',
    verification_status: 'verified',
    source_note: 'GeoNames 11395717 (Mapcarta) + Le Provincial (2025).',
    phone: '',
    opening_hours: 'مفتوح يومياً — منطقة عمل بحرية',
    amenities_json: JSON.stringify(['harbor', 'fresh_fish', 'photography', 'cafes_nearby']),
    image_key: 'chetaibi_fishing_port',
    is_featured: 1,
  },
  {
    id: 'plc-cap-de-fer',
    category_id: 'cat-nature',
    slug: 'cap-de-fer-lighthouse',
    name_ar: 'رأس الحديد ومنارة 1907 (رحلة مجاورة)',
    name_fr: 'Cap de Fer & Phare de 1907 (Excursion)',
    summary_ar: 'الطرف الغربي لكتلة إيدوغ ومنارة تاريخية قرب أقصى نقطة شمال البر الجزائري.',
    summary_fr: 'Extrémité occidentale du massif de l’Edough et phare historique (excursion Skikda).',
    description_ar: 'يقع رأس الحديد (زكا الرومانية) ضمن ولاية سكيكدة المجاورة في نهاية شبه الجزيرة الممتدة من شطايبي نحو المرسى. بُنيت منارته الحالية عام 1907 بارتفاع 20.55 متراً، وعلى بعد 3.8 كم شرقاً يقع أقصى نقطة شمال البر الرئيسي للجزائر (37.08972°N, 7.21250°E).',
    description_fr: 'Situé dans la wilaya voisine de Skikda à l’extrémité de la péninsule entre Chétaïbi et El Marsa. Son phare actuel date de 1907 (20,55 m). À 3,8 km à l’est se trouve le point le plus au nord de l’Algérie continentale (37,08972°N, 7,21250°E).',
    tips_ar: 'رحلة ليوم واحد من شطايبي. ملاحظة: المنارة غير مفتوحة للزيارة الداخلية وتوجد مرافق عسكرية بالمنطقة؛ احترم المناطق الممنوعة.',
    tips_fr: 'Excursion à la journée depuis Chétaïbi. Note : le phare n’est pas ouvert aux visites intérieures et le secteur compte des zones réglementées.',
    latitude: 37.08028,
    longitude: 7.17028,
    coordinates_verified: 1,
    access_difficulty: 'rugged',
    swimming_status: 'not_applicable',
    verification_status: 'verified',
    source_note: 'Wikipedia FR (Cap de Fer / Phare de Cap de Fer).',
    phone: '',
    opening_hours: 'مشاهدة خارجية ضمن الطرق المسموحة فقط',
    amenities_json: JSON.stringify(['panoramic_view', 'lighthouse', 'heritage', 'day_trip']),
    image_key: 'chetaibi_cap_de_fer',
    is_featured: 1,
  },
  {
    id: 'plc-apc-chetaibi',
    category_id: 'cat-services',
    slug: 'apc-chetaibi-gare',
    name_ar: 'مقر البلدية (APC) ومحطة الحافلات',
    name_fr: 'APC Chétaïbi & Gare Routière',
    summary_ar: 'المركز الإداري ونقطة الانطلاق الرئيسية للنقل نحو عنابة.',
    summary_fr: 'Centre administratif communal et point de départ des liaisons vers Annaba.',
    description_ar: 'يجمع مركز شطايبي مقر المجلس الشعبي البلدي (الرمز البريدي 23014)، ومكتب البريد، ومحطة الحافلات التي تربط البلدة بمدينة عنابة (نحو 60 كم). يُنصح بالتحقق المسبق من مواعيد الحافلات أو توفر سيارات الأجرة نظراً لمحدودية الخط في بعض الأوقات.',
    description_fr: 'Le centre rassemble la mairie (APC, code postal 23014), le bureau de poste et la gare routière reliant Chétaïbi à Annaba (~60 km). Vérifiez les horaires de bus ou optez pour un taxi/véhicule personnel.',
    tips_ar: 'للمواعيد الرسمية المحدثة للحافلات، تواصل مع المحطة محلياً أو راجع التحديثات عبر التطبيق.',
    tips_fr: 'Pour les horaires actualisés des bus, renseignez-vous sur place ou via les mises à jour de l’application.',
    latitude: 37.06504,
    longitude: 7.37998,
    coordinates_verified: 1,
    access_difficulty: 'easy',
    swimming_status: 'not_applicable',
    verification_status: 'seasonal_update',
    source_note: 'OSM node 1213307637 + جريدة النصر (تقرير النقل).',
    phone: '',
    opening_hours: 'الأحد–الخميس (ساعات إدارية معتادة)',
    amenities_json: JSON.stringify(['public_transport', 'post_office', 'administration', 'atm_nearby']),
    image_key: 'chetaibi_fishing_port',
    is_featured: 0,
  },
  {
    id: 'plc-rest-sables-dor',
    category_id: 'cat-food',
    slug: 'restaurant-sables-dor-azzo',
    name_ar: 'مطعم الرمال الذهبية (عزو)',
    name_fr: 'Restaurant Sables d’Or (Azzo)',
    summary_ar: 'مطعم موسمي/محلي قريب من شاطئ الرمال الذهبية بحوالي 110 م شرقاً.',
    summary_fr: 'Restaurant situé à environ 110 m à l’est de la plage des Sables d’Or.',
    description_ar: 'مسجل على خرائط OpenStreetMap بالقرب من مدخل شاطئ الرمال الذهبية. الأسعار وساعات العمل وأطباق الموسم تحتاج إلى تحديث ميداني أو تأكيد مباشر من صاحب المحل عبر لوحة الإدارة.',
    description_fr: 'Référencé sur OpenStreetMap à proximité de la plage des Sables d’Or. Tarifs, horaires saisonniers et menu à confirmer sur place ou via le tableau de bord.',
    tips_ar: 'البيانات التجارية (الهاتف والأسعار والمواعيد) قيد التحقق الميداني.',
    tips_fr: 'Coordonnées commerciales et horaires en attente de vérification terrain.',
    latitude: 37.0666,
    longitude: 7.3513,
    coordinates_verified: 0,
    access_difficulty: 'easy',
    swimming_status: 'not_applicable',
    verification_status: 'pending_field_check',
    source_note: 'مذكور كمعلم مجاور لـ OSM way 394987121 على Mapcarta.',
    phone: '',
    opening_hours: 'قيد التحقق الميداني',
    amenities_json: JSON.stringify(['food', 'beach_nearby']),
    image_key: 'chetaibi_sables_dor',
    is_featured: 0,
  },
  {
    id: 'plc-cafe-rabhi',
    category_id: 'cat-food',
    slug: 'cafe-rabhi-chetaibi',
    name_ar: 'مقهى رابحي (المركز)',
    name_fr: 'Café Rabhi (Centre)',
    summary_ar: 'مقهى محلي على مقربة من شاطئ شطايبي ومسجد إسماعيل.',
    summary_fr: 'Café local situé à proximité de la plage de Chétaïbi et de la mosquée Ismaïl.',
    description_ar: 'نقطة استراحة قريبة من الواجهة البحرية للمدينة ومسجلة على الخرائط المفتوحة على بعد نحو 200 متر غرب شاطئ شطايبي.',
    description_fr: 'Point de pause répertorié sur OpenStreetMap à environ 200 m à l’ouest de la plage centrale de Chétaïbi.',
    tips_ar: 'مواعيد الفتح الموسمية بحاجة إلى تأكيد محلي.',
    tips_fr: 'Horaires saisonniers à vérifier localement.',
    latitude: 37.0652,
    longitude: 7.3798,
    coordinates_verified: 0,
    access_difficulty: 'easy',
    swimming_status: 'not_applicable',
    verification_status: 'pending_field_check',
    source_note: 'مذكور كمعلم مجاور لـ OSM way 339403841 على Mapcarta.',
    phone: '',
    opening_hours: 'قيد التحقق الميداني',
    amenities_json: JSON.stringify(['cafe', 'center']),
    image_key: 'chetaibi_fishing_port',
    is_featured: 0,
  },
];

const SEED_ITINERARIES = [
  {
    id: 'itn-family-beaches',
    title_ar: 'يوم عائلي بين الشواطئ والميناء',
    title_fr: 'Journée famille : Plages & Port',
    summary_ar: 'مسار مريح يبدأ بالرمال الذهبية ثم مركز شطايبي وينتهي بالغروب في ميناء الصيد.',
    summary_fr: 'Parcours doux reliant Sables d’Or, le centre et le coucher de soleil au port.',
    distance_km: 8.5,
    duration_minutes: 360,
    difficulty: 'easy',
    image_key: 'chetaibi_sables_dor',
    stops: [
      { id: 'stp-1', place_id: 'plc-sables-dor', stop_order: 1, note_ar: 'صباحاً للسباحة والراحة مع العائلة.', note_fr: 'Matinée baignade en famille.' },
      { id: 'stp-2', place_id: 'plc-rest-sables-dor', stop_order: 2, note_ar: 'استراحة الغداء قرب الشاطئ (تأكد من التوفر).', note_fr: 'Pause déjeuner près de la plage.' },
      { id: 'stp-3', place_id: 'plc-plage-chetaibi', stop_order: 3, note_ar: 'جولة سريعة في المركز والمرافق.', note_fr: 'Balade au cœur du village.' },
      { id: 'stp-4', place_id: 'plc-fishing-port', stop_order: 4, note_ar: 'مشاهدة الغروب وعودة قوارب الصيد.', note_fr: 'Coucher de soleil sur le port de pêche.' },
    ],
  },
  {
    id: 'itn-heritage-west',
    title_ar: 'مسار التاريخ والساحل البري',
    title_fr: 'Route du patrimoine & côte sauvage',
    summary_ar: 'من إرث تاكاتوا والنافورة الرومانية نحو سيدي عكاشة ورأس الحديد.',
    summary_fr: 'De l’héritage de Tacatua vers Sidi Akkacha et Cap de Fer.',
    distance_km: 32.0,
    duration_minutes: 420,
    difficulty: 'rugged',
    image_key: 'chetaibi_cap_de_fer',
    stops: [
      { id: 'stp-5', place_id: 'plc-fontaine-romaine', stop_order: 1, note_ar: 'اكتشاف صخرة رأس الأسد والآثار الساحلية.', note_fr: 'Découverte de la côte rocheuse.' },
      { id: 'stp-6', place_id: 'plc-baie-ouest', stop_order: 2, note_ar: 'إطلالة الخليج الغربي الفيروزية.', note_fr: 'Panorama sur la Baie Ouest.' },
      { id: 'stp-7', place_id: 'plc-sidi-akkacha', stop_order: 3, note_ar: 'محطة Muharur الرومانية وخليج سيدي عكاشة.', note_fr: 'Halte historique à Sidi Akkacha.' },
      { id: 'stp-8', place_id: 'plc-cap-de-fer', stop_order: 4, note_ar: 'المنظر البانورامي الخارجي لرأس الحديد (يتطلب سيارة).', note_fr: 'Vue extérieure du Cap de Fer (voiture nécessaire).' },
    ],
  },
  {
    id: 'itn-nature-photo',
    title_ar: 'مسار التصوير والطبيعة الهادئة',
    title_fr: 'Parcours photo & nature sauvage',
    summary_ar: 'أجمل نقاط التصوير بين جزيرة كاف عمار وواد الغنم والخليج الغربي.',
    summary_fr: 'Les plus beaux points de vue entre l’île Kaf Ammar et Oued El Ghenem.',
    distance_km: 18.0,
    duration_minutes: 300,
    difficulty: 'moderate',
    image_key: 'chetaibi_sainte_piastre',
    stops: [
      { id: 'stp-9', place_id: 'plc-oued-el-ghenem', stop_order: 1, note_ar: 'ضوء الصباح الهادئ في واد الغنم.', note_fr: 'Lumière matinale à Oued El Ghenem.' },
      { id: 'stp-10', place_id: 'plc-ile-sainte-piastre', stop_order: 2, note_ar: 'تصوير الجزيرة الصخرية والطيور البحرية.', note_fr: 'Observation de l’îlot de diorite.' },
      { id: 'stp-11', place_id: 'plc-baie-ouest', stop_order: 3, note_ar: 'ختام اليوم بألوان المياه الفيروزية.', note_fr: 'Fin de journée face à la mer turquoise.' },
    ],
  },
];

const SEED_EVENTS = [
  {
    id: 'evt-summer-safety',
    title_ar: 'تذكير سلامة موسم الاصطياف',
    title_fr: 'Rappel sécurité saison estivale',
    body_ar: 'يُرجى التحقق دائماً من القائمة الولائية الرسمية للشواطئ المسموحة والمحروسة قبل السباحة، وعدم ترك الأطفال دون رقابة، والحفاظ على نظافة الشواطئ والغابات من خطر الحرائق.',
    body_fr: 'Vérifiez toujours la liste officielle de la wilaya des plages autorisées et surveillées, surveillez les enfants et protégez la forêt d’Edough contre les incendies.',
    event_type: 'alert',
    starts_at: '2026-06-01',
    ends_at: '2026-09-30',
  },
  {
    id: 'evt-fantasia-tradition',
    title_ar: 'التراث المحلي: مواسم سيدي بوفرنانة',
    title_fr: 'Tradition locale : Moussem de Sidi Boufernana',
    body_ar: 'تحتفي الذاكرة المحلية لمنطقة شطايبي بمواسم شعبية وفنتازيا سنوية في بعض الأضرحة مثل سيدي بوفرنانة. يُرجى متابعة التواريخ الرسمية السنوية فور إعلانها من البلدية عبر لوحة الإدارة.',
    body_fr: 'La mémoire locale célèbre des rendez-vous traditionnels et fantasias annuelles (comme à Sidi Boufernana). Les dates exactes sont publiées via l’administration communale.',
    event_type: 'heritage',
    starts_at: null,
    ends_at: null,
  },
  {
    id: 'evt-winter-hiking',
    title_ar: 'موسم الاستكشاف الخريفي والشتوي',
    title_fr: 'Saison randonnée & découverte hors été',
    body_ar: 'تُعد أشهر الربيع والخريف مثالية للمشي الساحلي وتصوير الميناء والمنحدرات الصخرية بعيداً عن الازدحام الصيفي. تأكد من توقعات الرياح والأمطار على الطريق الولائي.',
    body_fr: 'Le printemps et l’automne sont parfaits pour la randonnée côtière et la photo loin de la foule estivale. Vérifiez la météo sur la route côtière.',
    event_type: 'season',
    starts_at: '2026-10-01',
    ends_at: '2027-05-31',
  },
];

const SEED_EMERGENCY = [
  { id: 'emg-civil', label_ar: 'الحماية المدنية (إنقاذ/حرائق/إسعاف)', label_fr: 'Protection civile (secours & feux)', number: '14', category: 'civil_protection', description_ar: 'رقم الطوارئ الوطني للحوادث وحرائق الغابات والغرق.', description_fr: 'Numéro national pour secours, incendies et noyades.', priority: 1 },
  { id: 'emg-civil-toll', label_ar: 'الحماية المدنية (الرقم الأخضر)', label_fr: 'Protection civile (numéro vert)', number: '1021', category: 'civil_protection', description_ar: 'خط مجاني متاح على مدار الساعة.', description_fr: 'Ligne gratuite disponible 24h/24.', priority: 2 },
  { id: 'emg-gendarmerie', label_ar: 'الدرك الوطني (الطرق والمناطق الساحلية)', label_fr: 'Gendarmerie nationale (routes & côte)', number: '1055', category: 'gendarmerie', description_ar: 'مهم خصوصاً على طريق عنابة–شطايبي والمناطق خارج المدينة.', description_fr: 'Essentiel sur la route Annaba–Chétaïbi et hors agglomération.', priority: 3 },
  { id: 'emg-police', label_ar: 'الأمن الوطني / الشرطة', label_fr: 'Police / Sûreté nationale', number: '17', category: 'police', description_ar: 'للبلاغات والتدخلات الأمنية (الرقم الأخضر: 1548).', description_fr: 'Interventions de sécurité (numéro vert : 1548).', priority: 4 },
  { id: 'emg-police-toll', label_ar: 'الشرطة (الرقم الأخضر)', label_fr: 'Police (numéro vert)', number: '1548', category: 'police', description_ar: 'رقم مجاني للتبليغ وطلب المساعدة الأمنية.', description_fr: 'Numéro gratuit d’assistance et de signalement.', priority: 5 },
  { id: 'emg-samu', label_ar: 'الإسعاف الطبي الاستعجالي (SAMU)', label_fr: 'SAMU (urgence médicale)', number: '16', category: 'medical', description_ar: 'الطوارئ الطبية العاجلة.', description_fr: 'Urgences médicales immédiates.', priority: 6 },
  { id: 'emg-child', label_ar: 'حماية الطفولة (الرقم الأخضر)', label_fr: 'Protection de l’enfance', number: '104', category: 'child_protection', description_ar: 'خط وطني مجاني للتبليغ عن الأطفال في خطر.', description_fr: 'Ligne nationale gratuite pour enfants en danger.', priority: 7 },
];

const SEED_HISTORY = [
  {
    id: 'hst-roman',
    era_label_ar: 'العهد الروماني',
    era_label_fr: 'Époque romaine',
    year_range: 'القرون الأولى م',
    title_ar: 'تاكاتوا (Tacatua) ومقالع البورفير',
    title_fr: 'Tacatua et le commerce antique',
    body_ar: 'كانت شطايبي مرفأً رومانياً طبيعياً ونقطة انطلاق طريق ساحلي غرباً يمر عبر Muharur (سيدي عكاشة) وZacca (رأس الحديد)، واشتهرت المنطقة باستخراج الصخور البركانية/البورفير وتصديرها نحو روما عبر ميناء سيبوس.',
    body_fr: 'Chétaïbi abritait le port naturel de Tacatua, départ d’une voie romaine vers l’ouest passant par Muharur (Sidi Akkacha) et Zacca (Cap de Fer). Le porphyre extrait dans la région était exporté jusqu’à Rome.',
    sort_order: 1,
    source_note: 'Wikipedia EN/FR/AR',
  },
  {
    id: 'hst-tekkouch',
    era_label_ar: 'العهد الإسلامي والأمازيغي',
    era_label_fr: 'Période berbère & musulmane',
    year_range: 'القرون الوسطى',
    title_ar: 'تيكوش / تكوش (Tekkouch)',
    title_fr: 'Tekkouch, havre de pêche et de spiritualité',
    body_ar: 'عُرفت المنطقة باسم «تكوش» المستمد من التسمية الأمازيغية «تيكوش». وارتبطت شواطئها وجبالها بذاكرة الأولياء والصالحين والأساطير الشعبية حول خليج سيدي عكاشة وأضرحة المنطقة.',
    body_fr: 'La localité porta le nom de « Tekkouch », issu du terme amazigh « Teccuche ». Ses criques et forêts sont liées à la mémoire locale, dont la baie de Sidi Akkacha.',
    sort_order: 2,
    source_note: 'Wikipedia AR/EN',
  },
  {
    id: 'hst-resistance',
    era_label_ar: 'المقاومة الشعبية',
    era_label_fr: 'Résistance populaire',
    year_range: '1830–1841',
    title_ar: 'إمداد عنابة وثورة سي زغدود',
    title_fr: 'Soutien à Annaba & révolte de Si Zeghdoud',
    body_ar: 'خلال حصار عنابة عام 1830، كانت قوارب من تكوش تعبر ليلاً لإمداد السكان بالمؤن. كما احتضنت جبال إيدوغ وسيدي عكاشة مقاومة سي زغدود عام 1841 ضد الاحتلال.',
    body_fr: 'En 1830, une flottille nocturne partie de Tekkouch ravitaillait Annaba assiégée. En 1841, le massif de l’Edough et Sidi Akkacha servirent de refuge à la révolte de Si Zeghdoud.',
    sort_order: 3,
    source_note: 'Wikipedia EN (citation El Watan / Dr. A. Friha)',
  },
  {
    id: 'hst-herbillon',
    era_label_ar: 'الفترة الاستعمارية',
    era_label_fr: 'Période coloniale',
    year_range: '1869–1962',
    title_ar: 'تسمية Herbillon والربط البحري مع بونة',
    title_fr: 'Herbillon et la liaison maritime avec Bône',
    body_ar: 'خلال هذه الفترة سُميت البلدة Herbillon، وكانت السفينة «Le Caramy» تنقل المسافرين بين عنابة (Bône) والبلدة قبل تعبيد المسالك الجبلية الحالية.',
    body_fr: 'De 1869 à 1962, le bourg fut rebaptisé Herbillon. Le navire « Le Caramy » assurait alors la liaison entre Bône et la côte.',
    sort_order: 4,
    source_note: 'Wikipedia AR/EN',
  },
  {
    id: 'hst-independence',
    era_label_ar: 'بعد الاستقلال',
    era_label_fr: 'Indépendance',
    year_range: '1962–اليوم',
    title_ar: 'شطايبي تكريماً للشهيد شطايبي عمار',
    title_fr: 'Chétaïbi, perle côtière d’Annaba',
    body_ar: 'استعادت البلدة هويتها الوطنية وحملت اسم «شطايبي» تخليداً للمقاوم الشهيد شطايبي عمار، لتصبح اليوم وجهة سياحية وصيدية هادئة تبرز جمال الساحل الشرقي للجزائر.',
    body_fr: 'À l’indépendance, la commune prit le nom de Chétaïbi en hommage au martyr Chétaïbi Ammar, devenant une destination côtière et de pêche prisée à l’ouest d’Annaba.',
    sort_order: 5,
    source_note: 'Wikipedia AR/EN',
  },
];

function seedDatabase(db, bootstrapAdmin) {
  const now = new Date().toISOString();
  runInTransaction(db, () => {
    const existingAdmin = db.prepare('SELECT id FROM users WHERE email = ?').get(bootstrapAdmin.email.toLowerCase());
    if (!existingAdmin) {
      if (!bootstrapAdmin.password || bootstrapAdmin.password.length < 10) {
        throw new Error('BOOTSTRAP_ADMIN_PASSWORD must be set (min 10 chars) before seeding a new admin account in production.');
      }
      const hash = bcrypt.hashSync(bootstrapAdmin.password, 10);
      db.prepare(`
        INSERT INTO users (id, email, full_name, password_hash, role, is_active, created_at, updated_at)
        VALUES (?, ?, ?, ?, 'super_admin', 1, ?, ?)
      `).run(crypto.randomUUID(), bootstrapAdmin.email.toLowerCase(), bootstrapAdmin.fullName, hash, now, now);
    }

    const insertCat = db.prepare(`
      INSERT OR IGNORE INTO categories (id, slug, name_ar, name_fr, icon_key, sort_order, version, updated_at)
      VALUES (?, ?, ?, ?, ?, ?, 1, ?)
    `);
    for (const c of SEED_CATEGORIES) {
      insertCat.run(c.id, c.slug, c.name_ar, c.name_fr, c.icon_key, c.sort_order, now);
    }

    const insertPlace = db.prepare(`
      INSERT OR IGNORE INTO places (
        id, category_id, slug, name_ar, name_fr, summary_ar, summary_fr,
        description_ar, description_fr, tips_ar, tips_fr, latitude, longitude,
        coordinates_verified, access_difficulty, swimming_status, verification_status,
        source_note, phone, opening_hours, amenities_json, image_key, image_url,
        is_featured, is_published, version, created_at, updated_at
      ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, '', ?, 1, 1, ?, ?)
    `);
    for (const p of SEED_PLACES) {
      insertPlace.run(
        p.id, p.category_id, p.slug, p.name_ar, p.name_fr, p.summary_ar, p.summary_fr,
        p.description_ar, p.description_fr, p.tips_ar, p.tips_fr, p.latitude, p.longitude,
        p.coordinates_verified, p.access_difficulty, p.swimming_status, p.verification_status,
        p.source_note, p.phone, p.opening_hours, p.amenities_json, p.image_key,
        p.is_featured, now, now
      );
    }

    const insertItn = db.prepare(`
      INSERT OR IGNORE INTO itineraries (
        id, title_ar, title_fr, summary_ar, summary_fr, distance_km,
        duration_minutes, difficulty, image_key, is_published, version, created_at, updated_at
      ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 1, 1, ?, ?)
    `);
    const insertStop = db.prepare(`
      INSERT OR IGNORE INTO itinerary_stops (id, itinerary_id, place_id, stop_order, note_ar, note_fr)
      VALUES (?, ?, ?, ?, ?, ?)
    `);
    for (const it of SEED_ITINERARIES) {
      insertItn.run(
        it.id, it.title_ar, it.title_fr, it.summary_ar, it.summary_fr,
        it.distance_km, it.duration_minutes, it.difficulty, it.image_key, now, now
      );
      for (const s of it.stops) {
        insertStop.run(s.id, it.id, s.place_id, s.stop_order, s.note_ar, s.note_fr);
      }
    }

    const insertEvt = db.prepare(`
      INSERT OR IGNORE INTO events (
        id, title_ar, title_fr, body_ar, body_fr, event_type, starts_at, ends_at,
        is_published, version, created_at, updated_at
      ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, 1, 1, ?, ?)
    `);
    for (const e of SEED_EVENTS) {
      insertEvt.run(e.id, e.title_ar, e.title_fr, e.body_ar, e.body_fr, e.event_type, e.starts_at, e.ends_at, now, now);
    }

    const insertEmg = db.prepare(`
      INSERT OR IGNORE INTO emergency_contacts (
        id, label_ar, label_fr, number, category, description_ar, description_fr,
        priority, version, updated_at
      ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, 1, ?)
    `);
    for (const em of SEED_EMERGENCY) {
      insertEmg.run(em.id, em.label_ar, em.label_fr, em.number, em.category, em.description_ar, em.description_fr, em.priority, now);
    }

    const insertHist = db.prepare(`
      INSERT OR IGNORE INTO history_entries (
        id, era_label_ar, era_label_fr, year_range, title_ar, title_fr,
        body_ar, body_fr, sort_order, source_note, version, updated_at
      ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1, ?)
    `);
    for (const h of SEED_HISTORY) {
      insertHist.run(h.id, h.era_label_ar, h.era_label_fr, h.year_range, h.title_ar, h.title_fr, h.body_ar, h.body_fr, h.sort_order, h.source_note, now);
    }
  });
}

module.exports = {
  seedDatabase,
  SEED_CATEGORIES,
  SEED_PLACES,
  SEED_ITINERARIES,
  SEED_EVENTS,
  SEED_EMERGENCY,
  SEED_HISTORY,
};
