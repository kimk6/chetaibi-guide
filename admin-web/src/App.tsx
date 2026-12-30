import { useEffect, useRef, useState, useCallback, type FormEvent } from 'react';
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
import { BarChart } from './components/BarChart';
import { AdminMapManager, PlaceLocationPicker } from './components/AdminLeafletMap';
import { HistoryArchiveTab, MayorsTab, MunicipalityTab, ThenAndNowTab } from './components/MunicipalityHeritageTabs';
import { AnnouncementsTab } from './components/AnnouncementsTab';
import { DirectoryTab } from './components/DirectoryTab';
import { ItinerariesTab } from './components/ItinerariesTab';
import { OnboardingTab } from './components/OnboardingTab';
import { HeroMoodsTab } from './components/HeroMoodsTab';

type Tab = 'dashboard' | 'hero_moods' | 'onboarding' | 'announcements' | 'directory' | 'map' | 'places' | 'municipality' | 'mayors' | 'history' | 'then_now' | 'itineraries' | 'emergency' | 'reviews' | 'reports' | 'users' | 'audit';
type BeachSurface = '' | 'sandy' | 'rocky' | 'pebble';

function NavIcon({ name }: { name: Tab | 'menu' }) {
  const props = { width: 18, height: 18, viewBox: '0 0 24 24', fill: 'none', stroke: 'currentColor', strokeWidth: 2, strokeLinecap: 'round' as const, strokeLinejoin: 'round' as const, 'aria-hidden': true };
  switch (name) {
    case 'dashboard': return <svg {...props}><rect x="3" y="3" width="7" height="7" rx="1" /><rect x="14" y="3" width="7" height="7" rx="1" /><rect x="14" y="14" width="7" height="7" rx="1" /><rect x="3" y="14" width="7" height="7" rx="1" /></svg>;
    case 'hero_moods': return <svg {...props}><path d="M12 2v2M12 20v2M4.93 4.93l1.41 1.41M17.66 17.66l1.41 1.41M2 12h2M20 12h2M6.34 17.66l-1.41 1.41M19.07 4.93l-1.41 1.41" /><circle cx="12" cy="12" r="4" /></svg>;
    case 'onboarding': return <svg {...props}><path d="m12 3 1.9 5.8a2 2 0 0 0 1.3 1.3L21 12l-5.8 1.9a2 2 0 0 0-1.3 1.3L12 21l-1.9-5.8a2 2 0 0 0-1.3-1.3L3 12l5.8-1.9a2 2 0 0 0 1.3-1.3Z" /></svg>;
    case 'announcements': return <svg {...props}><path d="m3 11 18-5v12L3 14v-3Z" /><path d="M11.6 16.8a3 3 0 1 1-5.8-1.6" /></svg>;
    case 'map': return <svg {...props}><polygon points="3 6 9 3 15 6 21 3 21 18 15 21 9 18 3 21" /><line x1="9" y1="3" x2="9" y2="18" /><line x1="15" y1="6" x2="15" y2="21" /></svg>;
    case 'places': return <svg {...props}><path d="M20 10c0 6-8 12-8 12s-8-6-8-12a8 8 0 0 1 16 0Z" /><circle cx="12" cy="10" r="3" /></svg>;
    case 'directory': return <svg {...props}><path d="M4 19.5v-15A2.5 2.5 0 0 1 6.5 2H20v20H6.5a2.5 2.5 0 0 1 0-5H20" /></svg>;
    case 'itineraries': return <svg {...props}><circle cx="12" cy="12" r="10" /><polygon points="16.24 7.76 14.12 14.12 7.76 16.24 9.88 9.88 16.24 7.76" /></svg>;
    case 'municipality': return <svg {...props}><line x1="3" y1="22" x2="21" y2="22" /><line x1="6" y1="18" x2="6" y2="11" /><line x1="10" y1="18" x2="10" y2="11" /><line x1="14" y1="18" x2="14" y2="11" /><line x1="18" y1="18" x2="18" y2="11" /><polygon points="12 2 20 7 4 7" /></svg>;
    case 'mayors': return <svg {...props}><path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2" /><circle cx="12" cy="7" r="4" /></svg>;
    case 'history': return <svg {...props}><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8Z" /><polyline points="14 2 14 8 20 8" /><line x1="8" y1="13" x2="16" y2="13" /><line x1="8" y1="17" x2="16" y2="17" /></svg>;
    case 'then_now': return <svg {...props}><circle cx="12" cy="12" r="10" /><polyline points="12 6 12 12 16 14" /></svg>;
    case 'emergency': return <svg {...props}><path d="m21.73 18-8-14a2 2 0 0 0-3.48 0l-8 14A2 2 0 0 0 4 21h16a2 2 0 0 0 1.73-3Z" /><line x1="12" y1="9" x2="12" y2="13" /><line x1="12" y1="17" x2="12.01" y2="17" /></svg>;
    case 'reviews': return <svg {...props}><polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2" /></svg>;
    case 'reports': return <svg {...props}><path d="M4 15s1-1 4-1 5 2 8 2 4-1 4-1V3s-1 1-4 1-5-2-8-2-4 1-4 1z" /><line x1="4" y1="22" x2="4" y2="15" /></svg>;
    case 'users': return <svg {...props}><path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2" /><circle cx="9" cy="7" r="4" /><path d="M22 21v-2a4 4 0 0 0-3-3.87" /><path d="M16 3.13a4 4 0 0 1 0 7.75" /></svg>;
    case 'audit': return <svg {...props}><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10Z" /></svg>;
    case 'menu': return <svg {...props}><line x1="3" y1="6" x2="21" y2="6" /><line x1="3" y1="12" x2="21" y2="12" /><line x1="3" y1="18" x2="21" y2="18" /></svg>;
  }
}


const VALID_TABS: readonly Tab[] = [
  'dashboard',
  'hero_moods',
  'onboarding',
  'announcements',
  'directory',
  'map',
  'places',
  'municipality',
  'mayors',
  'history',
  'then_now',
  'itineraries',
  'emergency',
  'reviews',
  'reports',
  'users',
  'audit',
];

function readTabFromHash(): Tab {
  if (typeof window === 'undefined') return 'dashboard';
  const raw = window.location.hash.replace(/^#\/?/, '').trim() as Tab;
  return VALID_TABS.includes(raw) ? raw : 'dashboard';
}

function detectBeachSurfaceFromText(text: string): BeachSurface {
  const s = (text || '').toLowerCase();
  if (!s) return '';
  if (s.includes('حصوي') || s.includes('حصى') || s.includes('مختلط') || s.includes('galet') || s.includes('pebble')) {
    return 'pebble';
  }
  if (s.includes('صخري') || s.includes('صخور') || s.includes('roche') || s.includes('rocky')) {
    return 'rocky';
  }
  if (s.includes('رملي') || s.includes('رمال') || s.includes('sable') || s.includes('sandy')) {
    return 'sandy';
  }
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
  byCategory: { id: string; name_ar: string; name_fr: string; count: number }[];
  byVerification: { status: string; count: number }[];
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

function emptyPlaceForm(lat = '37.06504', lng = '7.37998', coordsVerified = false) {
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
    coordinates_verified: coordsVerified,
    access_difficulty: 'easy' as 'easy' | 'moderate' | 'rugged',
    swimming_status: 'allowed' as 'allowed' | 'caution' | 'prohibited' | 'not_applicable',
    verification_status: (coordsVerified ? 'verified' : 'pending_field_check') as 'verified' | 'pending_field_check' | 'seasonal_update',
    source_note: '',
    phone: '',
    opening_hours: '',
    image_key: '',
    image_url: '',
    is_featured: false,
    is_published: true,
  };
}

export default function App() {
  const lang: Lang = 'ar';
  const t = TRANSLATIONS.ar;

  const [user, setUser] = useState<AdminUser | null>(null);
  const [authChecking, setAuthChecking] = useState(true);
  const [loginEmail, setLoginEmail] = useState('');
  const [loginPassword, setLoginPassword] = useState('');
  const [loginError, setLoginError] = useState('');
  const [loginBusy, setLoginBusy] = useState(false);

    const [tab, setTab] = useState<Tab>(() => readTabFromHash());
  const [placeCatFilter, setPlaceCatFilter] = useState('all');
  const [navSearch, setNavSearch] = useState('');
  const [refreshing, setRefreshing] = useState(false);
  const [beachSurface, setBeachSurface] = useState<BeachSurface>('');

  useEffect(() => {
    if (typeof window === 'undefined') return;
    if (window.location.hash !== `#${tab}`) {
      window.history.replaceState(null, '', `#${tab}`);
    }
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }, [tab]);

  useEffect(() => {
    if (typeof window === 'undefined') return;
    const onHashChange = () => {
      setTab(readTabFromHash());
    };
    window.addEventListener('hashchange', onHashChange);
    return () => window.removeEventListener('hashchange', onHashChange);
  }, []);
  const [drawerOpen, setDrawerOpen] = useState(false);
  const [toast, setToast] = useState<{ kind: 'ok' | 'err'; text: string } | null>(null);
  const [search, setSearch] = useState('');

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
const [annSubTab, setAnnSubTab] = useState<'announcements' | 'notices'>('announcements');
  const [editingEventId, setEditingEventId] = useState<string | null>(null);
  const [eventForm, setEventForm] = useState({ title_ar: '', title_fr: '', body_ar: '', body_fr: '', event_type: 'notice', starts_at: '', ends_at: '' });

  const [emgModalOpen, setEmgModalOpen] = useState(false);
  const [emgForm, setEmgForm] = useState({ label_ar: '', label_fr: '', number: '', category: 'municipality', priority: '10' });

  const [userModalOpen, setUserModalOpen] = useState(false);
  const [userForm, setUserForm] = useState({ email: '', full_name: '', password: '', role: 'editor' });

  useEffect(() => {
    document.documentElement.lang = 'ar';
    document.documentElement.dir = 'rtl';
  }, []);

  const toastTimerRef = useRef<number | null>(null);
  const showToast = useCallback((kind: 'ok' | 'err', text: string) => {
    if (toastTimerRef.current !== null) {
      window.clearTimeout(toastTimerRef.current);
    }
    setToast({ kind, text });
    toastTimerRef.current = window.setTimeout(() => {
      setToast(null);
      toastTimerRef.current = null;
    }, 5000);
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
        apiRequest<{ items: HeroMoodImage[]; custom_subtitle_ar?: string }>('/admin/hero-moods').catch(() => ({ items: [], custom_subtitle_ar: '' })),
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
      setLoginError('انتهت صلاحية الجلسة أو تم تغيير الصلاحيات. يرجى تسجيل الدخول مجدداً.');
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
    setTab('dashboard');
  }

  function openCreatePlace(lat?: number, lng?: number) {
    setEditingPlaceId(null);
    setPlaceGallery([]);
    setModalError('');
    setBeachSurface('');
    setPlaceForm(
      lat != null && lng != null
        ? emptyPlaceForm(String(lat), String(lng), true)
        : emptyPlaceForm()
    );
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
      coordinates_verified: p.coordinates_verified,
      access_difficulty: p.access_difficulty,
      swimming_status: p.swimming_status,
      verification_status: p.verification_status,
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
      // If editing an existing place, save cover directly to DB immediately so photo is published in 1 click!
      if (editingPlaceId) {
        const res = await uploadPlaceCover(editingPlaceId, file);
        setPlaceForm((prev) => ({ ...prev, image_url: res.url }));
        await loadAllData(user);
        showToast('ok', lang === 'ar' ? 'تم نشر الصورة وتحديث نسخة المزامنة فوراً.' : 'Photo publiée et synchronisée.');
      } else {
        const res = await uploadImage(file);
        setPlaceForm((prev) => ({ ...prev, image_url: res.url }));
        showToast('ok', lang === 'ar' ? 'تم رفع الصورة. اضغط حفظ لنشر المعلم.' : 'Photo importée. Enregistrez pour publier.');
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
      showToast('ok', lang === 'ar' ? 'تم نشر صورة الشاطئ/المعلم بنجاح.' : 'Photo publiée avec succès.');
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
      showToast('ok', list.length > 1 ? `تمت إضافة ${list.length} صور إلى ألبوم المعلم.` : 'تمت إضافة الصورة إلى ألبوم المعلم.');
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
        showToast('ok', 'تم تعيين الصورة كصورة أساسية وحفظ الصورة السابقة داخل الألبوم.');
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
      showToast('ok', 'تم تحديث الصورة الأساسية للمعلم.');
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
      showToast('ok', lang === 'ar' ? 'تم تحديث وتأكيد الموقع على الخريطة والمزامنة.' : 'Position mise à jour et synchronisée.');
    } catch (err) {
      showToast('err', err instanceof Error ? err.message : t.errorGeneric);
    }
  }

  async function handleModerateReview(id: string, status: 'approved' | 'rejected') {
    if (!user) return;
    try {
      await apiRequest(`/admin/reviews/${id}`, { method: 'PATCH', body: JSON.stringify({ status }) });
      await loadAllData(user);
      showToast('ok', t.savedOk);
    } catch (err) {
      showToast('err', err instanceof Error ? err.message : t.errorGeneric);
    }
  }

  async function handleReportStatus(id: string, status: 'in_review' | 'resolved' | 'rejected') {
    if (!user) return;
    try {
      await apiRequest(`/admin/reports/${id}`, { method: 'PATCH', body: JSON.stringify({ status, admin_note: '' }) });
      await loadAllData(user);
      showToast('ok', t.savedOk);
    } catch (err) {
      showToast('err', err instanceof Error ? err.message : t.errorGeneric);
    }
  }

  async function handleSaveEvent(e: FormEvent) {
    e.preventDefault();
    if (!user) return;
if (!eventForm.title_ar.trim() && !eventForm.body_ar.trim()) { showToast('err', 'أدخل عنواناً أو نصاً للتنويه على الأقل'); return; }
    try {
      const payload = {
        ...eventForm,
        title_ar: eventForm.title_ar.trim(), title_fr: eventForm.title_fr.trim() || eventForm.title_ar.trim(),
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

  if (authChecking) {
    return <div className="login-shell"><div className="card">جاري التحميل...</div></div>;
  }

  if (!user) {
    return (
      <div className="login-shell">
        <div className="login-card">
          <div className="login-hero">
            <div className="login-hero-overlay" />
            <div className="login-hero-content">
              <div className="brand-mark" aria-hidden="true">ش</div><h1 style={{ margin: 0, fontSize: '1.4rem' }}>{t.brandTitle}</h1>
              <p style={{ margin: '0.2rem 0 0', opacity: 0.92, fontSize: '0.88rem' }}>{t.brandSubtitle}</p>
            </div>
          </div>
          <div className="login-body">
            <div style={{ marginBlockEnd: '1rem' }}>
              <h2 style={{ margin: 0, fontSize: '1.12rem' }}>{t.loginTitle}</h2>
            </div>
            <p style={{ marginBlock: '0 1rem', color: 'var(--ink-muted)', fontSize: '0.88rem' }}>{t.loginSubtitle}</p>
            {loginError && <div className="toast err" style={{ marginBlockEnd: '0.9rem' }}>{loginError}</div>}
            <form onSubmit={handleLogin} style={{ display: 'grid', gap: '0.9rem' }}>
              <div className="form-field">
                <label htmlFor="login-email">{t.email}</label>
                <input id="login-email" className="ltr" type="email" required placeholder="admin@chetaibi.dz" value={loginEmail} onChange={(e) => setLoginEmail(e.target.value)} autoComplete="username" />
              </div>
              <div className="form-field">
                <label htmlFor="login-pass">{t.password}</label>
                <input id="login-pass" className="ltr" type="password" required value={loginPassword} onChange={(e) => setLoginPassword(e.target.value)} autoComplete="current-password" />
              </div>
              <button type="submit" className="btn btn-primary" disabled={loginBusy}>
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
  const navGroups = ['الواجهة والأخبار', 'الدليل والأماكن', 'البلدية والتراث', 'التفاعل والإدارة'];
  
  const navItems: { key: Tab; label: string; group: string; badge?: number; alertBadge?: boolean; superOnly?: boolean }[] = [
    { key: 'dashboard', label: t.navDashboard, group: 'الواجهة والأخبار' },
    { key: 'hero_moods', label: 'صور الواجهة الرئيسية', group: 'الواجهة والأخبار', badge: heroMoodImages.filter((h) => h.is_published).length },
    { key: 'announcements', label: 'الإعلانات والتنويهات', group: 'الواجهة والأخبار', badge: announcements.length + events.length },
    { key: 'onboarding', label: 'شاشة الترحيب', group: 'الواجهة والأخبار', badge: onboardingSlides.length },
    { key: 'places', label: t.navPlaces, group: 'الدليل والأماكن', badge: stats?.counts.pendingCheckPlaces || 0, alertBadge: true },
    { key: 'map', label: t.navMap, group: 'الدليل والأماكن' },
    { key: 'directory', label: 'دليل الخدمات', group: 'الدليل والأماكن', badge: directoryItems.length },
    { key: 'itineraries', label: t.navItineraries, group: 'الدليل والأماكن', badge: itineraries.length },
    { key: 'municipality', label: 'معلومات البلدية', group: 'البلدية والتراث' },
    { key: 'mayors', label: 'رؤساء البلدية', group: 'البلدية والتراث', badge: mayors.length },
    { key: 'history', label: 'التاريخ والأرشيف', group: 'البلدية والتراث' },
    { key: 'then_now', label: 'بين الأمس واليوم', group: 'البلدية والتراث', badge: thenAndNow.length },
    { key: 'reports', label: t.navReports, group: 'التفاعل والإدارة', badge: stats?.counts.openReports || 0, alertBadge: true },
    { key: 'reviews', label: t.navReviews, group: 'التفاعل والإدارة', badge: stats?.counts.pendingReviews || 0, alertBadge: true },
    { key: 'emergency', label: t.navEmergency, group: 'التفاعل والإدارة' },
    { key: 'users', label: t.navUsers, group: 'التفاعل والإدارة', superOnly: true },
    { key: 'audit', label: t.navAudit, group: 'التفاعل والإدارة', superOnly: true },
  ];

  const filteredPlaces = places.filter((p) => {
    if (placeCatFilter === 'featured' && !p.is_featured) return false;
    if (placeCatFilter === 'pending' && p.verification_status !== 'pending_field_check') return false;
    if (placeCatFilter !== 'all' && placeCatFilter !== 'featured' && placeCatFilter !== 'pending' && p.category_id !== placeCatFilter) return false;
    const q = search.trim().toLowerCase();
    if (!q) return true;
    return p.name_ar.toLowerCase().includes(q) || p.name_fr.toLowerCase().includes(q) || p.slug.toLowerCase().includes(q);
  });

  const catName = (id: string) => {
    const c = categories.find((x) => x.id === id);
    return c ? c.name_ar : id;
  };

  return (
    <div className="app-shell">
      <div className={`drawer-backdrop ${drawerOpen ? 'open' : ''}`} onClick={() => setDrawerOpen(false)} />
      <aside className={`sidebar ${drawerOpen ? 'open' : ''}`} aria-label="التنقل">
        <div className="brand-box">
          <div className="brand-mark" aria-hidden="true">ش</div>
          <div>
            <h2>{t.brandTitle}</h2>
            <span>{t.brandSubtitle}</span>
          </div>
        </div>

        <div className="sidebar-search">
          <input
            type="search"
            placeholder="بحث سريع في القائمة..."
            value={navSearch}
            onChange={(e) => setNavSearch(e.target.value)}
            aria-label="بحث في القائمة الجانبية"
          />
        </div>

        <nav aria-label={t.brandSubtitle}>
          {navGroups.map((group) => {
            const q = navSearch.trim().toLowerCase();
            const groupItems = navItems.filter(
              (n) =>
                n.group === group &&
                (!n.superOnly || isSuper) &&
                (!q || n.label.toLowerCase().includes(q) || n.key.toLowerCase().includes(q))
            );
            if (groupItems.length === 0) return null;
            return (
              <div key={group} className="nav-group">
                <div className="nav-group-title">{group}</div>
                <ul className="nav-list">
                  {groupItems.map((item) => (
                    <li key={item.key}>
                      <button
                        type="button"
                        className={`nav-btn ${tab === item.key ? 'active' : ''}`}
                        aria-current={tab === item.key ? 'page' : undefined}
                        onClick={() => { setTab(item.key); setDrawerOpen(false); }}
                      >
                        <span className="nav-icon"><NavIcon name={item.key} /></span>
                        <span>{item.label}</span>
                        {item.badge ? <span className={`nav-count ${item.alertBadge ? 'alert' : ''}`}>{item.badge}</span> : null}
                      </button>
                    </li>
                  ))}
                </ul>
              </div>
            );
          })}
        </nav>

        <div className="sidebar-footer">
          <div className="user-chip">
            <strong>{user.full_name}</strong>
            <span className="ltr">{user.email}</span>
            <div>
              {user.role === 'super_admin' ? t.roleSuperAdmin : user.role === 'editor' ? t.roleEditor : t.roleModerator}
            </div>
          </div>
          <button type="button" className="btn btn-outline btn-sm" onClick={handleLogout}>{t.logout}</button>
        </div>
      </aside>

      <div className="main-col">
        <header className="topbar">
          <div className="topbar-left">
            <button
              type="button"
              className="menu-toggle"
              aria-label={drawerOpen ? t.menuClose : t.menuOpen}
              aria-expanded={drawerOpen}
              onClick={() => setDrawerOpen(!drawerOpen)}
            >
              <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" aria-hidden="true">
                <line x1="4" y1="7" x2="20" y2="7" />
                <line x1="4" y1="12" x2="20" y2="12" />
                <line x1="4" y1="17" x2="20" y2="17" />
              </svg>
            </button>
            <h1 className="topbar-title">{navItems.find((n) => n.key === tab)?.label}</h1>
          </div>
          <div className="topbar-actions">
            <button
              type="button"
              className="btn btn-outline btn-sm topbar-refresh-btn"
              disabled={refreshing}
              onClick={() => {
                setRefreshing(true);
                void loadAllData(user)
                  .then(() => showToast('ok', 'تم تحديث البيانات'))
                  .finally(() => setRefreshing(false));
              }}
              aria-label={t.refresh}
            >
              <svg className={refreshing ? 'spin-icon' : undefined} width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
                <path d="M21 12a9 9 0 1 1-2.64-6.36L21 8" />
                <polyline points="21 3 21 8 16 8" />
              </svg>
              <span>{t.refresh}</span>
            </button>
          </div>
        </header>

        <main className="content">
          {toast && (
            <div className={`toast floating-toast ${toast.kind}`} role="status">
              <span>{toast.text}</span>
              <button
                type="button"
                className="toast-close"
                aria-label="إغلاق الإشعار"
                onClick={() => setToast(null)}
              >
                ×
              </button>
            </div>
          )}

          {tab === 'dashboard' && stats && (() => {
            const verifiedCount = stats.byVerification.find((v) => v.status === 'verified')?.count || 0;
            const totalForPct = Math.max(stats.counts.totalPlaces, 1);
            const verifiedPct = Math.round((verifiedCount / totalForPct) * 100);
            const kpiItems: { label: string; value: number; tone: string; target: Tab; icon: React.ReactNode }[] = [
              {
                label: t.kpiPlaces,
                value: stats.counts.totalPlaces,
                tone: 'teal',
                target: 'places',
                icon: <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.1" strokeLinecap="round" strokeLinejoin="round"><path d="M12 22s7-6.2 7-12a7 7 0 1 0-14 0c0 5.8 7 12 7 12Z" /><circle cx="12" cy="10" r="2.5" /></svg>,
              },
              {
                label: t.kpiPendingCheck,
                value: stats.counts.pendingCheckPlaces,
                tone: 'amber',
                target: 'places',
                icon: <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.1" strokeLinecap="round" strokeLinejoin="round"><circle cx="12" cy="12" r="9" /><line x1="12" y1="8" x2="12" y2="12" /><circle cx="12" cy="16" r="0.6" fill="currentColor" /></svg>,
              },
              {
                label: t.kpiReviews,
                value: stats.counts.pendingReviews,
                tone: 'coral',
                target: 'reviews',
                icon: <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.1" strokeLinecap="round" strokeLinejoin="round"><polygon points="12 2 15.1 8.3 22 9.3 17 14.1 18.2 21 12 17.7 5.8 21 7 14.1 2 9.3 8.9 8.3 12 2" /></svg>,
              },
              {
                label: t.kpiReports,
                value: stats.counts.openReports,
                tone: 'danger',
                target: 'reports',
                icon: <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.1" strokeLinecap="round" strokeLinejoin="round"><path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z" /></svg>,
              },
              {
                label: t.kpiItineraries,
                value: stats.counts.totalItineraries,
                tone: 'pine',
                target: 'itineraries',
                icon: <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.1" strokeLinecap="round" strokeLinejoin="round"><circle cx="6" cy="19" r="3" /><path d="M9 19h8.5a3.5 3.5 0 0 0 0-7h-11a3.5 3.5 0 0 1 0-7H15" /><circle cx="18" cy="5" r="3" /></svg>,
              },
              {
                label: 'صور الألبومات',
                value: stats.counts.totalMedia ?? 0,
                tone: 'teal',
                target: 'places',
                icon: <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.1" strokeLinecap="round" strokeLinejoin="round"><rect x="3" y="3" width="18" height="18" rx="3" /><circle cx="8.5" cy="8.5" r="1.5" /><path d="m21 15-5-5L5 21" /></svg>,
              },
            ];

            return (
              <div className="dash-stack">
                     <section className="dash-hero" aria-label="ملخص التطبيق">
                  <div className="dash-hero-copy">
                    <span className="dash-eyebrow">دليل شطايبي</span>
                    <h2>مرحباً، {user.full_name}</h2>
                    <p>إدارة محتوى التطبيق، صور الواجهة، الإعلانات البلدية، وبلاغات المواطنين.</p>
                  </div>
                  <div className="dash-hero-stats">
                    <div className="dash-mini-pill">
                      <strong>{stats.counts.publishedPlaces}</strong>
                      <span>معلم منشور</span>
                    </div>
                    <div className="dash-mini-pill">
                      <strong>{heroMoodImages.filter((h) => h.is_published).length}</strong>
                      <span>صور الواجهة</span>
                    </div>
                    <div className="dash-mini-pill">
                      <strong>{announcements.length + events.length}</strong>
                      <span>إعلان وتنويه</span>
                    </div>
                  </div>
                </section>

                     {(stats.counts.openReports > 0 || stats.counts.pendingReviews > 0 || stats.counts.pendingCheckPlaces > 0) && (
                  <section className="attention-strip" aria-label="يتطلب مراجعة">
                    <span className="attention-label">يتطلب انتباهك:</span>
                    {stats.counts.openReports > 0 && (
                      <button type="button" className="attention-chip" onClick={() => setTab('reports')}>
                        {stats.counts.openReports} بلاغ مفتوح
                      </button>
                    )}
                    {stats.counts.pendingReviews > 0 && (
                      <button type="button" className="attention-chip" onClick={() => setTab('reviews')}>
                        {stats.counts.pendingReviews} تقييم للمراجعة
                      </button>
                    )}
                    {stats.counts.pendingCheckPlaces > 0 && (
                      <button type="button" className="attention-chip" onClick={() => { setPlaceCatFilter('pending'); setTab('places'); }}>
                        {stats.counts.pendingCheckPlaces} معلم بانتظار التوثيق
                      </button>
                    )}
                  </section>
                )}

                <section className="quick-actions-grid" aria-label="إجراءات سريعة">
                  {canEdit && (
                    <button type="button" className="quick-action-btn primary" onClick={() => openCreatePlace()}>
                      <span className="qa-icon">+</span>
                      <span>إضافة معلم</span>
                    </button>
                  )}
                  <button type="button" className="quick-action-btn" onClick={() => setTab('hero_moods')}>
                    <span className="qa-icon"><NavIcon name="hero_moods" /></span>
                    <span>صور الواجهة</span>
                  </button>
                  <button type="button" className="quick-action-btn" onClick={() => setTab('announcements')}>
                    <span className="qa-icon"><NavIcon name="announcements" /></span>
                    <span>الإعلانات والتنويهات</span>
                  </button>
                  <button type="button" className="quick-action-btn" onClick={() => setTab('reports')}>
                    <span className="qa-icon"><NavIcon name="reports" /></span>
                    <span>بلاغات المواطنين</span>
                  </button>
                </section>

                <section className="kpi-grid-v2" aria-label="المؤشرات الرئيسية">
                  {kpiItems.map((item) => (
                    <button
                      key={item.label}
                      type="button"
                      className={`kpi-card-v2 tone-${item.tone}`}
                      onClick={() => setTab(item.target)}
                    >
                      <div className="kpi-card-top">
                        <span className="kpi-icon-chip" aria-hidden="true">{item.icon}</span>
                        <span className="kpi-value-v2">{item.value}</span>
                      </div>
                      <span className="kpi-label-v2">{item.label}</span>
                    </button>
                  ))}
                </section>

                <section className="charts-grid">
                  <div className="card chart-card">
                    <div className="chart-card-head">
                      <h3>{t.placesByCategory}</h3>
                      <span className="chart-total">{stats.counts.totalPlaces}</span>
                    </div>
                    <BarChart
                      items={stats.byCategory.map((c, idx) => ({
                        label: c.name_ar,
                        value: c.count,
                        color: idx % 3 === 0 ? '#0c5e6e' : idx % 3 === 1 ? '#1e7a57' : '#d96b38',
                      }))}
                    />
                  </div>
                  <div className="card chart-card">
                    <div className="chart-card-head">
                      <h3>{t.verificationBreakdown}</h3>
                      <span className="chart-total">{verifiedPct}%</span>
                    </div>
                    <BarChart
                      items={stats.byVerification.map((v) => ({
                        label: t[v.status] || v.status,
                        value: v.count,
                        color: v.status === 'verified' ? '#1e7a57' : v.status === 'seasonal_update' ? '#1b8c9c' : '#d97706',
                      }))}
                    />
                  </div>
                </section>
              </div>
            );
          })()}

          {tab === 'map' && (
            <AdminMapManager
              places={places}
              lang={lang}
              canEdit={canEdit}
              onAddAtLocation={(lat, lng) => openCreatePlace(lat, lng)}
              onSaveMovedPin={handleSaveMovedPin}
              onSelectEdit={openEditPlace}
            />
          )}

          {tab === 'places' && (
            <>
              <div className="toolbar">
                <input
                  type="search"
                  className="search-input"
                  placeholder={t.searchPlaceholder}
                  value={search}
                  onChange={(e) => setSearch(e.target.value)}
                />
                <div className="row-actions">
                  <button type="button" className="btn btn-outline" onClick={() => setTab('map')}>
                    {t.navMap}
                  </button>
                  {canEdit && (
                    <button type="button" className="btn btn-primary" onClick={() => openCreatePlace()}>
                      + {t.addPlace}
                    </button>
                  )}
                </div>
              </div>
              <div className="filter-pills-bar" role="tablist" aria-label="تصفية الأماكن">
                <button
                  type="button"
                  className={`filter-pill ${placeCatFilter === 'all' ? 'active' : ''}`}
                  onClick={() => setPlaceCatFilter('all')}
                >
                  الكل ({places.length})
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
                      {lang === 'ar' ? c.name_ar : c.name_fr} ({count})
                    </button>
                  );
                })}
                <button
                  type="button"
                  className={`filter-pill ${placeCatFilter === 'featured' ? 'active' : ''}`}
                  onClick={() => setPlaceCatFilter('featured')}
                >
                  أبرز الوجهات ({places.filter((p) => p.is_featured).length}/5)
                </button>
                <button
                  type="button"
                  className={`filter-pill ${placeCatFilter === 'pending' ? 'active' : ''}`}
                  onClick={() => setPlaceCatFilter('pending')}
                >
                  تحتاج مراجعة ({places.filter((p) => p.verification_status === 'pending_field_check').length})
                </button>
              </div>
              <div tabIndex={0} role="region" aria-labelledby="places-caption" className="table-wrapper">
                <table className="data-table">
                  <caption id="places-caption">{t.navPlaces} ({filteredPlaces.length})</caption>
                  <thead>
                    <tr>
                      <th>{t.colName}</th>
                      <th>{t.colCategory}</th>
                      <th>{t.colStatus}</th>
                      <th>{t.colSwim}</th>
                      <th>{t.colActions}</th>
                    </tr>
                  </thead>
                  <tbody>
                    {filteredPlaces.length === 0 ? (
                      <tr><td colSpan={5}>{t.noData}</td></tr>
                    ) : filteredPlaces.map((p) => (
                      <tr key={p.id}>
                        <th>
                          <img
                            className="place-thumb"
                            src={resolveMediaUrl(p.image_url, p.image_key)}
                            alt=""
                          />
                          {lang === 'ar' ? p.name_ar : p.name_fr}
                          {p.media && p.media.length > 0 ? (
                            <span className="badge badge-teal" style={{ marginInlineStart: '0.45rem' }}>+{p.media.length}</span>
                          ) : null}
                          {p.category_id === 'cat-beaches' && (() => {
                            const sf = detectBeachSurfaceFromText(`${p.summary_ar} ${p.description_ar}`);
                            if (!sf) return null;
                            const label = sf === 'sandy' ? 'رملي' : sf === 'rocky' ? 'صخري' : 'حصوي';
                            return <span className={`badge beach-surface-badge ${sf}`} style={{ marginInlineStart: '0.45rem' }}>{label}</span>;
                          })()}
                        </th>
                        <td data-label={t.colCategory}>{catName(p.category_id)}</td>
                        <td data-label={t.colStatus}>
                          <span className={`badge ${p.verification_status === 'verified' ? 'badge-pine' : p.verification_status === 'seasonal_update' ? 'badge-teal' : 'badge-caution'}`}>
                            {t[p.verification_status]}
                          </span>
                        </td>
                        <td data-label={t.colSwim}>{t[p.swimming_status]}</td>
                        <td data-label={t.colActions}>
                          <div className="row-actions">
                            {canEdit && (
                              <label className="btn btn-outline btn-sm upload-inline-label">
                                {quickUploadId === p.id ? t.uploading : (<><svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth={2} strokeLinecap="round" strokeLinejoin="round" aria-hidden="true" style={{ verticalAlign: 'middle', marginInlineEnd: 4 }}><path d="M23 19a2 2 0 0 1-2 2H3a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h4l2-3h6l2 3h4a2 2 0 0 1 2 2z" /><circle cx="12" cy="13" r="4" /></svg>{lang === 'ar' ? 'نشر صورة' : 'Photo'}</>)}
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
                            {canEdit && <button type="button" className="btn btn-outline btn-sm" onClick={() => openEditPlace(p)}>{t.edit}</button>}
                            {isSuper && <button type="button" className="btn btn-danger btn-sm" onClick={() => handleDeletePlace(p.id)}>{t.delete}</button>}
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </>
          )}

          {tab === 'itineraries' && (
            <ItinerariesTab
              canEdit={canEdit}
              items={itineraries}
              places={places}
              onReload={() => loadAllData(user)}
              onNotify={(msg, isErr) => showToast(isErr ? 'err' : 'ok', msg)}
            />
          )}

      

          {tab === 'emergency' && (
            <>
              <div className="toolbar">
                <span />
                {canEdit && <button type="button" className="btn btn-primary" onClick={() => setEmgModalOpen(true)}>+ {t.addEmergency}</button>}
              </div>
              <div tabIndex={0} role="region" aria-labelledby="emg-caption" className="table-wrapper">
                <table className="data-table">
                  <caption id="emg-caption">{t.navEmergency}</caption>
                  <thead><tr><th>{t.colName}</th><th>{t.fieldNumber}</th><th>{t.colCategory}</th><th>{t.fieldPriority}</th></tr></thead>
                  <tbody>
                    {emergency.map((em) => (
                      <tr key={em.id}>
                        <th>{em.label_ar}</th>
                        <td data-label={t.fieldNumber}><strong className="ltr">{em.number}</strong></td>
                        <td data-label={t.colCategory}>{t[`emg_${em.category}`] || em.category}</td>
                        <td data-label={t.fieldPriority}>{em.priority}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </>
          )}

          {tab === 'reviews' && (
            <>
              <div className="toolbar">
                <span style={{ color: 'var(--ink-muted)', fontSize: '0.9rem' }}>
                  جميع تقييمات الشواطئ والمعالم المرسلة من التطبيق ({reviews.length})
                </span>
                <button type="button" className="btn btn-outline btn-sm" onClick={() => void loadAllData(user).then(() => showToast('ok', 'تم تحديث التقييمات'))}>
                  {t.refresh}
                </button>
              </div>
              <div tabIndex={0} role="region" aria-labelledby="rev-caption" className="table-wrapper">
                <table className="data-table">
                  <caption id="rev-caption">{t.navReviews} ({reviews.length})</caption>
                  <thead><tr><th>{t.colAuthor}</th><th>{t.colName}</th><th>{t.colRating}</th><th>{t.colComment}</th><th>{t.colStatus}</th><th>{t.colActions}</th></tr></thead>
                  <tbody>
                    {reviews.length === 0 ? <tr><td colSpan={6}>{t.noData}</td></tr> : reviews.map((r) => (
                      <tr key={r.id}>
                        <th>
                          <div>{r.author_name}</div>
                          <small className="ltr" style={{ color: 'var(--ink-muted)', fontWeight: 400 }}>{new Date(r.created_at).toLocaleDateString('ar-DZ')}</small>
                        </th>
                        <td data-label={t.colName}>{r.place_name_ar}</td>
                        <td data-label={t.colRating} style={{ color: '#d9a05b', fontWeight: 700 }}>{'★'.repeat(r.rating)}</td>
                        <td data-label={t.colComment}>{r.comment}</td>
                        <td data-label={t.colStatus}>
                          <span className={`badge ${r.status === 'approved' ? 'badge-pine' : r.status === 'rejected' ? 'badge-danger' : 'badge-caution'}`}>{t[r.status]}</span>
                        </td>
                        <td data-label={t.colActions}>
                          <div className="row-actions">
                            {r.status !== 'approved' && <button type="button" className="btn btn-success btn-sm" onClick={() => handleModerateReview(r.id, 'approved')}>{t.approve}</button>}
                            {r.status !== 'rejected' && <button type="button" className="btn btn-danger btn-sm" onClick={() => handleModerateReview(r.id, 'rejected')}>{t.reject}</button>}
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </>
          )}

          {tab === 'reports' && (
            <>
              <div className="toolbar">
                <span style={{ color: 'var(--ink-muted)', fontSize: '0.9rem' }}>
                  جميع البلاغات والملاحظات والاقتراحات المرسلة من المستخدمين ({reports.length})
                </span>
                <button type="button" className="btn btn-outline btn-sm" onClick={() => void loadAllData(user).then(() => showToast('ok', 'تم تحديث البلاغات'))}>
                  {t.refresh}
                </button>
              </div>
              <div tabIndex={0} role="region" aria-labelledby="rep-caption" className="table-wrapper">
                <table className="data-table">
                  <caption id="rep-caption">{t.navReports} ({reports.length})</caption>
                  <thead><tr><th>{t.colTitle}</th><th>{t.colType}</th><th>{t.colDetails}</th><th>{t.colContact}</th><th>{t.colStatus}</th><th>{t.colActions}</th></tr></thead>
                  <tbody>
                    {reports.length === 0 ? <tr><td colSpan={6}>{t.noData}</td></tr> : reports.map((rep) => (
                      <tr key={rep.id}>
                        <th>
                          <div>{rep.title}</div>
                          {rep.place_name_ar && <small style={{ color: 'var(--teal-deep)', fontWeight: 500 }}>المعلم: {rep.place_name_ar}</small>}
                          <div><small className="ltr" style={{ color: 'var(--ink-muted)', fontWeight: 400 }}>{new Date(rep.created_at).toLocaleDateString('ar-DZ')}</small></div>
                        </th>
                        <td data-label={t.colType}><span className="badge badge-teal">{t[`rep_${rep.report_type}`] || rep.report_type}</span></td>
                        <td data-label={t.colDetails}>{rep.details}</td>
                        <td data-label={t.colContact}><span className="ltr">{rep.reporter_contact || '—'}</span></td>
                        <td data-label={t.colStatus}><span className={`badge ${rep.status === 'resolved' ? 'badge-pine' : rep.status === 'rejected' ? 'badge-danger' : 'badge-caution'}`}>{t[rep.status]}</span></td>
                        <td data-label={t.colActions}>
                          <div className="row-actions">
                            <button type="button" className="btn btn-outline btn-sm" onClick={() => handleReportStatus(rep.id, 'in_review')}>{t.in_review}</button>
                            <button type="button" className="btn btn-success btn-sm" onClick={() => handleReportStatus(rep.id, 'resolved')}>{t.resolved}</button>
                            <button type="button" className="btn btn-danger btn-sm" onClick={() => handleReportStatus(rep.id, 'rejected')}>{t.reject}</button>
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </>
          )}

          {tab === 'users' && isSuper && (
            <>
              <div className="toolbar">
                <span />
                <button type="button" className="btn btn-primary" onClick={() => setUserModalOpen(true)}>+ {t.addUser}</button>
              </div>
              <div tabIndex={0} role="region" aria-labelledby="users-caption" className="table-wrapper">
                <table className="data-table">
                  <caption id="users-caption">{t.navUsers}</caption>
                  <thead><tr><th>{t.fieldFullName}</th><th>{t.email}</th><th>{t.fieldRole}</th><th>{t.colActive}</th></tr></thead>
                  <tbody>
                    {users.map((u) => (
                      <tr key={u.id}>
                        <th>{u.full_name}</th>
                        <td data-label={t.email}><span className="ltr">{u.email}</span></td>
                        <td data-label={t.fieldRole}><span className="badge badge-teal">{u.role === 'super_admin' ? t.roleSuperAdmin : u.role === 'editor' ? t.roleEditor : t.roleModerator}</span></td>
                        <td data-label={t.colActive}>{u.is_active ? t.active : t.inactive}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </>
          )}

          {tab === 'municipality' && (
            <MunicipalityTab
              lang={lang}
              canEdit={canEdit}
              isSuper={isSuper}
              profile={muniProfile}
              onReload={() => loadAllData(user)}
              onNotify={(msg, isErr) => showToast(isErr ? 'err' : 'ok', msg)}
            />
          )}

          {tab === 'mayors' && (
            <MayorsTab
              lang={lang}
              canEdit={canEdit}
              isSuper={isSuper}
              mayors={mayors}
              onReload={() => loadAllData(user)}
              onNotify={(msg, isErr) => showToast(isErr ? 'err' : 'ok', msg)}
            />
          )}

          {tab === 'history' && (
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

          {tab === 'announcements' && (
            <><div className="segmented-bar" role="tablist"><button type="button" className={`segmented-btn ${annSubTab === 'announcements' ? 'active' : ''}`} onClick={() => setAnnSubTab('announcements')}>إعلانات البلدية ({announcements.length})</button><button type="button" className={`segmented-btn ${annSubTab === 'notices' ? 'active' : ''}`} onClick={() => setAnnSubTab('notices')}>التنويهات والرسائل ({events.length})</button></div>{annSubTab === 'announcements' && (<AnnouncementsTab
              canEdit={canEdit}
              items={announcements}
              onReload={() => loadAllData(user)}
              onNotify={(msg, isErr) => showToast(isErr ? 'err' : 'ok', msg)}
            />)}{annSubTab === 'notices' && (<><div className="toolbar"><span />{canEdit && (<button type="button" className="btn btn-primary" onClick={() => { setEditingEventId(null); setEventForm({ title_ar: '', title_fr: '', body_ar: '', body_fr: '', event_type: 'notice', starts_at: '', ends_at: '' }); setEventModalOpen(true); }}>+ {t.addEvent}</button>)}</div><div tabIndex={0} role="region" aria-labelledby="evt-caption" className="table-wrapper"><table className="data-table"><caption id="evt-caption">{t.navEvents}</caption><thead><tr><th>{t.colTitle}</th><th>{t.colType}</th><th>ينتهي عرضه في</th><th>{t.colActions}</th></tr></thead><tbody>{events.map((ev) => { const styleMap: Record<string, { bg: string; color: string }> = { urgent: { bg: '#fee2e2', color: '#b91c1c' }, alert: { bg: '#fef3c7', color: '#b45309' }, notice: { bg: '#e0f2fe', color: '#0369a1' }, note: { bg: '#d1fae5', color: '#047857' }, event: { bg: '#f3e8ff', color: '#7e22ce' }, heritage: { bg: '#d1fae5', color: '#047857' }, season: { bg: '#d1fae5', color: '#047857' }, festival: { bg: '#f3e8ff', color: '#7e22ce' }, info: { bg: '#e0f2fe', color: '#0369a1' } }; const st = styleMap[ev.event_type] || styleMap.info; return (<tr key={ev.id}><th>{ev.title_ar || ev.body_ar || 'بدون عنوان'}</th><td data-label={t.colType}><span style={{ background: st.bg, color: st.color, padding: '3px 10px', borderRadius: 999, fontSize: 12, fontWeight: 700, display: 'inline-block' }}>{t[`evt_${ev.event_type}`] || ev.event_type}</span></td><td data-label="ينتهي عرضه في">
                              {(() => {
                                const todayIso = new Date().toISOString().slice(0, 10);
                                const expired = Boolean(ev.ends_at && ev.ends_at.slice(0, 10) < todayIso);
                                return (
                                  <div style={{ display: 'flex', alignItems: 'center', gap: 6, flexWrap: 'wrap' }}>
                                    <span style={{
                                      background: expired ? '#f1f5f9' : '#dcfce7',
                                      color: expired ? '#64748b' : '#15803d',
                                      padding: '2px 8px',
                                      borderRadius: 999,
                                      fontSize: 11.5,
                                      fontWeight: 700,
                                    }}>
                                      {expired ? 'منتهي الصلاحية' : 'سارٍ الآن'}
                                    </span>
                                    <span className="ltr" style={{ fontSize: 12, color: '#64748b' }}>{ev.ends_at || 'مفتوح'}</span>
                                  </div>
                                );
                              })()}
                            </td><td data-label={t.colActions}>{canEdit && (<div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}><button type="button" className="btn btn-sm" onClick={() => { setEditingEventId(ev.id); setEventForm({ title_ar: ev.title_ar || '', title_fr: ev.title_fr || '', body_ar: ev.body_ar || '', body_fr: ev.body_fr || '', event_type: ev.event_type, starts_at: ev.starts_at || '', ends_at: ev.ends_at || '' }); setEventModalOpen(true); }}>تعديل</button>{isSuper && (<button type="button" className="btn btn-danger btn-sm" onClick={async () => { if (!window.confirm('هل تريد حذف هذا التنويه؟')) return; try { await apiRequest(`/admin/events/${ev.id}`, { method: 'DELETE' }); await loadAllData(user); showToast('ok', t.savedOk); } catch (err) { showToast('err', err instanceof Error ? err.message : 'تعذر حذف التنويه'); } }}>{t.delete}</button>)}</div>)}</td></tr>); })}</tbody></table></div></>)}</>
          )}

          {tab === 'hero_moods' && (
            <HeroMoodsTab
              canEdit={canEdit}
              items={heroMoodImages}
              onReload={() => loadAllData(user)}
              onNotify={(msg, isErr) => showToast(isErr ? 'err' : 'ok', msg)}
            />
          )}

          {tab === 'onboarding' && (
            <OnboardingTab
              canEdit={canEdit}
              items={onboardingSlides}
              onReload={() => loadAllData(user)}
              onNotify={(msg, isErr) => showToast(isErr ? 'err' : 'ok', msg)}
            />
          )}

          {tab === 'directory' && (
            <DirectoryTab
              canEdit={canEdit}
              items={directoryItems}
              onReload={() => loadAllData(user)}
              onNotify={(msg, isErr) => showToast(isErr ? 'err' : 'ok', msg)}
            />
          )}

          {tab === 'then_now' && (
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

          {tab === 'audit' && isSuper && (
            <div tabIndex={0} role="region" aria-labelledby="audit-caption" className="table-wrapper">
              <table className="data-table">
                <caption id="audit-caption">{t.navAudit}</caption>
                <thead><tr><th>{t.colAction}</th><th>{t.colActor}</th><th>{t.colEntity}</th><th>{t.colTime}</th></tr></thead>
                <tbody>
                  {auditLogs.map((a) => (
                    <tr key={a.id}>
                      <th><span className="ltr">{a.action}</span></th>
                      <td data-label={t.colActor}><span className="ltr">{a.actor_email}</span></td>
                      <td data-label={t.colEntity}><span className="ltr">{a.entity_type} {a.entity_id}</span></td>
                      <td data-label={t.colTime}><span className="ltr">{new Date(a.created_at).toLocaleString()}</span></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </main>
      </div>

      <nav className="mobile-bottom-nav" aria-label="التنقل السريع">
        <button type="button" className={tab === 'dashboard' ? 'mob-nav-btn active' : 'mob-nav-btn'} onClick={() => setTab('dashboard')}>
          <NavIcon name="dashboard" />
          <span>الرئيسية</span>
        </button>
        <button type="button" className={tab === 'places' ? 'mob-nav-btn active' : 'mob-nav-btn'} onClick={() => setTab('places')}>
          <NavIcon name="places" />
          <span>الأماكن</span>
        </button>
        <button type="button" className={tab === 'map' ? 'mob-nav-btn active' : 'mob-nav-btn'} onClick={() => setTab('map')}>
          <NavIcon name="map" />
          <span>الخريطة</span>
        </button>
        <button type="button" className={tab === 'announcements' ? 'mob-nav-btn active' : 'mob-nav-btn'} onClick={() => setTab('announcements')}>
          <NavIcon name="announcements" />
          <span>الإعلانات</span>
        </button>
        <button type="button" className={drawerOpen ? 'mob-nav-btn active' : 'mob-nav-btn'} onClick={() => setDrawerOpen((v) => !v)}>
          {((stats?.counts.openReports || 0) + (stats?.counts.pendingReviews || 0)) > 0 && <span className="mob-nav-dot" aria-hidden="true" />} <NavIcon name="menu" />
          <span>المزيد</span>
        </button>
      </nav>

      {/* Place Create/Edit Modal with Real Image Preview, Gallery, and Leaflet Coordinate Picker */}
      <Modal
        open={placeModalOpen}
        titleId="place-modal-title"
        title={editingPlaceId ? t.editPlace : t.addPlace}
        onClose={() => setPlaceModalOpen(false)}
      >
        {modalError && <div className="toast err" style={{ marginBlockEnd: '0.9rem' }}>{modalError}</div>}
        <form onSubmit={handleSavePlace} className="form-grid">
          <div className="form-field full">
            <label>صورة الغلاف</label>
            <div className="cover-upload-box">
              {resolveMediaUrl(placeForm.image_url) ? (
                <img
                  src={resolveMediaUrl(placeForm.image_url)}
                  alt=""
                  className="cover-preview-img"
                />
              ) : (
                <div className="cover-preview-img" style={{ display: 'grid', placeItems: 'center', fontSize: '0.82rem', background: 'linear-gradient(135deg, #0a4d5c, #0e6f7f)', color: 'rgba(255,255,255,0.85)' }}>
                  بدون صورة
                </div>
              )}
              <div style={{ display: 'grid', gap: '0.5rem' }}>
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
                  <div style={{ display: 'flex', gap: '0.5rem', alignItems: 'center', flexWrap: 'wrap' }}>
                    <span className="ltr" style={{ fontSize: '0.78rem', color: 'var(--pine)' }}>{placeForm.image_url}</span>
                    <button type="button" className="btn btn-outline btn-sm" onClick={() => setPlaceForm((prev) => ({ ...prev, image_url: '' }))}>
                      {lang === 'ar' ? 'إزالة واسترجاع الافتراضي' : 'Réinitialiser'}
                    </button>
                  </div>
                )}
              </div>
            </div>
          </div>

          <div className="form-field full">
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '0.5rem' }}>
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
                    <button
                      type="button"
                      className="gallery-primary-btn"
                      onClick={() => handleGallerySetPrimary(m)}
                      title="جعل هذه الصورة هي الصورة الأساسية"
                    >
                      ★ أساسية
                    </button>
                  </div>
                ))}
              </div>
            )}
          </div>

          <div className="form-field"><label>{t.fieldNameAr}</label><input required value={placeForm.name_ar} onChange={(e) => setPlaceForm({ ...placeForm, name_ar: e.target.value })} /></div>

          <div className="form-field">
            <label>{t.colCategory}</label>
            <select value={placeForm.category_id} onChange={(e) => setPlaceForm({ ...placeForm, category_id: e.target.value })}>
              {categories.map((c) => <option key={c.id} value={c.id}>{c.name_ar}</option>)}
            </select>
          </div>
          <div className="form-field"><label>{t.fieldSummaryAr}</label><input required value={placeForm.summary_ar} onChange={(e) => setPlaceForm({ ...placeForm, summary_ar: e.target.value })} /></div>
          <div className="form-field full"><label>{t.fieldDescAr}</label><textarea required minLength={10} value={placeForm.description_ar} onChange={(e) => setPlaceForm({ ...placeForm, description_ar: e.target.value })} /></div>
          <div className="form-field full"><label>نصائح للزوار (اختياري)</label><textarea value={placeForm.tips_ar} placeholder="أدخل النصائح أو اتركه فارغاً لإخفاء بطاقة النصائح" onChange={(e) => setPlaceForm({ ...placeForm, tips_ar: e.target.value })} /></div>

          {placeModalOpen && (
            <div className="form-field full">
              <label>الموقع على الخريطة</label>
              <PlaceLocationPicker
                latitude={placeForm.latitude ? Number(placeForm.latitude) : 37.06504}
                longitude={placeForm.longitude ? Number(placeForm.longitude) : 7.37998}
                lang={lang}
                onChange={(lat, lng) => setPlaceForm((prev) => ({ ...prev, latitude: String(lat), longitude: String(lng), coordinates_verified: true }))}
              />
            </div>
          )}

          <div className="form-field"><label>{t.fieldLat}</label><input className="ltr" type="number" step="0.00001" value={placeForm.latitude} onChange={(e) => setPlaceForm({ ...placeForm, latitude: e.target.value })} /></div>
          <div className="form-field"><label>{t.fieldLng}</label><input className="ltr" type="number" step="0.00001" value={placeForm.longitude} onChange={(e) => setPlaceForm({ ...placeForm, longitude: e.target.value })} /></div>
          <div className="form-field">
            <label>{t.colStatus}</label>
            <select value={placeForm.verification_status} onChange={(e) => setPlaceForm({ ...placeForm, verification_status: e.target.value as 'verified' | 'pending_field_check' | 'seasonal_update' })}>
              <option value="verified">{t.verified}</option>
              <option value="pending_field_check">{t.pending_field_check}</option>
              <option value="seasonal_update">{t.seasonal_update}</option>
            </select>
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
            <label><input type="checkbox" checked={placeForm.coordinates_verified} onChange={(e) => setPlaceForm({ ...placeForm, coordinates_verified: e.target.checked })} /> {t.fieldCoordsVerified}</label>
            <label>
              <input
                type="checkbox"
                checked={placeForm.is_featured}
                onChange={(e) => {
                  const want = e.target.checked;
                  const currentFeatured = places.filter((p) => p.is_featured && p.id !== editingPlaceId).length;
                  if (want && currentFeatured >= 5) {
                    showToast('err', 'يمكن اختيار 5 وجهات فقط لقسم «أبرز الوجهات» في الشاشة الرئيسية. ألغِ تمييز وجهة أخرى أولاً.');
                    return;
                  }
                  setPlaceForm({ ...placeForm, is_featured: want });
                }}
              />{' '}
              {t.fieldFeatured} (حد أقصى 5 للرئيسية)
            </label>
            <label><input type="checkbox" checked={placeForm.is_published} onChange={(e) => setPlaceForm({ ...placeForm, is_published: e.target.checked })} /> {t.fieldPublished}</label>
          </div>
          <div className="form-footer full">
            <button type="button" className="btn btn-outline" onClick={() => setPlaceModalOpen(false)}>{t.cancel}</button>
            <button type="submit" className="btn btn-primary">{t.save}</button>
          </div>
        </form>
      </Modal>

      {/* Event Modal */}
      <Modal open={eventModalOpen} titleId="evt-modal-title" title={editingEventId ? 'تعديل التنويه / الرسالة' : t.addEvent} onClose={() => setEventModalOpen(false)}>
        <form onSubmit={handleSaveEvent} className="form-grid">
          <div className="form-field full">
            <label>عنوان التنويه</label>
            <input placeholder="مثال: تنبيه بخصوص انقطاع المياه بحي الميناء غداً" value={eventForm.title_ar} onChange={(e) => setEventForm({ ...eventForm, title_ar: e.target.value })} />
          </div>
          <div className="form-field full">
            <label>التفاصيل (اختياري)</label>
            <textarea rows={4} placeholder="اكتب التفاصيل الكاملة التي تظهر للمستخدم عند الضغط على التنويه..." value={eventForm.body_ar} onChange={(e) => setEventForm({ ...eventForm, body_ar: e.target.value })} />
          </div>
          <div className="form-field full">
            <label>نوع الرسالة</label>
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(115px, 1fr))', gap: 8 }}>
              {[
                { key: 'urgent', label: 'تحذير عاجل', bg: '#fef2f2', border: '#dc2626', color: '#b91c1c' },
                { key: 'alert', label: 'تنبيه مهم', bg: '#fffbeb', border: '#d97706', color: '#b45309' },
                { key: 'notice', label: 'تنويه / بلاغ', bg: '#f0f9ff', border: '#0284c7', color: '#0369a1' },
                { key: 'note', label: 'ملاحظة', bg: '#ecfdf5', border: '#059669', color: '#047857' },
                { key: 'event', label: 'فعالية / موعد', bg: '#faf5ff', border: '#9333ea', color: '#7e22ce' },
              ].map((opt) => {
                const active = eventForm.event_type === opt.key;
                return (
                  <button
                    key={opt.key}
                    type="button"
                    onClick={() => setEventForm({ ...eventForm, event_type: opt.key })}
                    style={{
                      padding: '9px 8px',
                      borderRadius: 12,
                      background: opt.bg,
                      color: opt.color,
                      border: active ? `2.5px solid ${opt.border}` : '1.5px solid rgba(0,0,0,0.08)',
                      fontWeight: active ? 800 : 600,
                      fontSize: 12.5,
                      cursor: 'pointer',
                    }}
                  >
                    {opt.label}
                  </button>
                );
              })}
            </div>
          </div>
          <div className="form-field full">
            <label>يُعرض حتى تاريخ (اختياري — يختفي تلقائياً بعد هذا التاريخ)</label>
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
          <div className="form-field full"><label>{t.fieldNameAr}</label><input required value={emgForm.label_ar} onChange={(e) => setEmgForm({ ...emgForm, label_ar: e.target.value })} /></div>
          <div className="form-field"><label>{t.fieldNumber}</label><input className="ltr" required value={emgForm.number} onChange={(e) => setEmgForm({ ...emgForm, number: e.target.value })} /></div>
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
          <div className="form-field"><label>{t.fieldFullName}</label><input required value={userForm.full_name} onChange={(e) => setUserForm({ ...userForm, full_name: e.target.value })} /></div>
          <div className="form-field"><label>{t.email}</label><input className="ltr" type="email" required value={userForm.email} onChange={(e) => setUserForm({ ...userForm, email: e.target.value })} /></div>
          <div className="form-field"><label>{t.password} (≥ 10)</label><input className="ltr" type="password" minLength={10} required value={userForm.password} onChange={(e) => setUserForm({ ...userForm, password: e.target.value })} /></div>
          <div className="form-field">
            <label>{t.fieldRole}</label>
            <select value={userForm.role} onChange={(e) => setUserForm({ ...userForm, role: e.target.value })}>
              <option value="editor">{t.roleEditor}</option><option value="moderator">{t.roleModerator}</option><option value="super_admin">{t.roleSuperAdmin}</option>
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
