export interface AdminUser {
  id: string;
  email: string;
  full_name: string;
  role: 'super_admin' | 'editor' | 'moderator';
  is_active?: boolean;
  created_at?: string;
}

export interface Category {
  id: string;
  slug: string;
  name_ar: string;
  name_fr: string;
  icon_key: string;
  sort_order: number;
}

export interface PlaceMedia {
  id: string;
  url: string;
  caption_ar: string;
  caption_fr: string;
  license_note: string;
}

export interface Place {
  id: string;
  category_id: string;
  slug: string;
  name_ar: string;
  name_fr: string;
  summary_ar: string;
  summary_fr: string;
  description_ar: string;
  description_fr: string;
  tips_ar: string;
  tips_fr: string;
  latitude: number | null;
  longitude: number | null;
  coordinates_verified: boolean;
  access_difficulty: 'easy' | 'moderate' | 'rugged';
  swimming_status: 'allowed' | 'caution' | 'prohibited' | 'not_applicable';
  verification_status: 'verified' | 'pending_field_check' | 'seasonal_update';
  source_note: string;
  phone: string;
  opening_hours: string;
  amenities: string[];
  image_key: string;
  image_url: string;
  media?: PlaceMedia[];
  is_featured: boolean;
  is_published: boolean;
  avg_rating: number;
  review_count: number;
  version: number;
  updated_at: string;
}

const API_BASE = (import.meta.env.VITE_API_BASE as string | undefined) || '/api/v1';

const TOKEN_KEY = 'chetaibi_admin_token';

export function getToken(): string | null {
  return sessionStorage.getItem(TOKEN_KEY);
}

export function setToken(token: string | null): void {
  if (token) {
    sessionStorage.setItem(TOKEN_KEY, token);
  } else {
    sessionStorage.removeItem(TOKEN_KEY);
  }
}

let unauthorizedHandler: (() => void) | null = null;

export function setUnauthorizedHandler(handler: (() => void) | null): void {
  unauthorizedHandler = handler;
}

/**
 * Resolves uploaded media URLs cleanly from both /admin/ and standalone dev mode.
 * Restricts remote URLs to https: (or localhost dev http:), blocking data:/javascript: schemes.
 */
export function resolveMediaUrl(imageUrl: string | undefined, _imageKey?: string): string {
  if (imageUrl && imageUrl.trim()) {
    const trimmed = imageUrl.trim();
    if (trimmed.startsWith('blob:')) {
      return trimmed;
    }
    if (trimmed.startsWith('/uploads/') || trimmed.startsWith('/assets/')) {
      return trimmed.includes('..') || trimmed.includes('\\') ? '' : trimmed;
    }
    if (trimmed.startsWith('https://')) {
      return trimmed;
    }
    if (trimmed.startsWith('http://')) {
      try {
        const parsed = new URL(trimmed);
        if (parsed.hostname === 'localhost' || parsed.hostname === '127.0.0.1') {
          return trimmed;
        }
      } catch {
        return '';
      }
      return '';
    }
    return '';
  }
  return '';
}

export async function apiRequest<T>(path: string, options: RequestInit = {}): Promise<T> {
  const token = getToken();
  const headers = new Headers(options.headers || {});
  if (!(options.body instanceof FormData) && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json');
  }
  if (token) {
    headers.set('Authorization', `Bearer ${token}`);
  }
  const response = await fetch(`${API_BASE}${path}`, { ...options, headers });
  const text = await response.text();
  let data: Record<string, unknown> = {};
  try {
    data = text ? JSON.parse(text) : {};
  } catch {
    data = {};
  }
  if (!response.ok) {
    if (response.status === 401 && path !== '/auth/login' && unauthorizedHandler) {
      setToken(null);
      unauthorizedHandler();
    }
    const issues = Array.isArray(data.issues)
      ? (data.issues as { path: string; message: string }[]).map((i) => `${i.path}: ${i.message}`).join(' | ')
      : '';
    const msg = issues || (typeof data.message === 'string' ? data.message : `HTTP ${response.status}`);
    const err = new Error(msg) as Error & { status?: number };
    err.status = response.status;
    throw err;
  }
  return data as T;
}

async function compressImageForMobile(file: File, maxDim = 1280, quality = 0.80): Promise<File> {
  if (!file.type.startsWith('image/') || file.type === 'image/gif' || file.size < 180 * 1024) {
    return file;
  }
  try {
    const imgUrl = URL.createObjectURL(file);
    const img = await new Promise<HTMLImageElement>((resolve, reject) => {
      const el = new Image();
      el.onload = () => resolve(el);
      el.onerror = reject;
      el.src = imgUrl;
    });
    URL.revokeObjectURL(imgUrl);

    let { width, height } = img;
    if (width > maxDim || height > maxDim) {
      if (width >= height) {
        height = Math.round((height * maxDim) / width);
        width = maxDim;
      } else {
        width = Math.round((width * maxDim) / height);
        height = maxDim;
      }
    }

    const canvas = document.createElement('canvas');
    canvas.width = width;
    canvas.height = height;
    const ctx = canvas.getContext('2d');
    if (!ctx) return file;
    ctx.drawImage(img, 0, 0, width, height);

    const blob = await new Promise<Blob | null>((resolve) =>
      canvas.toBlob((b) => resolve(b), 'image/jpeg', quality)
    );
    if (!blob || blob.size >= file.size) return file;
    const baseName = file.name.replace(/\.[^.]+$/, '') || 'photo';
    return new File([blob], `${baseName}.jpg`, { type: 'image/jpeg' });
  } catch {
    return file;
  }
}

export async function uploadImage(file: File): Promise<{ url: string; filename: string }> {
  const optimized = await compressImageForMobile(file);
  const fd = new FormData();
  fd.append('image', optimized);
  return apiRequest<{ url: string; filename: string }>('/admin/upload', {
    method: 'POST',
    body: fd,
  });
}

export async function uploadPlaceCover(placeId: string, file: File): Promise<{ url: string; item: Place }> {
  const optimized = await compressImageForMobile(file);
  const fd = new FormData();
  fd.append('image', optimized);
  return apiRequest<{ url: string; item: Place }>(`/admin/places/${placeId}/cover`, {
    method: 'POST',
    body: fd,
  });
}

export async function addPlaceMedia(
  placeId: string,
  file: File,
  captionAr = '',
  captionFr = ''
): Promise<{ item: PlaceMedia }> {
  const optimized = await compressImageForMobile(file);
  const fd = new FormData();
  fd.append('image', optimized);
  fd.append('caption_ar', captionAr);
  fd.append('caption_fr', captionFr);
  return apiRequest<{ item: PlaceMedia }>(`/admin/places/${placeId}/media`, {
    method: 'POST',
    body: fd,
  });
}

export async function deletePlaceMedia(mediaId: string): Promise<void> {
  await apiRequest(`/admin/media/${mediaId}`, { method: 'DELETE' });
}

export async function setPlacePrimaryMedia(placeId: string, mediaId: string): Promise<{ item: Place }> {
  return apiRequest<{ item: Place }>(`/admin/places/${placeId}/media/${mediaId}/set-primary`, {
    method: 'POST',
  });
}

export async function updatePlaceLocation(
  placeId: string,
  latitude: number,
  longitude: number,
  coordinatesVerified = true
): Promise<{ item: Place }> {
  return apiRequest<{ item: Place }>(`/admin/places/${placeId}/location`, {
    method: 'PATCH',
    body: JSON.stringify({ latitude, longitude, coordinates_verified: coordinatesVerified }),
  });
}

export interface MunicipalityProfile {
  id: string;
  name_ar: string;
  name_fr: string;
  founded_note_ar: string;
  founded_note_fr: string;
  description_ar: string;
  description_fr: string;
  address_ar: string;
  address_fr: string;
  postal_code: string;
  daira_ar: string;
  daira_fr: string;
  wilaya_ar: string;
  wilaya_fr: string;
  phone: string;
  email: string;
  opening_hours_ar: string;
  opening_hours_fr: string;
  services: string[];
  hero_image_url: string;
  latitude: number | null;
  longitude: number | null;
  version: number;
  updated_at: string;
}

export interface Mayor {
  id: string;
  name_ar: string;
  name_fr: string;
  period_ar: string;
  period_fr: string;
  is_dec: boolean;
  is_current: boolean;
  photo_url: string;
  bio_ar: string;
  bio_fr: string;
  sort_order: number;
}

export interface HistoryEntry {
  id: string;
  era_label_ar: string;
  era_label_fr: string;
  year_range: string;
  title_ar: string;
  title_fr: string;
  body_ar: string;
  body_fr: string;
  sort_order: number;
  source_note: string;
  image_url: string;
}

export interface ArchivePhoto {
  id: string;
  title_ar: string;
  title_fr: string;
  era_label: string;
  year_label: string;
  caption_ar: string;
  caption_fr: string;
  image_url: string;
  credit_note: string;
  sort_order: number;
}

export interface ThenAndNowItem {
  id: string;
  title_ar: string;
  title_fr: string;
  description_ar: string;
  description_fr: string;
  old_year_label: string;
  new_year_label: string;
  old_image_url: string;
  new_image_url: string;
  place_id: string | null;
  sort_order: number;
}

export type AnnouncementKind = 'announcement' | 'auction' | 'tender' | 'invitation';

export interface AnnouncementItem {
  id: string;
  title_ar: string;
  title_fr: string;
  kind: AnnouncementKind;
  image_url: string;
  images?: string[];
  starts_at: string | null;
  ends_at: string | null;
  sort_order: number;
  is_published: boolean;
  version: number;
  created_at?: string;
  updated_at?: string;
}

export type DirectoryCategory = 'admin' | 'health' | 'education' | 'religion' | 'transport' | 'commerce' | 'tourism' | 'other';

export interface DirectoryItem {
  id: string;
  name_ar: string;
  name_fr: string;
  category: DirectoryCategory;
  description_ar: string;
  description_fr: string;
  address_ar: string;
  phone: string;
  opening_hours_ar: string;
  latitude: number | null;
  longitude: number | null;
  sort_order: number;
  is_published: boolean;
  version: number;
}

export async function uploadSingleFile(endpoint: string, file: File): Promise<{ url: string }> {
  const optimized = await compressImageForMobile(file);
  const fd = new FormData();
  fd.append('image', optimized);
  return apiRequest<{ url: string }>(endpoint, { method: 'POST', body: fd });
}

export type OnboardingAccent = 'azure' | 'coral' | 'emerald' | 'gold';

export interface OnboardingSlide {
  id: string;
  badge_ar: string;
  badge_fr: string;
  title_ar: string;
  title_fr: string;
  body_ar: string;
  body_fr: string;
  image_url: string;
  image_key: string;
  accent_color: OnboardingAccent;
  sort_order: number;
  is_published: boolean;
  version: number;
}

export interface ItineraryStop {
  id?: string;
  place_id: string;
  stop_order: number;
  note_ar?: string;
  note_fr?: string;
}

export interface ItineraryItem {
  id: string;
  title_ar: string;
  title_fr: string;
  summary_ar: string;
  summary_fr: string;
  distance_km: number;
  duration_minutes: number;
  difficulty: 'easy' | 'moderate' | 'rugged';
  image_key: string;
  image_url: string;
  is_published: boolean;
  stops: ItineraryStop[];
}

export type HeroMoodKey = 'sunny' | 'cloudy' | 'rainy' | 'windy';

export interface HeroMoodImage {
  id: string;
  mood: HeroMoodKey;
  image_url: string;
  caption_ar: string;
  caption_fr: string;
  subtitle_ar?: string;
  subtitle_fr?: string;
  cta_label_ar?: string;
  cta_label_fr?: string;
  cta_target?: string;
  sort_order: number;
  is_published: boolean;
  version: number;
  created_at?: string;
}
