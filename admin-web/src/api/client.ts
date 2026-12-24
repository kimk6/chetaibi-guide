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

/**
 * Resolves uploaded media URLs cleanly from both /admin/ and standalone dev mode.
 * Fixes the prior bug where "." + "/uploads/x.jpg" resolved to "/admin/uploads/x.jpg" (404).
 */
export function resolveMediaUrl(imageUrl: string | undefined, imageKey?: string): string {
  if (imageUrl && imageUrl.trim()) {
    const trimmed = imageUrl.trim();
    if (trimmed.startsWith('http://') || trimmed.startsWith('https://') || trimmed.startsWith('blob:') || trimmed.startsWith('data:')) {
      return trimmed;
    }
    if (trimmed.startsWith('/uploads/') || trimmed.startsWith('/assets/')) {
      return trimmed;
    }
    return trimmed.startsWith('/') ? trimmed : `/${trimmed}`;
  }
  return `./assets/${imageKey || 'chetaibi_hero_baie'}.jpg`;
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

export async function uploadImage(file: File): Promise<{ url: string; filename: string }> {
  const fd = new FormData();
  fd.append('image', file);
  return apiRequest<{ url: string; filename: string }>('/admin/upload', {
    method: 'POST',
    body: fd,
  });
}

export async function uploadPlaceCover(placeId: string, file: File): Promise<{ url: string; item: Place }> {
  const fd = new FormData();
  fd.append('image', file);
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
  const fd = new FormData();
  fd.append('image', file);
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
