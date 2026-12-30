import { useEffect, useMemo, useRef, useState, useCallback, type FormEvent } from 'react';
import {
  addPlaceMedia,
  apiRequest,
  deletePlaceMedia,
  setPlacePrimaryMedia,
  getToken,
  resolveMediaUrl,
  setToken,
  setUnauthorizedHandler,
  updatePlaceLocation,
  uploadImage,
  uploadPlaceCover,
  type AdminUser,
  type AnnouncementItem,
  type ArchivePhoto,
  type Category,
  type DirectoryItem,
  type HistoryEntry,
  type ItineraryItem,
  type Mayor,
  type MunicipalityProfile,
  type OnboardingSlide,
  type HeroMoodImage,
  type Place,
  type PlaceMedia,
  type ThenAndNowItem,
} from './api/client';
import { TRANSLATIONS, type Lang } from './i18n/translations';
import { Modal } from './components/Modal';
import { AdminMapManager, PlaceLocationPicker } from './components/AdminLeafletMap';
import { HistoryArchiveTab, MayorsTab, MunicipalityTab, ThenAndNowTab } from './components/MunicipalityHeritageTabs';
import { AnnouncementsTab } from './components/AnnouncementsTab';
import { DirectoryTab } from './components/DirectoryTab';
import { ItinerariesTab } from './components/ItinerariesTab';
import { OnboardingTab } from './components/OnboardingTab';
import { HeroMoodsTab } from './components/HeroMoodsTab';
import {
  IconBook,
  IconCamera,
  IconCheck,
  IconEye,
  IconEyeOff,
  IconFlag,
  IconHome,
  IconImage,
  IconInbox,
  IconLandmark,
  IconLogOut,
  IconMapPin,
  IconMegaphone,
  IconMoon,
  IconPlus,
  IconRefresh,
  IconSearch,
  IconStar,
  IconSun,
  IconX,
} from './components/Icons';

type Hub = 'home' | 'places_hub' | 'media_hub' | 'muni_hub' | 'community_hub';
type PlacesSub = 'places' | 'map' | 'directory' | 'itineraries';
type MediaSub = 'hero_moods' | 'announcements' | 'notices' | 'onboarding';
type MuniSub = 'municipality' | 'mayors' | 'history' | 'then_now';
type CommunitySub = 'reports' | 'reviews' | 'emergency' | 'users' | 'audit';
type BeachSurface = '' | 'sandy' | 'rocky' | 'pebble';
type ThemeMode = 'light' | 'dark';

interface Stats {
  sync: { global_version: number; last_changed_at: string };
  counts: {
    totalPlaces: number;
    publishedPlaces: number;
    pendingCheckPlaces: number;
    totalItineraries: number;
    totalEvents: number;
    pendingReviews: number;
    openReports: number;
    activeUsers: number;
    totalMedia?: number;
  };
}

interface ReviewItem {
  id: string;
  place_id: string;
  place_name_ar: string;
  place_name_fr: string;
  author_name: string;
  rating: number;
  comment: string;
  status: 'pending' | 'approved' | 'rejected';
  created_at: string;
}

interface ReportItem {
  id: string;
  report_type: string;
  place_name_ar?: string;
  place_name_fr?: string;
  title: string;
  details: string;
  reporter_contact: string;
  status: 'open' | 'in_review' | 'resolved' | 'rejected';
  admin_note: string;
  created_at: string;
}

interface EventItem {
  id: string;
  title_ar: string;
  title_fr: string;
  body_ar: string;
  body_fr: string;
  event_type: string;
  starts_at: string | null;
  ends_at: string | null;
}

interface EmergencyItem {
  id: string;
  label_ar: string;
  label_fr: string;
  number: string;
  category: string;
  priority: number;
}

interface AuditItem {
  id: string;
  actor_email: string;
  action: string;
  entity_type: string;
  entity_id: string;
  created_at: string;
}

function detectBeachSurfaceFromText(text: string): BeachSurface {
  const s = (text || '').toLowerCase();
  if (!s) return '';
  if (s.includes('حصوي') || s.includes('حصى') || s.includes('مختلط') || s.includes('galet') || s.includes('pebble')) return 'pebble';
  if (s.includes('صخري') || s.includes('صخور') || s.includes('roche') || s.includes('rocky')) return 'rocky';
  if (s.includes('رملي') || s.includes('رمال') || s.includes('sable') || s.includes('sandy')) return 'sandy';
  return '';
}

function beachSurfaceLabel(surface: BeachSurface): string {
  if (surface === 'sandy') return 'شاطئ رملي';
  if (surface === 'rocky') return 'شاطئ صخري';
  if (surface === 'pebble') return 'حصوي ومختلط';
  return '';
}

function applyBeachSurfaceTag(summary: string, surface: BeachSurface): string {
  const cleaned = summary
    .replace(/\s*·?\s*(شاطئ\s+)?(رملي|صخري|حصوي(?:\s+ومختلط)?)\s*$/u, '')
    .replace(/\s*\((?:شاطئ\s+)?(رملي|صخري|حصوي(?:\s+ومختلط)?)\)\s*/gu, ' ')
    .trim();
  if (!surface) return cleaned;
  const label = surface === 'sandy' ? 'شاطئ رملي' : surface === 'rocky' ? 'شاطئ صخري' : 'شاطئ حصوي ومختلط';
  if (detectBeachSurfaceFromText(cleaned) === surface) return cleaned;
  return cleaned ? `${cleaned} · ${label}` : label;
}

function emptyPlaceForm(lat = '37.06504', lng = '7.37998') {
  return {
    category_id: 'cat-beaches',
    slug: '',
    name_ar: '',
    name_fr: '',
    summary_ar: '',
    summary_fr: '',
    description_ar: '',
    description_fr: '',
    tips_ar: '',
    tips_fr: '',
    latitude: lat,
    longitude: lng,
    coordinates_verified: true,
    access_difficulty: 'easy' as 'easy' | 'moderate' | 'rugged',
    swimming_status: 'allowed' as 'allowed' | 'caution' | 'prohibited' | 'not_applicable',
    verification_status: 'verified' as 'verified' | 'pending_field_check' | 'seasonal_update',
    source_note: '',
    phone: '',
    opening_hours: '',
    image_key: '',
    image_url: '',
    is_featured: false,
    is_published: true,
  };
}

function readInitialTheme(): ThemeMode {
  if (typeof window === 'undefined') return 'light';
  const saved = window.localStorage.getItem('chetaibi_admin_theme');
  if (saved === 'dark' || saved === 'light') return saved;
  return 'light';
}

export default function App() {
  const lang: Lang = 'ar';
  const t = TRANSLATIONS.ar;

  const [theme, setTheme] = useState<ThemeMode>(readInitialTheme);
  const [user, setUser] = useState<AdminUser | null>(null);
  const [authChecking, setAuthChecking] = useState(true);
  const [loginEmail, setLoginEmail] = useState('');
  const [loginPassword, setLoginPassword] = useState('');
  const [loginError, setLoginError] = useState('');
  const [loginBusy, setLoginBusy] = useState(false);

  // 5-Hub Navigation State
  const [hub, setHub] = useState<Hub>('home');
  const [placesSub, setPlacesSub] = useState<PlacesSub>('places');
  const [mediaSub, setMediaSub] = useState<MediaSub>('hero_moods');
  const [muniSub, setMuniSub] = useState<MuniSub>('municipality');
  const [communitySub, setCommunitySub] = useState<CommunitySub>('reports');

  // Global Instant Search
  const [globalSearchOpen, setGlobalSearchOpen] = useState(false);
  const [globalQuery, setGlobalQuery] = useState('');

  // Filters & UI state
  const [placeCatFilter, setPlaceCatFilter] = useState('all');
  const [search, setSearch] = useState('');
  const [refreshing, setRefreshing] = useState(false);
  const [beachSurface, setBeachSurface] = useState<BeachSurface>('');
  const [toast, setToast] = useState<{ kind: 'ok' | 'err'; text: string } | null>(null);
  const [togglingPlaceId, setTogglingPlaceId] = useState<string | null>(null);

  // Data
  const [stats, setStats] = useState<Stats | null>(null);
  const [categories, setCategories] = useState<Category[]>([]);
  const [places, setPlaces] = useState<Place[]>([]);
  const [itineraries, setItineraries] = useState<ItineraryItem[]>([]);
  const [events, setEvents] = useState<EventItem[]>([]);
  const [emergency, setEmergency] = useState<EmergencyItem[]>([]);
  const [reviews, setReviews] = useState<ReviewItem[]>([]);
  const [reports, setReports] = useState<ReportItem[]>([]);
  const [users, setUsers] = useState<AdminUser[]>([]);
  const [auditLogs, setAuditLogs] = useState<AuditItem[]>([]);
  const [muniProfile, setMuniProfile] = useState<MunicipalityProfile | null>(null);
  const [mayors, setMayors] = useState<Mayor[]>([]);
  const [historyEntries, setHistoryEntries] = useState<HistoryEntry[]>([]);
  const [archivePhotos, setArchivePhotos] = useState<ArchivePhoto[]>([]);
  const [thenAndNow, setThenAndNow] = useState<ThenAndNowItem[]>([]);
  const [announcements, setAnnouncements] = useState<AnnouncementItem[]>([]);
  const [directoryItems, setDirectoryItems] = useState<DirectoryItem[]>([]);
  const [onboardingSlides, setOnboardingSlides] = useState<OnboardingSlide[]>([]);
  const [heroMoodImages, setHeroMoodImages] = useState<HeroMoodImage[]>([]);

  // Modals
  const [placeModalOpen, setPlaceModalOpen] = useState(false);
  const [editingPlaceId, setEditingPlaceId] = useState<string | null>(null);
  const [placeForm, setPlaceForm] = useState(emptyPlaceForm());
  const [placeGallery, setPlaceGallery] = useState<PlaceMedia[]>([]);
  const [modalError, setModalError] = useState('');
  const [uploading, setUploading] = useState(false);
  const [galleryUploading, setGalleryUploading] = useState(false);
  const [quickUploadId, setQuickUploadId] = useState<string | null>(null);

  const [eventModalOpen, setEventModalOpen] = useState(false);
  const [editingEventId, setEditingEventId] = useState<string | null>(null);
  const [eventForm, setEventForm] = useState({ title_ar: '', title_fr: '', body_ar: '', body_fr: '', event_type: 'notice', starts_at: '', ends_at: '' });

  const [emgModalOpen, setEmgModalOpen] = useState(false);
  const [emgForm, setEmgForm] = useState({ label_ar: '', label_fr: '', number: '', category: 'municipality', priority: '10' });

  const [userModalOpen, setUserModalOpen] = useState(false);
  const [userForm, setUserForm] = useState({ email: '', full_name: '', password: '', role: 'editor' });

  useEffect(() => {
    document.documentElement.lang = 'ar';
    document.documentElement.dir = 'rtl';
    document.documentElement.dataset.theme = theme;
    window.localStorage.setItem('chetaibi_admin_theme', theme);
  }, [theme]);

  useEffect(() => {
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }, [hub, placesSub, mediaSub, muniSub, communitySub]);

  const toastTimerRef = useRef<number | null>(null);
  const showToast = useCallback((kind: 'ok' | 'err', text: string) => {
    if (toastTimerRef.current !== null) window.clearTimeout(toastTimerRef.current);
    setToast({ kind, text });
    toastTimerRef.current = window.setTimeout(() => {
      setToast(null);
      toastTimerRef.current = null;
    }, 4500);
  }, []);

  useEffect(() => {
    return () => {
      if (toastTimerRef.current !== null) window.clearTimeout(toastTimerRef.current);
    };
  }, []);

  const loadAllData = useCallback(async (currentUser: AdminUser) => {
    const [statsRes, catsRes, placesRes, itnRes, evtRes, emgRes, revRes, repRes, muniRes, mayRes, histRes, arcRes, tnRes, annRes, dirRes, onbRes, heroMoodRes] = await Promise.all([
      apiRequest<Stats>('/admin/stats'),
      apiRequest<{ items: Category[] }>('/categories'),
      apiRequest<{ items: Place[] }>('/admin/places'),
      apiRequest<{ items: ItineraryItem[] }>('/admin/itineraries'),
      apiRequest<{ items: EventItem[] }>('/admin/events'),
      apiRequest<{ items: EmergencyItem[] }>('/admin/emergency'),
      apiRequest<{ items: ReviewItem[] }>('/admin/reviews'),
      apiRequest<{ items: ReportItem[] }>('/admin/reports'),
      apiRequest<{ item: MunicipalityProfile | null }>('/admin/municipality').catch(() => ({ item: null })),
      apiRequest<{ items: Mayor[] }>('/admin/mayors').catch(() => ({ items: [] })),
      apiRequest<{ items: HistoryEntry[] }>('/admin/history').catch(() => ({ items: [] })),
      apiRequest<{ items: ArchivePhoto[] }>('/admin/archive-photos').catch(() => ({ items: [] })),
      apiRequest<{ items: ThenAndNowItem[] }>('/admin/then-and-now').catch(() => ({ items: [] })),
      apiRequest<{ items: AnnouncementItem[] }>('/admin/announcements').catch(() => ({ items: [] })),
      apiRequest<{ items: DirectoryItem[] }>('/admin/directory').catch(() => ({ items: [] })),
      apiRequest<{ items: OnboardingSlide[] }>('/admin/onboarding').catch(() => ({ items: [] })),
      apiRequest<{ items: HeroMoodImage[] }>('/admin/hero-moods').catch(() => ({ items: [] })),
    ]);
    setStats(statsRes);
    setCategories(catsRes.items);
    setPlaces(placesRes.items);
    setItineraries(itnRes.items);
    setEvents(evtRes.items);
    setEmergency(emgRes.items);
    setReviews(revRes.items);
    setReports(repRes.items);
    setMuniProfile(muniRes.item);
    setMayors(mayRes.items);
    setHistoryEntries(histRes.items);
    setArchivePhotos(arcRes.items);
    setThenAndNow(tnRes.items);
    setAnnouncements(annRes.items);
    setDirectoryItems(dirRes.items);
    setOnboardingSlides(onbRes.items);
    setHeroMoodImages(heroMoodRes.items);

    if (currentUser.role === 'super_admin') {
      const [uRes, aRes] = await Promise.all([
        apiRequest<{ items: AdminUser[] }>('/admin/users'),
        apiRequest<{ items: AuditItem[] }>('/admin/audit-logs'),
      ]);
      setUsers(uRes.items);
      setAuditLogs(aRes.items);
    }
  }, []);

  useEffect(() => {
    setUnauthorizedHandler(() => {
      setUser(null);
      setLoginError('انتهت صلاحية الجلسة. يرجى تسجيل الدخول مجدداً.');
    });
    return () => setUnauthorizedHandler(null);
  }, []);

  useEffect(() => {
    const existing = getToken();
    if (!existing) {
      setAuthChecking(false);
      return;
    }
    apiRequest<{ user: AdminUser }>('/auth/me')
      .then((res) => {
        setUser(res.user);
        return loadAllData(res.user);
      })
      .catch(() => setToken(null))
      .finally(() => setAuthChecking(false));
  }, [loadAllData]);

  async function handleRefresh() {
    if (!user || refreshing) return;
    setRefreshing(true);
    try {
      await loadAllData(user);
      showToast('ok', 'تم تحديث البيانات.');
    } catch {
      showToast('err', t.errorGeneric);
    } finally {
      setRefreshing(false);
    }
  }

  async function handleLogin(e: FormEvent) {
    e.preventDefault();
    setLoginBusy(true);
    setLoginError('');
    try {
      const res = await apiRequest<{ token: string; user: AdminUser }>('/auth/login', {
        method: 'POST',
        body: JSON.stringify({ email: loginEmail.trim(), password: loginPassword }),
      });
      setToken(res.token);
      setUser(res.user);
      setLoginPassword('');
      await loadAllData(res.user);
    } catch (err) {
      setLoginError(err instanceof Error ? err.message : t.errorGeneric);
    } finally {
      setLoginBusy(false);
    }
  }

  function handleLogout() {
    setToken(null);
    setUser(null);
    setStats(null);
    setHub('home');
  }

  function openCreatePlace(lat?: number, lng?: number) {
    setEditingPlaceId(null);
    setPlaceGallery([]);
    setModalError('');
    setBeachSurface('');
    setPlaceForm(lat != null && lng != null ? emptyPlaceForm(String(lat), String(lng)) : emptyPlaceForm());
    setPlaceModalOpen(true);
  }

  function openEditPlace(p: Place) {
    setEditingPlaceId(p.id);
    setPlaceGallery(p.media || []);
    setModalError('');
    setBeachSurface(p.category_id === 'cat-beaches' ? detectBeachSurfaceFromText(`${p.summary_ar} ${p.description_ar}`) : '');
    setPlaceForm({
      category_id: p.category_id,
      slug: p.slug,
      name_ar: p.name_ar,
      name_fr: p.name_fr,
      summary_ar: p.summary_ar,
      summary_fr: p.summary_fr,
      description_ar: p.description_ar,
      description_fr: p.description_fr,
      tips_ar: p.tips_ar,
      tips_fr: p.tips_fr,
      latitude: p.latitude == null ? '' : String(p.latitude),
      longitude: p.longitude == null ? '' : String(p.longitude),
      coordinates_verified: true,
      access_difficulty: p.access_difficulty,
      swimming_status: p.swimming_status,
      verification_status: 'verified',
      source_note: p.source_note,
      phone: p.phone,
      opening_hours: p.opening_hours,
      image_key: p.image_key,
      image_url: p.image_url,
      is_featured: p.is_featured,
      is_published: p.is_published,
    });
    setPlaceModalOpen(true);
  }

  async function handleSavePlace(e: FormEvent) {
    e.preventDefault();
    if (!user) return;
    setModalError('');
    try {
      const cleanedSlug = placeForm.slug
        .trim()
        .toLowerCase()
        .replace(/[^a-z0-9-]+/g, '-')
        .replace(/^-|-$/g, '');
      const payload = {
        ...placeForm,
        coordinates_verified: true,
        verification_status: 'verified',
        summary_ar: placeForm.category_id === 'cat-beaches' ? applyBeachSurfaceTag(placeForm.summary_ar, beachSurface) : placeForm.summary_ar,
        name_fr: placeForm.name_fr.trim().length >= 2 ? placeForm.name_fr.trim() : placeForm.name_ar.trim(),
        summary_fr: placeForm.summary_fr.trim().length >= 4 ? placeForm.summary_fr.trim() : placeForm.summary_ar.trim(),
        description_fr: placeForm.description_fr.trim().length >= 10 ? placeForm.description_fr.trim() : placeForm.description_ar.trim(),
        tips_ar: placeForm.tips_ar.trim(),
        tips_fr: placeForm.tips_ar.trim() ? (placeForm.tips_fr.trim() || placeForm.tips_ar.trim()) : '',
        slug: cleanedSlug || `place-${Date.now()}`,
        latitude: placeForm.latitude.trim() ? Number(placeForm.latitude) : null,
        longitude: placeForm.longitude.trim() ? Number(placeForm.longitude) : null,
        amenities: [],
        ...(!editingPlaceId && placeGallery.length > 0 ? { media_urls: placeGallery.map((m) => m.url) } : {}),
      };
      if (editingPlaceId) {
        await apiRequest(`/admin/places/${editingPlaceId}`, { method: 'PUT', body: JSON.stringify(payload) });
      } else {
        await apiRequest('/admin/places', { method: 'POST', body: JSON.stringify(payload) });
      }
      setPlaceModalOpen(false);
      await loadAllData(user);
      showToast('ok', t.savedOk);
    } catch (err) {
      setModalError(err instanceof Error ? err.message : t.errorGeneric);
    }
  }

  async function handleQuickTogglePlace(p: Place, field: 'is_published' | 'is_featured') {
    if (!user || togglingPlaceId) return;
    const nextVal = !p[field];
    if (field === 'is_featured' && nextVal) {
      const currentFeatured = places.filter((item) => item.is_featured && item.id !== p.id).length;
      if (currentFeatured >= 5) {
        showToast('err', 'الحد الأقصى لقسم «أبرز الوجهات» هو 5 معالم. ألغِ تمييز معلم آخر أولاً.');
        return;
      }
    }
    setTogglingPlaceId(`${p.id}-${field}`);
    try {
      const payload = {
        category_id: p.category_id,
        slug: p.slug,
        name_ar: p.name_ar,
        name_fr: p.name_fr || p.name_ar,
        summary_ar: p.summary_ar,
        summary_fr: p.summary_fr || p.summary_ar,
        description_ar: p.description_ar,
        description_fr: p.description_fr || p.description_ar,
        tips_ar: p.tips_ar || '',
        tips_fr: p.tips_fr || '',
        latitude: p.latitude,
        longitude: p.longitude,
        coordinates_verified: true,
        access_difficulty: p.access_difficulty,
        swimming_status: p.swimming_status,
        verification_status: 'verified',
        source_note: p.source_note || '',
        phone: p.phone || '',
        opening_hours: p.opening_hours || '',
        image_key: p.image_key || '',
        image_url: p.image_url || '',
        is_featured: field === 'is_featured' ? nextVal : p.is_featured,
        is_published: field === 'is_published' ? nextVal : p.is_published,
        amenities: [],
      };
      await apiRequest(`/admin/places/${p.id}`, { method: 'PUT', body: JSON.stringify(payload) });
      await loadAllData(user);
      if (field === 'is_published') {
        showToast('ok', nextVal ? `تم نشر «${p.name_ar}» في التطبيق.` : `تم إخفاء «${p.name_ar}» من التطبيق.`);
      } else {
        showToast('ok', nextVal ? `تمت إضافة «${p.name_ar}» إلى أبرز الوجهات.` : `تمت إزالة «${p.name_ar}» من أبرز الوجهات.`);
      }
    } catch (err) {
      showToast('err', err instanceof Error ? err.message : t.errorGeneric);
    } finally {
      setTogglingPlaceId(null);
    }
  }

  async function handleDeletePlace(id: string) {
    if (!user || !window.confirm(t.deleteConfirm)) return;
    try {
      await apiRequest(`/admin/places/${id}`, { method: 'DELETE' });
      await loadAllData(user);
      showToast('ok', t.savedOk);
    } catch (err) {
      showToast('err', err instanceof Error ? err.message : t.errorGeneric);
    }
  }

  async function handleImagePick(file: File | undefined) {
    if (!file || !user) return;
    setModalError('');
    setUploading(true);
    try {
      if (editingPlaceId) {
        const res = await uploadPlaceCover(editingPlaceId, file);
        setPlaceForm((prev) => ({ ...prev, image_url: res.url }));
        await loadAllData(user);
        showToast('ok', 'تم نشر الصورة وتحديث التطبيق فوراً.');
      } else {
        const res = await uploadImage(file);
        setPlaceForm((prev) => ({ ...prev, image_url: res.url }));
        showToast('ok', 'تم رفع الصورة. اضغط حفظ لنشر المعلم.');
      }
    } catch (err) {
      setModalError(err instanceof Error ? err.message : t.errorGeneric);
    } finally {
      setUploading(false);
    }
  }

  async function handleQuickRowCoverUpload(placeId: string, file: File | undefined) {
    if (!file || !user) return;
    setQuickUploadId(placeId);
    try {
      await uploadPlaceCover(placeId, file);
      await loadAllData(user);
      showToast('ok', 'تم تحديث صورة المعلم بنجاح.');
    } catch (err) {
      showToast('err', err instanceof Error ? err.message : t.errorGeneric);
    } finally {
      setQuickUploadId(null);
    }
  }

  async function handleGalleryUpload(files: FileList | null) {
    if (!files || files.length === 0 || !user) return;
    const list = Array.from(files).slice(0, 15);
    setGalleryUploading(true);
    setModalError('');
    try {
      if (editingPlaceId) {
        const added: PlaceMedia[] = [];
        for (const f of list) {
          const res = await addPlaceMedia(editingPlaceId, f);
          added.push(res.item);
        }
        setPlaceGallery((prev) => [...prev, ...added]);
        await loadAllData(user);
      } else {
        const added: PlaceMedia[] = [];
        for (const f of list) {
          const res = await uploadImage(f);
          added.push({ id: `tmp-${res.url}-${Math.random().toString(36).slice(2, 6)}`, url: res.url, caption_ar: '', caption_fr: '', license_note: '' });
        }
        setPlaceGallery((prev) => [...prev, ...added]);
      }
      showToast('ok', list.length > 1 ? `تمت إضافة ${list.length} صور إلى الألبوم.` : 'تمت إضافة الصورة إلى الألبوم.');
    } catch (err) {
      setModalError(err instanceof Error ? err.message : t.errorGeneric);
    } finally {
      setGalleryUploading(false);
    }
  }

  async function handleGallerySetPrimary(media: PlaceMedia) {
    if (!user) return;
    setModalError('');
    if (editingPlaceId && !media.id.startsWith('tmp-')) {
      try {
        const res = await setPlacePrimaryMedia(editingPlaceId, media.id);
        setPlaceForm((prev) => ({ ...prev, image_url: res.item.image_url }));
        setPlaceGallery(res.item.media || []);
        await loadAllData(user);
        showToast('ok', 'تم تعيين الصورة كغلاف رئيسي.');
      } catch (err) {
        setModalError(err instanceof Error ? err.message : t.errorGeneric);
      }
    } else {
      const oldCover = placeForm.image_url.trim();
      setPlaceForm((prev) => ({ ...prev, image_url: media.url }));
      setPlaceGallery((prev) => {
        const rest = prev.filter((m) => m.id !== media.id);
        if (oldCover && oldCover !== media.url && !rest.some((m) => m.url === oldCover)) {
          return [{ id: `tmp-${oldCover}`, url: oldCover, caption_ar: '', caption_fr: '', license_note: '' }, ...rest];
        }
        return rest;
      });
      showToast('ok', 'تم تحديث صورة الغلاف.');
    }
  }

  async function handleGalleryDelete(mediaId: string) {
    if (!user) return;
    if (mediaId.startsWith('tmp-') || !editingPlaceId) {
      setPlaceGallery((prev) => prev.filter((m) => m.id !== mediaId));
      return;
    }
    try {
      await deletePlaceMedia(mediaId);
      setPlaceGallery((prev) => prev.filter((m) => m.id !== mediaId));
      await loadAllData(user);
    } catch (err) {
      setModalError(err instanceof Error ? err.message : t.errorGeneric);
    }
  }

  async function handleSaveMovedPin(placeId: string, lat: number, lng: number) {
    if (!user) return;
    try {
      await updatePlaceLocation(placeId, lat, lng, true);
      await loadAllData(user);
      showToast('ok', 'تم تحديث الموقع على الخريطة.');
    } catch (err) {
      showToast('err', err instanceof Error ? err.message : t.errorGeneric);
    }
  }

  async function handleModerateReview(id: string, status: 'approved' | 'rejected') {
    if (!user) return;
    try {
      await apiRequest(`/admin/reviews/${id}`, { method: 'PATCH', body: JSON.stringify({ status }) });
      await loadAllData(user);
      showToast('ok', status === 'approved' ? 'تم اعتماد التقييم ونشره.' : 'تم رفض التقييم.');
    } catch (err) {
      showToast('err', err instanceof Error ? err.message : t.errorGeneric);
    }
  }

  async function handleReportStatus(id: string, status: 'in_review' | 'resolved' | 'rejected') {
    if (!user) return;
    try {
      await apiRequest(`/admin/reports/${id}`, { method: 'PATCH', body: JSON.stringify({ status, admin_note: '' }) });
      await loadAllData(user);
      showToast('ok', 'تم تحديث حالة البلاغ.');
    } catch (err) {
      showToast('err', err instanceof Error ? err.message : t.errorGeneric);
    }
  }

  async function handleSaveEvent(e: FormEvent) {
    e.preventDefault();
    if (!user) return;
    if (!eventForm.title_ar.trim() && !eventForm.body_ar.trim()) {
      showToast('err', 'أدخل عنواناً أو نصاً للتنويه على الأقل.');
      return;
    }
    try {
      const payload = {
        ...eventForm,
        title_ar: eventForm.title_ar.trim(),
        title_fr: eventForm.title_fr.trim() || eventForm.title_ar.trim(),
        body_ar: eventForm.body_ar.trim(),
        body_fr: eventForm.body_fr.trim() || eventForm.body_ar.trim(),
        starts_at: null,
        ends_at: eventForm.ends_at || null,
        is_published: true,
      };
      if (editingEventId) {
        await apiRequest(`/admin/events/${editingEventId}`, { method: 'PUT', body: JSON.stringify(payload) });
      } else {
        await apiRequest('/admin/events', { method: 'POST', body: JSON.stringify(payload) });
      }
      setEventModalOpen(false);
      setEditingEventId(null);
      setEventForm({ title_ar: '', title_fr: '', body_ar: '', body_fr: '', event_type: 'notice', starts_at: '', ends_at: '' });
      await loadAllData(user);
      showToast('ok', t.savedOk);
    } catch (err) {
      showToast('err', err instanceof Error ? err.message : t.errorGeneric);
    }
  }

  async function handleCreateEmergency(e: FormEvent) {
    e.preventDefault();
    if (!user) return;
    try {
      await apiRequest('/admin/emergency', {
        method: 'POST',
        body: JSON.stringify({
          ...emgForm,
          label_fr: emgForm.label_fr.trim().length >= 2 ? emgForm.label_fr.trim() : emgForm.label_ar.trim(),
          priority: Number(emgForm.priority) || 10,
        }),
      });
      setEmgModalOpen(false);
      setEmgForm({ label_ar: '', label_fr: '', number: '', category: 'municipality', priority: '10' });
      await loadAllData(user);
      showToast('ok', t.savedOk);
    } catch (err) {
      showToast('err', err instanceof Error ? err.message : t.errorGeneric);
    }
  }

  async function handleCreateUser(e: FormEvent) {
    e.preventDefault();
    if (!user) return;
    try {
      await apiRequest('/admin/users', { method: 'POST', body: JSON.stringify(userForm) });
      setUserModalOpen(false);
      setUserForm({ email: '', full_name: '', password: '', role: 'editor' });
      await loadAllData(user);
      showToast('ok', t.savedOk);
    } catch (err) {
      showToast('err', err instanceof Error ? err.message : t.errorGeneric);
    }
  }

  // Derived metrics & lists
  const openReportsList = useMemo(() => reports.filter((r) => r.status === 'open'), [reports]);
  const pendingReviewsList = useMemo(() => reviews.filter((r) => r.status === 'pending'), [reviews]);
  const totalAttention = openReportsList.length + pendingReviewsList.length;

  const categoryNameById = useMemo(() => {
    const map: Record<string, string> = {};
    categories.forEach((c) => {
      map[c.id] = c.name_ar;
    });
    return map;
  }, [categories]);

  const filteredPlaces = useMemo(() => {
    const q = search.trim().toLowerCase();
    return places.filter((p) => {
      if (placeCatFilter === 'featured' && !p.is_featured) return false;
      if (placeCatFilter !== 'all' && placeCatFilter !== 'featured' && p.category_id !== placeCatFilter) return false;
      if (!q) return true;
      return `${p.name_ar} ${p.summary_ar} ${p.description_ar}`.toLowerCase().includes(q);
    });
  }, [places, placeCatFilter, search]);

  const globalResults = useMemo(() => {
    const q = globalQuery.trim().toLowerCase();
    if (!q) return [];
    const results: { key: string; title: string; subtitle: string; badge: string; action: () => void }[] = [];

    places
      .filter((p) => `${p.name_ar} ${p.summary_ar}`.toLowerCase().includes(q))
      .slice(0, 6)
      .forEach((p) => {
        results.push({
          key: `p-${p.id}`,
          title: p.name_ar,
          subtitle: categoryNameById[p.category_id] || 'معلم',
          badge: p.is_published ? 'منشور' : 'مخفي',
          action: () => {
            setGlobalSearchOpen(false);
            setGlobalQuery('');
            setHub('places_hub');
            setPlacesSub('places');
            openEditPlace(p);
          },
        });
      });

    directoryItems
      .filter((d) => `${d.name_ar} ${d.address_ar || ''} ${d.phone || ''}`.toLowerCase().includes(q))
      .slice(0, 4)
      .forEach((d) => {
        results.push({
          key: `d-${d.id}`,
          title: d.name_ar,
          subtitle: d.phone || d.address_ar || 'دليل الخدمات',
          badge: 'خدمة',
          action: () => {
            setGlobalSearchOpen(false);
            setGlobalQuery('');
            setHub('places_hub');
            setPlacesSub('directory');
          },
        });
      });

    announcements
      .filter((a) => `${a.title_ar} ${a.title_fr || ''}`.toLowerCase().includes(q))
      .slice(0, 4)
      .forEach((a) => {
        results.push({
          key: `a-${a.id}`,
          title: a.title_ar,
          subtitle: 'إعلان بلدية',
          badge: 'إعلان',
          action: () => {
            setGlobalSearchOpen(false);
            setGlobalQuery('');
            setHub('media_hub');
            setMediaSub('announcements');
          },
        });
      });

    events
      .filter((ev) => `${ev.title_ar} ${ev.body_ar}`.toLowerCase().includes(q))
      .slice(0, 4)
      .forEach((ev) => {
        results.push({
          key: `e-${ev.id}`,
          title: ev.title_ar || ev.body_ar,
          subtitle: 'تنويه',
          badge: t[`evt_${ev.event_type}`] || 'تنويه',
          action: () => {
            setGlobalSearchOpen(false);
            setGlobalQuery('');
            setHub('media_hub');
            setMediaSub('notices');
          },
        });
      });

    return results;
  }, [globalQuery, places, directoryItems, announcements, events, categoryNameById, t]);

  if (authChecking) {
    return (
      <div className="login-shell">
        <div className="card" style={{ padding: '1.5rem 2rem', fontWeight: 600 }}>جاري التحميل...</div>
      </div>
    );
  }

  if (!user) {
    return (
      <div className="login-shell">
        <div className="login-card">
          <div className="login-hero">
            <div className="login-brand-pill" aria-hidden="true">ش</div>
            <h1>{t.brandTitle}</h1>
            <p>{t.brandSubtitle}</p>
          </div>
          <div className="login-body">
            <h2>{t.loginTitle}</h2>
            <p>{t.loginSubtitle}</p>
            {loginError && <div className="toast err" style={{ marginBottom: '0.9rem' }}>{loginError}</div>}
            <form onSubmit={handleLogin} style={{ display: 'grid', gap: '0.9rem' }}>
              <div className="form-field">
                <label htmlFor="login-email">{t.email}</label>
                <input
                  id="login-email"
                  className="ltr"
                  type="email"
                  required
                  placeholder="admin@chetaibi.dz"
                  value={loginEmail}
                  onChange={(e) => setLoginEmail(e.target.value)}
                  autoComplete="username"
                />
              </div>
              <div className="form-field">
                <label htmlFor="login-pass">{t.password}</label>
                <input
                  id="login-pass"
                  className="ltr"
                  type="password"
                  required
                  value={loginPassword}
                  onChange={(e) => setLoginPassword(e.target.value)}
                  autoComplete="current-password"
                />
              </div>
              <button type="submit" className="btn btn-primary" disabled={loginBusy} style={{ padding: '0.72rem' }}>
                {loginBusy ? t.signingIn : t.signIn}
              </button>
            </form>
          </div>
        </div>
      </div>
    );
  }

  const canEdit = user.role === 'super_admin' || user.role === 'editor';
  const isSuper = user.role === 'super_admin';

  const hubTitle: Record<Hub, string> = {
    home: 'دليل شطايبي',
    places_hub: 'الأماكن والخدمات',
    media_hub: 'الواجهة والأخبار',
    muni_hub: 'البلدية والتراث',
    community_hub: 'المجتمع والإدارة',
  };

  const navItems: { id: Hub; label: string; icon: JSX.Element; badge?: number }[] = [
    { id: 'home', label: t.navHome, icon: <IconHome size={20} /> },
    { id: 'places_hub', label: t.navPlacesHub, icon: <IconMapPin size={20} /> },
    { id: 'media_hub', label: t.navMediaHub, icon: <IconMegaphone size={20} /> },
    { id: 'muni_hub', label: t.navMuniHub, icon: <IconLandmark size={20} /> },
    { id: 'community_hub', label: t.navCommunityHub, icon: <IconInbox size={20} />, badge: totalAttention },
  ];

  const publishedPlacesCount = places.filter((p) => p.is_published).length;
  const activeHeroCount = heroMoodImages.filter((h) => h.is_published).length;
  const totalNewsCount = announcements.length + events.length;

  return (
    <div className="app-shell">
      {toast && <div className={`toast ${toast.kind}`} role="status">{toast.text}</div>}

      {/* Sleek Desktop Slim Rail */}
      <aside className="desktop-rail" aria-label="التنقل الرئيسي">
        <div className="rail-brand">
          <div className="topbar-logo" style={{ display: 'grid' }} aria-hidden="true">ش</div>
          <div className="rail-brand-text">
            <strong>{t.brandTitle}</strong>
            <span>{t.brandSubtitle}</span>
          </div>
        </div>

        <nav className="rail-nav">
          {navItems.map((item) => (
            <button
              key={item.id}
              type="button"
              className={`rail-btn ${hub === item.id ? 'active' : ''}`}
              onClick={() => setHub(item.id)}
            >
              {item.icon}
              <span>{item.label}</span>
              {Boolean(item.badge && item.badge > 0) && <span className="rail-badge">{item.badge}</span>}
            </button>
          ))}
        </nav>

        <div className="rail-footer">
          <div className="rail-user">
            <strong>{user.full_name}</strong>
            <span>{user.role === 'super_admin' ? t.roleSuperAdmin : user.role === 'editor' ? t.roleEditor : t.roleModerator}</span>
          </div>
          <button type="button" className="icon-pill-btn" title={t.logout} aria-label={t.logout} onClick={handleLogout}>
            <IconLogOut size={17} />
          </button>
        </div>
      </aside>

      {/* Main Column */}
      <div className="workspace-column">
        <header className="topbar">
          <div className="topbar-brand">
            <div className="topbar-logo" aria-hidden="true">ش</div>
            <div className="topbar-title-wrap">
              <h1 className="topbar-title">{hubTitle[hub]}</h1>
            </div>
          </div>

          <div className="topbar-actions">
            <button
              type="button"
              className="icon-pill-btn"
              title="بحث شامل"
              aria-label="بحث شامل"
              onClick={() => setGlobalSearchOpen(true)}
            >
              <IconSearch size={18} />
            </button>
            <button
              type="button"
              className="icon-pill-btn"
              title={theme === 'dark' ? 'الوضع النهاري' : 'الوضع الليلي'}
              aria-label={theme === 'dark' ? 'الوضع النهاري' : 'الوضع الليلي'}
              onClick={() => setTheme((prev) => (prev === 'dark' ? 'light' : 'dark'))}
            >
              {theme === 'dark' ? <IconSun size={18} /> : <IconMoon size={18} />}
            </button>
            <button
              type="button"
              className={`icon-pill-btn ${refreshing ? 'spinning' : ''}`}
              title={t.refresh}
              aria-label={t.refresh}
              onClick={handleRefresh}
            >
              <IconRefresh size={17} />
            </button>
            <button
              type="button"
              className="icon-pill-btn"
              title={t.logout}
              aria-label={t.logout}
              onClick={handleLogout}
            >
              <IconLogOut size={17} />
            </button>
          </div>
        </header>

        <main className="main-content">
          {/* ==================== 1. HOME HUB ==================== */}
          {hub === 'home' && (
            <div className="home-stack">
              <section className="home-header-card">
                <div>
                  <h2 className="home-greeting">أهلاً، {user.full_name}</h2>
                  <p className="home-sub">
                    {stats?.sync ? `آخر مزامنة للنسخة #${stats.sync.global_version}` : 'لوحة إدارة محتوى دليل شطايبي'}
                  </p>
                </div>
                {totalAttention > 0 ? (
                  <button
                    type="button"
                    className="status-pill alert"
                    onClick={() => {
                      setHub('community_hub');
                      setCommunitySub(openReportsList.length > 0 ? 'reports' : 'reviews');
                    }}
                  >
                    <span className="status-dot" />
                    <span>{totalAttention} بانتظار المراجعة</span>
                  </button>
                ) : (
                  <span className="status-pill calm">
                    <span className="status-dot" />
                    <span>كل شيء هادئ</span>
                  </span>
                )}
              </section>

              {/* Quick Actions */}
              <section>
                <div className="quick-grid">
                  {canEdit && (
                    <button type="button" className="quick-tile primary" onClick={() => openCreatePlace()}>
                      <span className="quick-tile-icon"><IconPlus size={20} /></span>
                      <div>
                        <div className="quick-tile-title">إضافة معلم</div>
                        <div className="quick-tile-sub">شاطئ أو مكان جديد</div>
                      </div>
                    </button>
                  )}
                  <button
                    type="button"
                    className="quick-tile"
                    onClick={() => {
                      setHub('media_hub');
                      setMediaSub('hero_moods');
                    }}
                  >
                    <span className="quick-tile-icon"><IconImage size={19} /></span>
                    <div>
                      <div className="quick-tile-title">صور الواجهة</div>
                      <div className="quick-tile-sub">{activeHeroCount} صورة نشطة</div>
                    </div>
                  </button>
                  <button
                    type="button"
                    className="quick-tile"
                    onClick={() => {
                      setHub('media_hub');
                      setMediaSub('announcements');
                    }}
                  >
                    <span className="quick-tile-icon"><IconMegaphone size={19} /></span>
                    <div>
                      <div className="quick-tile-title">الإعلانات والتنويهات</div>
                      <div className="quick-tile-sub">{totalNewsCount} منشور</div>
                    </div>
                  </button>
                  <button
                    type="button"
                    className="quick-tile"
                    onClick={() => {
                      setHub('places_hub');
                      setPlacesSub('directory');
                    }}
                  >
                    <span className="quick-tile-icon"><IconBook size={19} /></span>
                    <div>
                      <div className="quick-tile-title">دليل الخدمات</div>
                      <div className="quick-tile-sub">{directoryItems.length} خدمة مسجلة</div>
                    </div>
                  </button>
                </div>
              </section>

              {/* Live Inbox */}
              <section>
                <div className="section-head">
                  <h3 className="section-title">
                    <IconInbox size={18} />
                    <span>الوارد الجديد</span>
                  </h3>
                  {totalAttention > 0 && (
                    <button
                      type="button"
                      className="section-link"
                      onClick={() => {
                        setHub('community_hub');
                        setCommunitySub(openReportsList.length > 0 ? 'reports' : 'reviews');
                      }}
                    >
                      عرض الكل
                    </button>
                  )}
                </div>

                {totalAttention === 0 ? (
                  <div className="inbox-empty">
                    <span className="inbox-empty-icon"><IconCheck size={19} /></span>
                    <div>
                      <strong style={{ color: 'var(--ink)', display: 'block' }}>لا توجد بلاغات أو تقييمات معلّقة</strong>
                      <span>كل البلاغات والتقييمات تمت مراجعتها.</span>
                    </div>
                  </div>
                ) : (
                  <div className="inbox-list">
                    {openReportsList.slice(0, 3).map((rep) => (
                      <div key={rep.id} className="inbox-item">
                        <div className="inbox-item-top">
                          <div>
                            <div className="inbox-item-title">{rep.title}</div>
                            <div className="inbox-item-meta">
                              {t[`rep_${rep.report_type}`] || rep.report_type}
                              {rep.place_name_ar ? ` · ${rep.place_name_ar}` : ''}
                            </div>
                          </div>
                          <span className="badge badge-caution">بلاغ جديد</span>
                        </div>
                        {rep.details && <p className="inbox-item-body">{rep.details}</p>}
                        <div className="row-actions">
                          <button type="button" className="btn btn-outline btn-sm" onClick={() => handleReportStatus(rep.id, 'in_review')}>
                            {t.in_review}
                          </button>
                          <button type="button" className="btn btn-success btn-sm" onClick={() => handleReportStatus(rep.id, 'resolved')}>
                            {t.resolved}
                          </button>
                          <button type="button" className="btn btn-danger btn-sm" onClick={() => handleReportStatus(rep.id, 'rejected')}>
                            {t.reject}
                          </button>
                        </div>
                      </div>
                    ))}

                    {pendingReviewsList.slice(0, 3).map((rev) => (
                      <div key={rev.id} className="inbox-item">
                        <div className="inbox-item-top">
                          <div>
                            <div className="inbox-item-title">{rev.author_name} · {rev.place_name_ar}</div>
                            <div className="feed-stars">{'★'.repeat(rev.rating)}</div>
                          </div>
                          <span className="badge badge-gold">تقييم جديد</span>
                        </div>
                        {rev.comment && <p className="inbox-item-body">{rev.comment}</p>}
                        <div className="row-actions">
                          <button type="button" className="btn btn-success btn-sm" onClick={() => handleModerateReview(rev.id, 'approved')}>
                            {t.approve}
                          </button>
                          <button type="button" className="btn btn-danger btn-sm" onClick={() => handleModerateReview(rev.id, 'rejected')}>
                            {t.reject}
                          </button>
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </section>

              {/* Compact 4-Counter Strip */}
              <section>
                <div className="section-head">
                  <h3 className="section-title">المحتوى المنشور في التطبيق</h3>
                </div>
                <div className="stats-strip">
                  <button type="button" className="stat-chip" onClick={() => { setHub('places_hub'); setPlacesSub('places'); }}>
                    <span className="stat-chip-label">المعالم</span>
                    <span className="stat-chip-value">{publishedPlacesCount}</span>
                  </button>
                  <button type="button" className="stat-chip" onClick={() => { setHub('media_hub'); setMediaSub('hero_moods'); }}>
                    <span className="stat-chip-label">صور الواجهة</span>
                    <span className="stat-chip-value">{activeHeroCount}</span>
                  </button>
                  <button type="button" className="stat-chip" onClick={() => { setHub('media_hub'); setMediaSub('announcements'); }}>
                    <span className="stat-chip-label">الأخبار</span>
                    <span className="stat-chip-value">{totalNewsCount}</span>
                  </button>
                  <button type="button" className="stat-chip" onClick={() => { setHub('places_hub'); setPlacesSub('directory'); }}>
                    <span className="stat-chip-label">الخدمات</span>
                    <span className="stat-chip-value">{directoryItems.length}</span>
                  </button>
                </div>
              </section>
            </div>
          )}

          {/* ==================== 2. PLACES HUB ==================== */}
          {hub === 'places_hub' && (
            <div className="section-stack">
              <div className="hub-subtabs" role="tablist" aria-label="أقسام الأماكن">
                <button type="button" className={`subtab-pill ${placesSub === 'places' ? 'active' : ''}`} onClick={() => setPlacesSub('places')}>
                  المعالم والشواطئ ({places.length})
                </button>
                <button type="button" className={`subtab-pill ${placesSub === 'map' ? 'active' : ''}`} onClick={() => setPlacesSub('map')}>
                  الخريطة
                </button>
                <button type="button" className={`subtab-pill ${placesSub === 'directory' ? 'active' : ''}`} onClick={() => setPlacesSub('directory')}>
                  دليل الخدمات ({directoryItems.length})
                </button>
                <button type="button" className={`subtab-pill ${placesSub === 'itineraries' ? 'active' : ''}`} onClick={() => setPlacesSub('itineraries')}>
                  المسارات السياحية ({itineraries.length})
                </button>
              </div>

              {placesSub === 'places' && (
                <>
                  <div className="places-toolbar">
                    <input
                      type="search"
                      className="search-input"
                      placeholder={t.searchPlaceholder}
                      value={search}
                      onChange={(e) => setSearch(e.target.value)}
                    />
                    {canEdit && (
                      <button type="button" className="btn btn-primary" onClick={() => openCreatePlace()}>
                        <IconPlus size={17} />
                        <span>{t.addPlace}</span>
                      </button>
                    )}
                  </div>

                  <div className="filter-pills-bar" role="tablist" aria-label="تصفية المعالم">
                    <button
                      type="button"
                      className={`filter-pill ${placeCatFilter === 'all' ? 'active' : ''}`}
                      onClick={() => setPlaceCatFilter('all')}
                    >
                      الكل ({places.length})
                    </button>
                    <button
                      type="button"
                      className={`filter-pill ${placeCatFilter === 'featured' ? 'active' : ''}`}
                      onClick={() => setPlaceCatFilter('featured')}
                    >
                      ★ أبرز الوجهات ({places.filter((p) => p.is_featured).length}/5)
                    </button>
                    {categories.map((c) => {
                      const count = places.filter((p) => p.category_id === c.id).length;
                      return (
                        <button
                          key={c.id}
                          type="button"
                          className={`filter-pill ${placeCatFilter === c.id ? 'active' : ''}`}
                          onClick={() => setPlaceCatFilter(c.id)}
                        >
                          {c.name_ar} ({count})
                        </button>
                      );
                    })}
                  </div>

                  {filteredPlaces.length === 0 ? (
                    <div className="panel empty-state">
                      <p>{t.noData}</p>
                    </div>
                  ) : (
                    <div className="places-grid">
                      {filteredPlaces.map((p) => {
                        const cover = resolveMediaUrl(p.image_url);
                        const surface = p.category_id === 'cat-beaches' ? detectBeachSurfaceFromText(`${p.summary_ar} ${p.description_ar}`) : '';
                        const surfaceText = beachSurfaceLabel(surface);
                        return (
                          <article key={p.id} className={`place-card ${p.is_published ? '' : 'is-draft'}`}>
                            <div className="place-cover">
                              {cover ? (
                                <img src={cover} alt={p.name_ar} loading="lazy" />
                              ) : (
                                <div className="place-cover-placeholder">بدون صورة غلاف</div>
                              )}
                              <div className="place-cover-scrim" />
                              <div className="place-cover-badges">
                                <span className="cover-pill">{categoryNameById[p.category_id] || 'معلم'}</span>
                                {surfaceText && <span className="cover-pill surface-tag">{surfaceText}</span>}
                              </div>
                            </div>

                            <div className="place-card-body">
                              <div>
                                <h3 className="place-card-title">{p.name_ar}</h3>
                                <p className="place-card-summary">{p.summary_ar}</p>
                              </div>

                              {canEdit && (
                                <div className="place-toggles">
                                  <button
                                    type="button"
                                    className={`toggle-chip ${p.is_published ? 'on-live' : ''}`}
                                    disabled={togglingPlaceId === `${p.id}-is_published`}
                                    onClick={() => handleQuickTogglePlace(p, 'is_published')}
                                  >
                                    {p.is_published ? <IconEye size={15} /> : <IconEyeOff size={15} />}
                                    <span>{p.is_published ? 'منشور' : 'مخفي'}</span>
                                  </button>
                                  <button
                                    type="button"
                                    className={`toggle-chip ${p.is_featured ? 'on-star' : ''}`}
                                    disabled={togglingPlaceId === `${p.id}-is_featured`}
                                    onClick={() => handleQuickTogglePlace(p, 'is_featured')}
                                  >
                                    <IconStar size={15} />
                                    <span>{p.is_featured ? 'أبرز الوجهات' : 'تمييز'}</span>
                                  </button>
                                </div>
                              )}

                              <div className="place-card-footer">
                                {canEdit && (
                                  <label className="btn btn-outline btn-sm upload-inline-label">
                                    <IconCamera size={15} />
                                    <span>{quickUploadId === p.id ? '...' : 'صورة'}</span>
                                    <input
                                      type="file"
                                      accept="image/jpeg,image/png,image/webp,image/gif"
                                      style={{ display: 'none' }}
                                      onChange={(e) => {
                                        handleQuickRowCoverUpload(p.id, e.target.files?.[0]);
                                        e.currentTarget.value = '';
                                      }}
                                    />
                                  </label>
                                )}
                                {canEdit && (
                                  <button type="button" className="btn btn-outline btn-sm" style={{ flex: 1 }} onClick={() => openEditPlace(p)}>
                                    {t.edit}
                                  </button>
                                )}
                                {isSuper && (
                                  <button type="button" className="btn btn-danger btn-sm" onClick={() => handleDeletePlace(p.id)}>
                                    {t.delete}
                                  </button>
                                )}
                              </div>
                            </div>
                          </article>
                        );
                      })}
                    </div>
                  )}
                </>
              )}

              {placesSub === 'map' && (
                <AdminMapManager
                  places={places}
                  lang={lang}
                  canEdit={canEdit}
                  onAddAtLocation={(lat, lng) => openCreatePlace(lat, lng)}
                  onSaveMovedPin={handleSaveMovedPin}
                  onSelectEdit={openEditPlace}
                />
              )}

              {placesSub === 'directory' && (
                <DirectoryTab
                  canEdit={canEdit}
                  items={directoryItems}
                  onReload={() => loadAllData(user)}
                  onNotify={(msg, isErr) => showToast(isErr ? 'err' : 'ok', msg)}
                />
              )}

              {placesSub === 'itineraries' && (
                <ItinerariesTab
                  canEdit={canEdit}
                  items={itineraries}
                  places={places}
                  onReload={() => loadAllData(user)}
                  onNotify={(msg, isErr) => showToast(isErr ? 'err' : 'ok', msg)}
                />
              )}
            </div>
          )}

          {/* ==================== 3. MEDIA & NEWS HUB ==================== */}
          {hub === 'media_hub' && (
            <div className="section-stack">
              <div className="hub-subtabs" role="tablist" aria-label="أقسام الواجهة والأخبار">
                <button type="button" className={`subtab-pill ${mediaSub === 'hero_moods' ? 'active' : ''}`} onClick={() => setMediaSub('hero_moods')}>
                  صور الواجهة ({heroMoodImages.length})
                </button>
                <button type="button" className={`subtab-pill ${mediaSub === 'announcements' ? 'active' : ''}`} onClick={() => setMediaSub('announcements')}>
                  إعلانات البلدية ({announcements.length})
                </button>
                <button type="button" className={`subtab-pill ${mediaSub === 'notices' ? 'active' : ''}`} onClick={() => setMediaSub('notices')}>
                  التنويهات ({events.length})
                </button>
                <button type="button" className={`subtab-pill ${mediaSub === 'onboarding' ? 'active' : ''}`} onClick={() => setMediaSub('onboarding')}>
                  شاشة الترحيب ({onboardingSlides.length})
                </button>
              </div>

              {mediaSub === 'hero_moods' && (
                <HeroMoodsTab
                  canEdit={canEdit}
                  items={heroMoodImages}
                  onReload={() => loadAllData(user)}
                  onNotify={(msg, isErr) => showToast(isErr ? 'err' : 'ok', msg)}
                />
              )}

              {mediaSub === 'announcements' && (
                <AnnouncementsTab
                  canEdit={canEdit}
                  items={announcements}
                  onReload={() => loadAllData(user)}
                  onNotify={(msg, isErr) => showToast(isErr ? 'err' : 'ok', msg)}
                />
              )}

              {mediaSub === 'notices' && (
                <div className="section-stack">
                  <div className="toolbar">
                    <span className="muted" style={{ fontSize: '0.88rem' }}>التنويهات والرسائل العاجلة التي تظهر في التطبيق</span>
                    {canEdit && (
                      <button
                        type="button"
                        className="btn btn-primary"
                        onClick={() => {
                          setEditingEventId(null);
                          setEventForm({ title_ar: '', title_fr: '', body_ar: '', body_fr: '', event_type: 'notice', starts_at: '', ends_at: '' });
                          setEventModalOpen(true);
                        }}
                      >
                        <IconPlus size={17} />
                        <span>{t.addEvent}</span>
                      </button>
                    )}
                  </div>

                  {events.length === 0 ? (
                    <div className="panel empty-state"><p>{t.noData}</p></div>
                  ) : (
                    <div className="feed-grid">
                      {events.map((ev) => {
                        const todayIso = new Date().toISOString().slice(0, 10);
                        const expired = Boolean(ev.ends_at && ev.ends_at.slice(0, 10) < todayIso);
                        const badgeClass =
                          ev.event_type === 'urgent' ? 'badge-danger' :
                          ev.event_type === 'alert' ? 'badge-caution' :
                          ev.event_type === 'note' ? 'badge-pine' : 'badge-teal';
                        return (
                          <article key={ev.id} className="feed-card">
                            <div className="feed-card-head">
                              <div>
                                <h3 className="feed-card-title">{ev.title_ar || 'بدون عنوان'}</h3>
                                <div className="feed-card-meta">
                                  <span className={`badge ${badgeClass}`}>{t[`evt_${ev.event_type}`] || ev.event_type}</span>
                                  <span className={`badge ${expired ? 'badge-neutral' : 'badge-pine'}`}>
                                    {expired ? 'منتهي' : 'سارٍ الآن'}
                                  </span>
                                  {ev.ends_at && <span className="ltr">حتى {ev.ends_at}</span>}
                                </div>
                              </div>
                            </div>
                            {ev.body_ar && <p className="feed-card-body">{ev.body_ar}</p>}
                            {canEdit && (
                              <div className="row-actions" style={{ marginTop: 'auto' }}>
                                <button
                                  type="button"
                                  className="btn btn-outline btn-sm"
                                  onClick={() => {
                                    setEditingEventId(ev.id);
                                    setEventForm({
                                      title_ar: ev.title_ar || '',
                                      title_fr: ev.title_fr || '',
                                      body_ar: ev.body_ar || '',
                                      body_fr: ev.body_fr || '',
                                      event_type: ev.event_type,
                                      starts_at: ev.starts_at || '',
                                      ends_at: ev.ends_at || '',
                                    });
                                    setEventModalOpen(true);
                                  }}
                                >
                                  {t.edit}
                                </button>
                                {isSuper && (
                                  <button
                                    type="button"
                                    className="btn btn-danger btn-sm"
                                    onClick={async () => {
                                      if (!window.confirm('هل تريد حذف هذا التنويه؟')) return;
                                      try {
                                        await apiRequest(`/admin/events/${ev.id}`, { method: 'DELETE' });
                                        await loadAllData(user);
                                        showToast('ok', t.savedOk);
                                      } catch (err) {
                                        showToast('err', err instanceof Error ? err.message : t.errorGeneric);
                                      }
                                    }}
                                  >
                                    {t.delete}
                                  </button>
                                )}
                              </div>
                            )}
                          </article>
                        );
                      })}
                    </div>
                  )}
                </div>
              )}

              {mediaSub === 'onboarding' && (
                <OnboardingTab
                  canEdit={canEdit}
                  items={onboardingSlides}
                  onReload={() => loadAllData(user)}
                  onNotify={(msg, isErr) => showToast(isErr ? 'err' : 'ok', msg)}
                />
              )}
            </div>
          )}

          {/* ==================== 4. MUNICIPALITY & HERITAGE HUB ==================== */}
          {hub === 'muni_hub' && (
            <div className="section-stack">
              <div className="hub-subtabs" role="tablist" aria-label="أقسام البلدية والتراث">
                <button type="button" className={`subtab-pill ${muniSub === 'municipality' ? 'active' : ''}`} onClick={() => setMuniSub('municipality')}>
                  معلومات البلدية
                </button>
                <button type="button" className={`subtab-pill ${muniSub === 'mayors' ? 'active' : ''}`} onClick={() => setMuniSub('mayors')}>
                  رؤساء البلدية ({mayors.length})
                </button>
                <button type="button" className={`subtab-pill ${muniSub === 'history' ? 'active' : ''}`} onClick={() => setMuniSub('history')}>
                  التاريخ والأرشيف
                </button>
                <button type="button" className={`subtab-pill ${muniSub === 'then_now' ? 'active' : ''}`} onClick={() => setMuniSub('then_now')}>
                  بين الأمس واليوم ({thenAndNow.length})
                </button>
              </div>

              {muniSub === 'municipality' && (
                <MunicipalityTab
                  lang={lang}
                  canEdit={canEdit}
                  isSuper={isSuper}
                  profile={muniProfile}
                  onReload={() => loadAllData(user)}
                  onNotify={(msg, isErr) => showToast(isErr ? 'err' : 'ok', msg)}
                />
              )}

              {muniSub === 'mayors' && (
                <MayorsTab
                  lang={lang}
                  canEdit={canEdit}
                  isSuper={isSuper}
                  mayors={mayors}
                  onReload={() => loadAllData(user)}
                  onNotify={(msg, isErr) => showToast(isErr ? 'err' : 'ok', msg)}
                />
              )}

              {muniSub === 'history' && (
                <HistoryArchiveTab
                  lang={lang}
                  canEdit={canEdit}
                  isSuper={isSuper}
                  history={historyEntries}
                  archivePhotos={archivePhotos}
                  onReload={() => loadAllData(user)}
                  onNotify={(msg, isErr) => showToast(isErr ? 'err' : 'ok', msg)}
                />
              )}

              {muniSub === 'then_now' && (
                <ThenAndNowTab
                  lang={lang}
                  canEdit={canEdit}
                  isSuper={isSuper}
                  items={thenAndNow}
                  places={places}
                  onReload={() => loadAllData(user)}
                  onNotify={(msg, isErr) => showToast(isErr ? 'err' : 'ok', msg)}
                />
              )}
            </div>
          )}

          {/* ==================== 5. COMMUNITY & ADMIN HUB ==================== */}
          {hub === 'community_hub' && (
            <div className="section-stack">
              <div className="hub-subtabs" role="tablist" aria-label="أقسام المجتمع والإدارة">
                <button type="button" className={`subtab-pill ${communitySub === 'reports' ? 'active' : ''}`} onClick={() => setCommunitySub('reports')}>
                  <span>البلاغات</span>
                  {openReportsList.length > 0 && <span className="subtab-badge">{openReportsList.length}</span>}
                </button>
                <button type="button" className={`subtab-pill ${communitySub === 'reviews' ? 'active' : ''}`} onClick={() => setCommunitySub('reviews')}>
                  <span>التقييمات</span>
                  {pendingReviewsList.length > 0 && <span className="subtab-badge">{pendingReviewsList.length}</span>}
                </button>
                <button type="button" className={`subtab-pill ${communitySub === 'emergency' ? 'active' : ''}`} onClick={() => setCommunitySub('emergency')}>
                  الطوارئ ({emergency.length})
                </button>
                {isSuper && (
                  <button type="button" className={`subtab-pill ${communitySub === 'users' ? 'active' : ''}`} onClick={() => setCommunitySub('users')}>
                    فريق الإدارة ({users.length})
                  </button>
                )}
                {isSuper && (
                  <button type="button" className={`subtab-pill ${communitySub === 'audit' ? 'active' : ''}`} onClick={() => setCommunitySub('audit')}>
                    السجل
                  </button>
                )}
              </div>

              {communitySub === 'reports' && (
                reports.length === 0 ? (
                  <div className="panel empty-state">
                    <IconFlag size={24} />
                    <p>{t.noData}</p>
                  </div>
                ) : (
                  <div className="feed-grid">
                    {reports.map((rep) => (
                      <article key={rep.id} className="feed-card">
                        <div className="feed-card-head">
                          <div>
                            <h3 className="feed-card-title">{rep.title}</h3>
                            <div className="feed-card-meta">
                              <span className="badge badge-teal">{t[`rep_${rep.report_type}`] || rep.report_type}</span>
                              {rep.place_name_ar && <span>المعلم: {rep.place_name_ar}</span>}
                              <span className="ltr">{new Date(rep.created_at).toLocaleDateString('ar-DZ')}</span>
                            </div>
                          </div>
                          <span className={`badge ${rep.status === 'resolved' ? 'badge-pine' : rep.status === 'rejected' ? 'badge-danger' : 'badge-caution'}`}>
                            {t[rep.status]}
                          </span>
                        </div>
                        {rep.details && <p className="feed-card-body">{rep.details}</p>}
                        {rep.reporter_contact && (
                          <div className="feed-card-meta">
                            <span>التواصل:</span>
                            <span className="ltr">{rep.reporter_contact}</span>
                          </div>
                        )}
                        <div className="row-actions" style={{ marginTop: 'auto' }}>
                          {rep.status !== 'in_review' && (
                            <button type="button" className="btn btn-outline btn-sm" onClick={() => handleReportStatus(rep.id, 'in_review')}>
                              {t.in_review}
                            </button>
                          )}
                          {rep.status !== 'resolved' && (
                            <button type="button" className="btn btn-success btn-sm" onClick={() => handleReportStatus(rep.id, 'resolved')}>
                              {t.resolved}
                            </button>
                          )}
                          {rep.status !== 'rejected' && (
                            <button type="button" className="btn btn-danger btn-sm" onClick={() => handleReportStatus(rep.id, 'rejected')}>
                              {t.reject}
                            </button>
                          )}
                        </div>
                      </article>
                    ))}
                  </div>
                )
              )}

              {communitySub === 'reviews' && (
                reviews.length === 0 ? (
                  <div className="panel empty-state"><p>{t.noData}</p></div>
                ) : (
                  <div className="feed-grid">
                    {reviews.map((r) => (
                      <article key={r.id} className="feed-card">
                        <div className="feed-card-head">
                          <div>
                            <h3 className="feed-card-title">{r.author_name}</h3>
                            <div className="feed-card-meta">
                              <span>{r.place_name_ar}</span>
                              <span className="feed-stars">{'★'.repeat(r.rating)}</span>
                              <span className="ltr">{new Date(r.created_at).toLocaleDateString('ar-DZ')}</span>
                            </div>
                          </div>
                          <span className={`badge ${r.status === 'approved' ? 'badge-pine' : r.status === 'rejected' ? 'badge-danger' : 'badge-caution'}`}>
                            {t[r.status]}
                          </span>
                        </div>
                        {r.comment && <p className="feed-card-body">{r.comment}</p>}
                        <div className="row-actions" style={{ marginTop: 'auto' }}>
                          {r.status !== 'approved' && (
                            <button type="button" className="btn btn-success btn-sm" onClick={() => handleModerateReview(r.id, 'approved')}>
                              {t.approve}
                            </button>
                          )}
                          {r.status !== 'rejected' && (
                            <button type="button" className="btn btn-danger btn-sm" onClick={() => handleModerateReview(r.id, 'rejected')}>
                              {t.reject}
                            </button>
                          )}
                        </div>
                      </article>
                    ))}
                  </div>
                )
              )}

              {communitySub === 'emergency' && (
                <div className="section-stack">
                  <div className="toolbar">
                    <span className="muted" style={{ fontSize: '0.88rem' }}>أرقام الطوارئ والنجدة في التطبيق</span>
                    {canEdit && (
                      <button type="button" className="btn btn-primary" onClick={() => setEmgModalOpen(true)}>
                        <IconPlus size={17} />
                        <span>{t.addEmergency}</span>
                      </button>
                    )}
                  </div>
                  <div className="table-wrapper">
                    <table className="data-table">
                      <thead>
                        <tr>
                          <th>{t.colName}</th>
                          <th>{t.fieldNumber}</th>
                          <th>{t.colCategory}</th>
                          <th>{t.fieldPriority}</th>
                        </tr>
                      </thead>
                      <tbody>
                        {emergency.map((em) => (
                          <tr key={em.id}>
                            <th>{em.label_ar}</th>
                            <td><strong className="ltr">{em.number}</strong></td>
                            <td>{t[`emg_${em.category}`] || em.category}</td>
                            <td>{em.priority}</td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                </div>
              )}

              {communitySub === 'users' && isSuper && (
                <div className="section-stack">
                  <div className="toolbar">
                    <span className="muted" style={{ fontSize: '0.88rem' }}>حسابات المشرفين والمحررين</span>
                    <button type="button" className="btn btn-primary" onClick={() => setUserModalOpen(true)}>
                      <IconPlus size={17} />
                      <span>{t.addUser}</span>
                    </button>
                  </div>
                  <div className="table-wrapper">
                    <table className="data-table">
                      <thead>
                        <tr>
                          <th>{t.fieldFullName}</th>
                          <th>{t.email}</th>
                          <th>{t.fieldRole}</th>
                          <th>{t.colActive}</th>
                        </tr>
                      </thead>
                      <tbody>
                        {users.map((u) => (
                          <tr key={u.id}>
                            <th>{u.full_name}</th>
                            <td><span className="ltr">{u.email}</span></td>
                            <td>
                              <span className="badge badge-teal">
                                {u.role === 'super_admin' ? t.roleSuperAdmin : u.role === 'editor' ? t.roleEditor : t.roleModerator}
                              </span>
                            </td>
                            <td>{u.is_active ? t.active : t.inactive}</td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                </div>
              )}

              {communitySub === 'audit' && isSuper && (
                <div className="table-wrapper">
                  <table className="data-table">
                    <thead>
                      <tr>
                        <th>{t.colAction}</th>
                        <th>{t.colActor}</th>
                        <th>{t.colEntity}</th>
                        <th>{t.colTime}</th>
                      </tr>
                    </thead>
                    <tbody>
                      {auditLogs.map((a) => (
                        <tr key={a.id}>
                          <th><span className="ltr">{a.action}</span></th>
                          <td><span className="ltr">{a.actor_email}</span></td>
                          <td><span className="ltr">{a.entity_type}</span></td>
                          <td><span className="ltr">{new Date(a.created_at).toLocaleString('ar-DZ')}</span></td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </div>
          )}
        </main>
      </div>

      {/* Floating 5-Hub Mobile Bottom Dock */}
      <nav className="mobile-dock" aria-label="التنقل السريع">
        {navItems.map((item) => (
          <button
            key={item.id}
            type="button"
            className={`dock-btn ${hub === item.id ? 'active' : ''}`}
            onClick={() => setHub(item.id)}
          >
            {Boolean(item.badge && item.badge > 0) && <span className="dock-dot" aria-hidden="true" />}
            {item.icon}
            <span>{item.label}</span>
          </button>
        ))}
      </nav>

      {/* Global Instant Search Overlay */}
      {globalSearchOpen && (
        <div
          className="search-overlay"
          role="dialog"
          aria-modal="true"
          aria-label="بحث شامل"
          onClick={(e) => {
            if (e.target === e.currentTarget) setGlobalSearchOpen(false);
          }}
        >
          <div className="search-sheet">
            <div className="search-sheet-head">
              <IconSearch size={19} />
              <input
                type="search"
                className="search-sheet-input"
                autoFocus
                placeholder="ابحث في المعالم، الخدمات، الإعلانات، التنويهات..."
                value={globalQuery}
                onChange={(e) => setGlobalQuery(e.target.value)}
              />
              <button
                type="button"
                className="btn-icon"
                aria-label="إغلاق"
                onClick={() => setGlobalSearchOpen(false)}
              >
                <IconX size={16} />
              </button>
            </div>

            <div className="search-sheet-results">
              {!globalQuery.trim() ? (
                <div className="muted" style={{ padding: '1.2rem', textAlign: 'center', fontSize: '0.86rem' }}>
                  اكتب اسم شاطئ، معلم، خدمة، أو إعلان للوصول إليه فوراً.
                </div>
              ) : globalResults.length === 0 ? (
                <div className="muted" style={{ padding: '1.2rem', textAlign: 'center', fontSize: '0.86rem' }}>
                  لا توجد نتائج مطابقة لـ «{globalQuery}».
                </div>
              ) : (
                globalResults.map((res) => (
                  <button key={res.key} type="button" className="search-result-btn" onClick={res.action}>
                    <div>
                      <div className="search-result-title">{res.title}</div>
                      <div className="search-result-sub">{res.subtitle}</div>
                    </div>
                    <span className="badge badge-teal">{res.badge}</span>
                  </button>
                ))
              )}
            </div>
          </div>
        </div>
      )}

      {/* Place Create/Edit Modal (Clean — Zero Verification Fields) */}
      <Modal
        open={placeModalOpen}
        titleId="place-modal-title"
        title={editingPlaceId ? t.editPlace : t.addPlace}
        onClose={() => setPlaceModalOpen(false)}
      >
        {modalError && <div className="toast err" style={{ marginBottom: '0.9rem' }}>{modalError}</div>}
        <form onSubmit={handleSavePlace} className="form-grid">
          <div className="form-field full">
            <label>صورة الغلاف</label>
            <div className="cover-upload-box">
              {resolveMediaUrl(placeForm.image_url) ? (
                <img src={resolveMediaUrl(placeForm.image_url)} alt="" className="cover-preview-img" />
              ) : (
                <div
                  className="cover-preview-img"
                  style={{ display: 'grid', placeItems: 'center', fontSize: '0.8rem', background: 'linear-gradient(135deg, #0a4d5c, #0e6f7f)', color: '#fff' }}
                >
                  بدون صورة
                </div>
              )}
              <div style={{ display: 'grid', gap: '0.45rem' }}>
                <label className="btn btn-primary btn-sm upload-inline-label" style={{ width: 'fit-content' }}>
                  {uploading ? t.uploading : 'تغيير الصورة'}
                  <input
                    type="file"
                    accept="image/jpeg,image/png,image/webp,image/gif"
                    style={{ display: 'none' }}
                    onChange={(e) => {
                      handleImagePick(e.target.files?.[0]);
                      e.currentTarget.value = '';
                    }}
                  />
                </label>
                {placeForm.image_url && (
                  <button
                    type="button"
                    className="btn btn-outline btn-sm"
                    style={{ width: 'fit-content' }}
                    onClick={() => setPlaceForm((prev) => ({ ...prev, image_url: '' }))}
                  >
                    إزالة الصورة
                  </button>
                )}
              </div>
            </div>
          </div>

          <div className="form-field full">
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: '0.5rem', flexWrap: 'wrap' }}>
              <label>ألبوم الصور ({placeGallery.length})</label>
              <label className="btn btn-outline btn-sm upload-inline-label">
                {galleryUploading ? t.uploading : '+ إضافة صور'}
                <input
                  type="file"
                  accept="image/jpeg,image/png,image/webp,image/gif"
                  multiple
                  style={{ display: 'none' }}
                  onChange={(e) => {
                    handleGalleryUpload(e.target.files);
                    e.currentTarget.value = '';
                  }}
                />
              </label>
            </div>
            {placeGallery.length > 0 && (
              <div className="gallery-grid">
                {placeGallery.map((m) => (
                  <div key={m.id} className="gallery-item">
                    <img src={resolveMediaUrl(m.url)} alt="" />
                    <button type="button" className="gallery-del-btn" aria-label="حذف" onClick={() => handleGalleryDelete(m.id)}>×</button>
                    <button type="button" className="gallery-primary-btn" onClick={() => handleGallerySetPrimary(m)}>★ غلاف</button>
                  </div>
                ))}
              </div>
            )}
          </div>

          <div className="form-field">
            <label>{t.fieldNameAr}</label>
            <input required value={placeForm.name_ar} onChange={(e) => setPlaceForm({ ...placeForm, name_ar: e.target.value })} />
          </div>

          <div className="form-field">
            <label>{t.colCategory}</label>
            <select value={placeForm.category_id} onChange={(e) => setPlaceForm({ ...placeForm, category_id: e.target.value })}>
              {categories.map((c) => <option key={c.id} value={c.id}>{c.name_ar}</option>)}
            </select>
          </div>

          <div className="form-field full">
            <label>{t.fieldSummaryAr}</label>
            <input required value={placeForm.summary_ar} onChange={(e) => setPlaceForm({ ...placeForm, summary_ar: e.target.value })} />
          </div>

          <div className="form-field full">
            <label>{t.fieldDescAr}</label>
            <textarea required minLength={10} value={placeForm.description_ar} onChange={(e) => setPlaceForm({ ...placeForm, description_ar: e.target.value })} />
          </div>

          <div className="form-field full">
            <label>نصائح للزوار (اختياري)</label>
            <textarea value={placeForm.tips_ar} placeholder="أدخل نصائح الزيارة أو اتركه فارغاً" onChange={(e) => setPlaceForm({ ...placeForm, tips_ar: e.target.value })} />
          </div>

          {placeModalOpen && (
            <div className="form-field full">
              <label>الموقع على الخريطة</label>
              <PlaceLocationPicker
                latitude={placeForm.latitude ? Number(placeForm.latitude) : 37.06504}
                longitude={placeForm.longitude ? Number(placeForm.longitude) : 7.37998}
                lang={lang}
                onChange={(lat, lng) => setPlaceForm((prev) => ({ ...prev, latitude: String(lat), longitude: String(lng) }))}
              />
            </div>
          )}

          <div className="form-field">
            <label>{t.fieldLat}</label>
            <input className="ltr" type="number" step="0.00001" value={placeForm.latitude} onChange={(e) => setPlaceForm({ ...placeForm, latitude: e.target.value })} />
          </div>
          <div className="form-field">
            <label>{t.fieldLng}</label>
            <input className="ltr" type="number" step="0.00001" value={placeForm.longitude} onChange={(e) => setPlaceForm({ ...placeForm, longitude: e.target.value })} />
          </div>

          {placeForm.category_id === 'cat-beaches' && (
            <div className="form-field">
              <label>طبيعة الشاطئ</label>
              <select value={beachSurface} onChange={(e) => setBeachSurface(e.target.value as BeachSurface)}>
                <option value="">غير محدد</option>
                <option value="sandy">شاطئ رملي</option>
                <option value="rocky">شاطئ صخري</option>
                <option value="pebble">شاطئ حصوي ومختلط</option>
              </select>
            </div>
          )}

          <div className="form-field">
            <label>{t.colSwim}</label>
            <select value={placeForm.swimming_status} onChange={(e) => setPlaceForm({ ...placeForm, swimming_status: e.target.value as 'allowed' | 'caution' | 'prohibited' | 'not_applicable' })}>
              <option value="allowed">{t.allowed}</option>
              <option value="caution">{t.caution}</option>
              <option value="prohibited">{t.prohibited}</option>
              <option value="not_applicable">{t.not_applicable}</option>
            </select>
          </div>

          <div className="form-field">
            <label>{t.fieldDifficulty}</label>
            <select value={placeForm.access_difficulty} onChange={(e) => setPlaceForm({ ...placeForm, access_difficulty: e.target.value as 'easy' | 'moderate' | 'rugged' })}>
              <option value="easy">{t.easy}</option>
              <option value="moderate">{t.moderate}</option>
              <option value="rugged">{t.rugged}</option>
            </select>
          </div>

          <div className="checkbox-row">
            <label>
              <input
                type="checkbox"
                checked={placeForm.is_featured}
                onChange={(e) => {
                  const want = e.target.checked;
                  const currentFeatured = places.filter((p) => p.is_featured && p.id !== editingPlaceId).length;
                  if (want && currentFeatured >= 5) {
                    showToast('err', 'الحد الأقصى لقسم «أبرز الوجهات» هو 5 معالم. ألغِ تمييز معلم آخر أولاً.');
                    return;
                  }
                  setPlaceForm({ ...placeForm, is_featured: want });
                }}
              />
              <span>{t.fieldFeatured} (الحد الأقصى 5)</span>
            </label>
            <label>
              <input type="checkbox" checked={placeForm.is_published} onChange={(e) => setPlaceForm({ ...placeForm, is_published: e.target.checked })} />
              <span>{t.fieldPublished}</span>
            </label>
          </div>

          <div className="form-footer full">
            <button type="button" className="btn btn-outline" onClick={() => setPlaceModalOpen(false)}>{t.cancel}</button>
            <button type="submit" className="btn btn-primary">{t.save}</button>
          </div>
        </form>
      </Modal>

      {/* Notice / Event Modal */}
      <Modal open={eventModalOpen} titleId="evt-modal-title" title={editingEventId ? 'تعديل التنويه' : t.addEvent} onClose={() => setEventModalOpen(false)}>
        <form onSubmit={handleSaveEvent} className="form-grid">
          <div className="form-field full">
            <label>عنوان التنويه</label>
            <input placeholder="مثال: تنبيه بخصوص انقطاع المياه غداً" value={eventForm.title_ar} onChange={(e) => setEventForm({ ...eventForm, title_ar: e.target.value })} />
          </div>
          <div className="form-field full">
            <label>التفاصيل (اختياري)</label>
            <textarea rows={4} placeholder="التفاصيل التي تظهر للمستخدم..." value={eventForm.body_ar} onChange={(e) => setEventForm({ ...eventForm, body_ar: e.target.value })} />
          </div>
          <div className="form-field full">
            <label>نوع التنويه</label>
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(110px, 1fr))', gap: 8 }}>
              {[
                { key: 'urgent', label: 'تحذير عاجل' },
                { key: 'alert', label: 'تنبيه مهم' },
                { key: 'notice', label: 'تنويه' },
                { key: 'note', label: 'ملاحظة' },
                { key: 'event', label: 'فعالية' },
              ].map((opt) => (
                <button
                  key={opt.key}
                  type="button"
                  className={`btn btn-sm ${eventForm.event_type === opt.key ? 'btn-primary' : 'btn-outline'}`}
                  onClick={() => setEventForm({ ...eventForm, event_type: opt.key })}
                >
                  {opt.label}
                </button>
              ))}
            </div>
          </div>
          <div className="form-field full">
            <label>يُعرض حتى تاريخ (اختياري)</label>
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'center' }}>
              <input className="ltr" type="date" style={{ flex: '1 1 160px' }} value={eventForm.ends_at} onChange={(e) => setEventForm({ ...eventForm, ends_at: e.target.value })} />
              {[
                { label: '24 ساعة', days: 1 },
                { label: '3 أيام', days: 3 },
                { label: 'أسبوع', days: 7 },
              ].map((preset) => (
                <button
                  key={preset.days}
                  type="button"
                  className="btn btn-sm btn-outline"
                  onClick={() => {
                    const dt = new Date(Date.now() + preset.days * 86400000);
                    setEventForm({ ...eventForm, ends_at: dt.toISOString().slice(0, 10) });
                  }}
                >
                  {preset.label}
                </button>
              ))}
              {eventForm.ends_at && (
                <button type="button" className="btn btn-sm btn-outline" onClick={() => setEventForm({ ...eventForm, ends_at: '' })}>
                  بدون انتهاء
                </button>
              )}
            </div>
          </div>
          <div className="form-footer full">
            <button type="button" className="btn btn-outline" onClick={() => setEventModalOpen(false)}>{t.cancel}</button>
            <button type="submit" className="btn btn-primary">{t.save}</button>
          </div>
        </form>
      </Modal>

      {/* Emergency Modal */}
      <Modal open={emgModalOpen} titleId="emg-modal-title" title={t.addEmergency} onClose={() => setEmgModalOpen(false)}>
        <form onSubmit={handleCreateEmergency} className="form-grid">
          <div className="form-field full">
            <label>{t.fieldNameAr}</label>
            <input required value={emgForm.label_ar} onChange={(e) => setEmgForm({ ...emgForm, label_ar: e.target.value })} />
          </div>
          <div className="form-field">
            <label>{t.fieldNumber}</label>
            <input className="ltr" required value={emgForm.number} onChange={(e) => setEmgForm({ ...emgForm, number: e.target.value })} />
          </div>
          <div className="form-field">
            <label>{t.colCategory}</label>
            <select value={emgForm.category} onChange={(e) => setEmgForm({ ...emgForm, category: e.target.value })}>
              <option value="municipality">{t.emg_municipality}</option>
              <option value="civil_protection">{t.emg_civil_protection}</option>
              <option value="police">{t.emg_police}</option>
              <option value="gendarmerie">{t.emg_gendarmerie}</option>
              <option value="medical">{t.emg_medical}</option>
              <option value="maritime">{t.emg_maritime}</option>
            </select>
          </div>
          <div className="form-footer full">
            <button type="button" className="btn btn-outline" onClick={() => setEmgModalOpen(false)}>{t.cancel}</button>
            <button type="submit" className="btn btn-primary">{t.save}</button>
          </div>
        </form>
      </Modal>

      {/* User Modal */}
      <Modal open={userModalOpen} titleId="user-modal-title" title={t.addUser} onClose={() => setUserModalOpen(false)}>
        <form onSubmit={handleCreateUser} className="form-grid">
          <div className="form-field">
            <label>{t.fieldFullName}</label>
            <input required value={userForm.full_name} onChange={(e) => setUserForm({ ...userForm, full_name: e.target.value })} />
          </div>
          <div className="form-field">
            <label>{t.email}</label>
            <input className="ltr" type="email" required value={userForm.email} onChange={(e) => setUserForm({ ...userForm, email: e.target.value })} />
          </div>
          <div className="form-field">
            <label>{t.password} (≥ 10)</label>
            <input className="ltr" type="password" minLength={10} required value={userForm.password} onChange={(e) => setUserForm({ ...userForm, password: e.target.value })} />
          </div>
          <div className="form-field">
            <label>{t.fieldRole}</label>
            <select value={userForm.role} onChange={(e) => setUserForm({ ...userForm, role: e.target.value })}>
              <option value="editor">{t.roleEditor}</option>
              <option value="moderator">{t.roleModerator}</option>
              <option value="super_admin">{t.roleSuperAdmin}</option>
            </select>
          </div>
          <div className="form-footer full">
            <button type="button" className="btn btn-outline" onClick={() => setUserModalOpen(false)}>{t.cancel}</button>
            <button type="submit" className="btn btn-primary">{t.save}</button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
