import { burnDummyPasswordCheck, getJwtExpiresLabel, hashPassword, signJwt, verifyJwt, verifyPassword } from './crypto.js';
import {
  validateAnnouncement,
  validateArchivePhoto,
  validateDirectoryItem,
  validateEmergency,
  validateEvent,
  validateHistoryEntry,
  validateItinerary,
  validateLocationPatch,
  validateLogin,
  validateMayor,
  validateModeration,
  validateMunicipality,
  validateOnboardingSlide,
  validatePlace,
  validateReportCreate,
  validateReportStatus,
  validateReviewCreate,
  validateThenAndNow,
  validateUserCreate,
  validateUserUpdate,
} from './validation.js';

const MAX_UPLOAD_BYTES = 10 * 1024 * 1024;
const MAX_MULTIPART_BYTES = MAX_UPLOAD_BYTES + 1024 * 1024;
const ALLOWED_EXT_MIME = new Map([
  ['.jpg', 'image/jpeg'],
  ['.jpeg', 'image/jpeg'],
  ['.png', 'image/png'],
  ['.webp', 'image/webp'],
  ['.gif', 'image/gif'],
]);

const BASE_SECURITY_HEADERS = {
  'X-Content-Type-Options': 'nosniff',
  'X-Frame-Options': 'DENY',
  'Referrer-Policy': 'strict-origin-when-cross-origin',
  'Strict-Transport-Security': 'max-age=31536000; includeSubDomains',
  'Permissions-Policy': 'geolocation=(), camera=(), microphone=()',
};

const ADMIN_HTML_CSP =
  "default-src 'self'; img-src 'self' data: blob: https:; style-src 'self' 'unsafe-inline'; script-src 'self'; font-src 'self' data:; connect-src 'self' https:; frame-ancestors 'none'; object-src 'none'; base-uri 'self'";

function safeDecodeParam(raw) {
  try {
    return decodeURIComponent(raw);
  } catch {
    return null;
  }
}

function escapeLikePattern(str) {
  return str.replace(/[\\%_]/g, '\\$&');
}

function getClientIp(request) {
  return (request.headers.get('CF-Connecting-IP') || request.headers.get('X-Forwarded-For')?.split(',')[0] || 'unknown')
    .trim()
    .slice(0, 64);
}

function isAllowedOrigin(origin, request, env) {
  if (!origin) return false;
  try {
    const reqUrl = new URL(request.url);
    if (origin === reqUrl.origin) return true;
    const origUrl = new URL(origin);
    if (origUrl.hostname === 'localhost' || origUrl.hostname === '127.0.0.1') return true;
  } catch {
    return false;
  }
  const extra = String(env?.ALLOWED_ORIGINS || '')
    .split(',')
    .map((s) => s.trim())
    .filter(Boolean);
  return extra.includes(origin);
}

function corsHeaders(request, env = null) {
  const origin = request.headers.get('Origin') || '';
  const headers = {
    'Access-Control-Allow-Methods': 'GET, POST, PUT, PATCH, DELETE, OPTIONS',
    'Access-Control-Allow-Headers': 'Content-Type, Authorization',
    'Access-Control-Max-Age': '86400',
    Vary: 'Origin',
  };
  if (isAllowedOrigin(origin, request, env)) {
    headers['Access-Control-Allow-Origin'] = origin;
  }
  return headers;
}

function json(data, status = 200, request = null, env = null) {
  const headers = {
    'Content-Type': 'application/json; charset=utf-8',
    ...BASE_SECURITY_HEADERS,
    ...(request ? corsHeaders(request, env) : {}),
  };
  return new Response(JSON.stringify(data), { status, headers });
}

function mapPlace(row, media = []) {
  let amenities = [];
  try {
    amenities = JSON.parse(row.amenities_json || '[]');
  } catch {
    amenities = [];
  }
  return {
    id: row.id,
    category_id: row.category_id,
    slug: row.slug,
    name_ar: row.name_ar,
    name_fr: row.name_fr,
    summary_ar: row.summary_ar,
    summary_fr: row.summary_fr,
    description_ar: row.description_ar,
    description_fr: row.description_fr,
    tips_ar: row.tips_ar,
    tips_fr: row.tips_fr,
    latitude: row.latitude,
    longitude: row.longitude,
    coordinates_verified: Boolean(row.coordinates_verified),
    access_difficulty: row.access_difficulty,
    swimming_status: row.swimming_status,
    verification_status: row.verification_status,
    source_note: row.source_note,
    phone: row.phone,
    opening_hours: row.opening_hours,
    amenities,
    image_key: row.image_key,
    image_url: row.image_url,
    media,
    is_featured: Boolean(row.is_featured),
    is_published: Boolean(row.is_published),
    avg_rating: row.avg_rating != null ? Number(Number(row.avg_rating).toFixed(1)) : 0,
    review_count: Number(row.review_count || 0),
    version: row.version,
    updated_at: row.updated_at,
    deleted_at: row.deleted_at || null,
  };
}

async function getCurrentVersion(db) {
  const row = await db.prepare('SELECT global_version, last_changed_at FROM sync_meta WHERE id = 1').first();
  if (!row) return { global_version: 1, last_changed_at: new Date().toISOString() };
  return row;
}

async function bumpSyncVersion(db) {
  const now = new Date().toISOString();
  const updated = await db
    .prepare('UPDATE sync_meta SET global_version = global_version + 1, last_changed_at = ? WHERE id = 1 RETURNING global_version')
    .bind(now)
    .first();
  if (updated) {
    return { version: updated.global_version, updatedAt: now };
  }
  await db
    .prepare('INSERT INTO sync_meta (id, global_version, last_changed_at) VALUES (1, 2, ?)')
    .bind(now)
    .run();
  return { version: 2, updatedAt: now };
}

function auditStmt(db, actor, action, entityType, entityId = '', details = {}) {
  return db
    .prepare(
      'INSERT INTO audit_logs (id, actor_id, actor_email, action, entity_type, entity_id, details_json, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)'
    )
    .bind(
      crypto.randomUUID(),
      actor?.id || null,
      actor?.email || 'system',
      action,
      entityType,
      String(entityId || ''),
      JSON.stringify(details || {}),
      new Date().toISOString()
    );
}

async function writeAuditLog(db, actor, action, entityType, entityId = '', details = {}) {
  try {
    await auditStmt(db, actor, action, entityType, entityId, details).run();
  } catch (err) {
    console.log(JSON.stringify({ level: 'warn', msg: 'audit_log_failed', error: String(err) }));
  }
}

async function getMediaMap(db) {
  const { results } = await db
    .prepare('SELECT id, place_id, url, caption_ar, caption_fr, license_note, sort_order FROM place_media ORDER BY sort_order ASC, created_at ASC')
    .all();
  const map = new Map();
  for (const r of results || []) {
    if (!map.has(r.place_id)) map.set(r.place_id, []);
    map.get(r.place_id).push({
      id: r.id,
      url: r.url,
      caption_ar: r.caption_ar,
      caption_fr: r.caption_fr,
      license_note: r.license_note,
    });
  }
  return map;
}

function mapAnnouncement(row) {
  if (!row) return null;
  let parsed = [];
  try {
    const raw = JSON.parse(row.images_json || '[]');
    if (Array.isArray(raw)) {
      parsed = raw.filter((u) => typeof u === 'string' && u.trim().length > 0).map((u) => u.trim());
    }
  } catch {
    parsed = [];
  }
  const cover = typeof row.image_url === 'string' ? row.image_url.trim() : '';
  const seen = new Set();
  const images = [];
  if (cover) {
    images.push(cover);
    seen.add(cover);
  }
  for (const u of parsed) {
    if (!seen.has(u)) {
      images.push(u);
      seen.add(u);
    }
  }
  return {
    ...row,
    image_url: images[0] || '',
    images,
    is_published: Boolean(row.is_published),
  };
}

async function getPlaceWithMedia(db, id) {
  const row = await db.prepare('SELECT * FROM places WHERE id = ?').bind(id).first();
  if (!row) return null;
  const { results: media } = await db
    .prepare('SELECT id, url, caption_ar, caption_fr, license_note FROM place_media WHERE place_id = ? ORDER BY sort_order ASC, created_at ASC')
    .bind(id)
    .all();
  return mapPlace(row, media || []);
}

async function readJsonBody(request) {
  const lenHeader = Number.parseInt(request.headers.get('Content-Length') || '0', 10);
  if (Number.isFinite(lenHeader) && lenHeader > 256 * 1024) {
    return { ok: false, error: 'Payload too large' };
  }
  const text = await request.text();
  if (!text) return { ok: true, data: {} };
  if (new TextEncoder().encode(text).byteLength > 256 * 1024) {
    return { ok: false, error: 'Payload too large' };
  }
  try {
    const parsed = JSON.parse(text);
    if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
      return { ok: false, error: 'JSON body must be an object' };
    }
    return { ok: true, data: parsed };
  } catch {
    return { ok: false, error: 'Malformed JSON body' };
  }
}

function detectImageType(bytes) {
  if (bytes.length >= 3 && bytes[0] === 0xff && bytes[1] === 0xd8 && bytes[2] === 0xff) {
    return { mime: 'image/jpeg', ext: '.jpg' };
  }
  if (
    bytes.length >= 8 &&
    bytes[0] === 0x89 &&
    bytes[1] === 0x50 &&
    bytes[2] === 0x4e &&
    bytes[3] === 0x47 &&
    bytes[4] === 0x0d &&
    bytes[5] === 0x0a &&
    bytes[6] === 0x1a &&
    bytes[7] === 0x0a
  ) {
    return { mime: 'image/png', ext: '.png' };
  }
  if (
    bytes.length >= 6 &&
    bytes[0] === 0x47 &&
    bytes[1] === 0x49 &&
    bytes[2] === 0x46 &&
    bytes[3] === 0x38 &&
    (bytes[4] === 0x37 || bytes[4] === 0x39) &&
    bytes[5] === 0x61
  ) {
    return { mime: 'image/gif', ext: '.gif' };
  }
  if (
    bytes.length >= 12 &&
    bytes[0] === 0x52 &&
    bytes[1] === 0x49 &&
    bytes[2] === 0x46 &&
    bytes[3] === 0x46 &&
    bytes[8] === 0x57 &&
    bytes[9] === 0x45 &&
    bytes[10] === 0x42 &&
    bytes[11] === 0x50
  ) {
    return { mime: 'image/webp', ext: '.webp' };
  }
  return null;
}

function extractUploadKey(url) {
  if (typeof url !== 'string') return null;
  const trimmed = url.trim();
  if (!trimmed.startsWith('/uploads/')) return null;
  const key = safeDecodeParam(trimmed.slice('/uploads/'.length));
  if (!key || key.includes('/') || key.includes('\\') || key.includes('..') || !/^[a-zA-Z0-9._-]+$/.test(key)) {
    return null;
  }
  return key;
}

/**
 * Safely deletes uploaded objects from R2 ONLY when no active (non-deleted) D1 row references them.
 */
async function ensureHeroMoodTable(db) {
  await db.prepare(`
    CREATE TABLE IF NOT EXISTS hero_mood_images (
      id TEXT PRIMARY KEY,
      mood TEXT NOT NULL CHECK (mood IN ('sunny', 'cloudy', 'rainy', 'windy')),
      image_url TEXT NOT NULL,
      caption_ar TEXT NOT NULL DEFAULT '',
      caption_fr TEXT NOT NULL DEFAULT '',
      sort_order INTEGER NOT NULL DEFAULT 0,
      is_published INTEGER NOT NULL DEFAULT 1,
      version INTEGER NOT NULL DEFAULT 1,
      created_at TEXT NOT NULL,
      updated_at TEXT NOT NULL,
      deleted_at TEXT
    )
  `).run();  try { await db.prepare("ALTER TABLE hero_mood_images ADD COLUMN subtitle_ar TEXT NOT NULL DEFAULT ''").run(); } catch {}  try { await db.prepare("ALTER TABLE hero_mood_images ADD COLUMN subtitle_fr TEXT NOT NULL DEFAULT ''").run(); } catch {}  try { await db.prepare("ALTER TABLE hero_mood_images ADD COLUMN cta_label_ar TEXT NOT NULL DEFAULT ''").run(); } catch {}  try { await db.prepare("ALTER TABLE hero_mood_images ADD COLUMN cta_label_fr TEXT NOT NULL DEFAULT ''").run(); } catch {}  try { await db.prepare("ALTER TABLE hero_mood_images ADD COLUMN cta_target TEXT NOT NULL DEFAULT ''").run(); } catch {}
}

async function ensureAppSettingsTable(db) {
  await db.prepare(`
    CREATE TABLE IF NOT EXISTS app_settings (
      key TEXT PRIMARY KEY,
      value TEXT NOT NULL DEFAULT '',
      updated_at TEXT NOT NULL
    )
  `).run();
}

async function getHeroCustomSubtitles(db) {
  await ensureAppSettingsTable(db);
  const { results } = await db
    .prepare("SELECT key, value FROM app_settings WHERE key IN ('hero_custom_subtitle_ar', 'hero_custom_subtitle_fr')")
    .all();
  let custom_subtitle_ar = '';
  let custom_subtitle_fr = '';
  for (const row of results || []) {
    if (row.key === 'hero_custom_subtitle_ar') custom_subtitle_ar = String(row.value || '').trim();
    if (row.key === 'hero_custom_subtitle_fr') custom_subtitle_fr = String(row.value || '').trim();
  }
  return { custom_subtitle_ar, custom_subtitle_fr };
}

async function ensureEventsTableSupportsAllTypes(db) {
const row = await db.prepare("SELECT sql FROM sqlite_master WHERE type = 'table' AND name = 'events'").first();
if (!row?.sql || !row.sql.includes("CHECK (event_type IN ('season'")) return;
await db.batch([
db.prepare(`
CREATE TABLE IF NOT EXISTS events_v2 (
id TEXT PRIMARY KEY,
title_ar TEXT NOT NULL DEFAULT '',
title_fr TEXT NOT NULL DEFAULT '',
body_ar TEXT NOT NULL DEFAULT '',
body_fr TEXT NOT NULL DEFAULT '',
event_type TEXT NOT NULL,
starts_at TEXT,
ends_at TEXT,
is_published INTEGER NOT NULL DEFAULT 1,
version INTEGER NOT NULL DEFAULT 1,
created_at TEXT NOT NULL,
updated_at TEXT NOT NULL,
deleted_at TEXT
)
`),
db.prepare('INSERT INTO events_v2 SELECT id, title_ar, title_fr, body_ar, body_fr, event_type, starts_at, ends_at, is_published, version, created_at, updated_at, deleted_at FROM events'),
db.prepare('DROP TABLE events'),
db.prepare('ALTER TABLE events_v2 RENAME TO events'),
]);
}


async function deleteR2IfUnused(db, env, candidateUrls) {
  if (!env?.MEDIA || !Array.isArray(candidateUrls) || candidateUrls.length === 0) return [];
  const keys = [...new Set(candidateUrls.map(extractUploadKey).filter(Boolean))];
  const deleted = [];
  for (const key of keys) {
    const url = `/uploads/${key}`;
    const likePattern = `%"${url}"%`;
    const refCheck = await db
      .prepare(`
        SELECT (
          (SELECT COUNT(*) FROM places WHERE deleted_at IS NULL AND image_url = ?) +
          (SELECT COUNT(*) FROM place_media pm JOIN places p ON p.id = pm.place_id WHERE p.deleted_at IS NULL AND pm.url = ?) +
          (SELECT COUNT(*) FROM itineraries WHERE deleted_at IS NULL AND image_url = ?) +
          (SELECT COUNT(*) FROM municipality_profile WHERE hero_image_url = ?) +
          (SELECT COUNT(*) FROM mayors WHERE deleted_at IS NULL AND photo_url = ?) +
          (SELECT COUNT(*) FROM history_entries WHERE deleted_at IS NULL AND image_url = ?) +
          (SELECT COUNT(*) FROM archive_photos WHERE deleted_at IS NULL AND image_url = ?) +
          (SELECT COUNT(*) FROM then_and_now WHERE deleted_at IS NULL AND (old_image_url = ? OR new_image_url = ?)) +
          (SELECT COUNT(*) FROM announcements WHERE deleted_at IS NULL AND (image_url = ? OR images_json LIKE ?)) +
          (SELECT COUNT(*) FROM onboarding_slides WHERE deleted_at IS NULL AND image_url = ?) +
          (SELECT COUNT(*) FROM hero_mood_images WHERE deleted_at IS NULL AND image_url = ?)
        ) AS refs
      `)
      .bind(url, url, url, url, url, url, url, url, url, url, likePattern, url, url)
      .first();
    if ((refCheck?.refs || 0) === 0) {
      try {
        await env.MEDIA.delete(key);
        deleted.push(key);
      } catch (err) {
        console.log(JSON.stringify({ level: 'warn', msg: 'r2_delete_failed', key, error: String(err) }));
      }
    }
  }
  return deleted;
}

async function handleImageUpload(request, env) {
  const lenHeader = Number.parseInt(request.headers.get('Content-Length') || '0', 10);
  if (Number.isFinite(lenHeader) && lenHeader > MAX_MULTIPART_BYTES) {
    return { ok: false, status: 413, body: { error: 'FILE_TOO_LARGE', message: 'Image must be 10 MB or smaller.' } };
  }
  let form;
  try {
    form = await request.formData();
  } catch {
    return { ok: false, status: 400, body: { error: 'INVALID_MULTIPART', message: 'Malformed upload request.' } };
  }
  const file = form.get('image');
  if (!file || typeof file === 'string') {
    return { ok: false, status: 400, body: { error: 'NO_FILE', message: 'Image file field "image" is required.' } };
  }
  if (file.size <= 0) {
    return { ok: false, status: 400, body: { error: 'EMPTY_FILE', message: 'Uploaded file is empty.' } };
  }
  if (file.size > MAX_UPLOAD_BYTES) {
    return { ok: false, status: 400, body: { error: 'FILE_TOO_LARGE', message: 'Image must be 10 MB or smaller.' } };
  }
  const buffer = await file.arrayBuffer();
  const bytes = new Uint8Array(buffer);
  const detected = detectImageType(bytes);
  if (!detected) {
    return { ok: false, status: 400, body: { error: 'INVALID_FILE_TYPE', message: 'Only valid JPEG, PNG, WebP, or GIF images are allowed.' } };
  }
  const filename = `${crypto.randomUUID()}${detected.ext}`;
  const contentType = ALLOWED_EXT_MIME.get(detected.ext) || detected.mime;
  await env.MEDIA.put(filename, buffer, {
    httpMetadata: {
      contentType,
      cacheControl: 'public, max-age=31536000, immutable',
    },
  });
  return { ok: true, filename, url: `/uploads/${filename}`, size: bytes.byteLength, contentType, form };
}

async function authenticate(request, env) {
  const header = request.headers.get('Authorization') || '';
  if (!header.startsWith('Bearer ')) {
    return { ok: false, response: json({ error: 'UNAUTHORIZED', message: 'Authentication token required.' }, 401, request, env) };
  }
  const token = header.slice(7).trim();
  const payload = await verifyJwt(token, env.JWT_SECRET);
  if (!payload) {
    return { ok: false, response: json({ error: 'INVALID_TOKEN', message: 'Invalid or expired token.' }, 401, request, env) };
  }
  const user = await env.DB
    .prepare('SELECT id, email, full_name, role, is_active, updated_at FROM users WHERE id = ?')
    .bind(payload.sub)
    .first();
  if (!user || !user.is_active) {
    return { ok: false, response: json({ error: 'UNAUTHORIZED', message: 'Account inactive or not found.' }, 401, request, env) };
  }
  // Revoke tokens issued prior to a password reset, role change, or account update (1s tolerance)
  const updatedMs = Date.parse(user.updated_at || '');
  if (Number.isFinite(updatedMs) && payload.iat + 1 < Math.floor(updatedMs / 1000)) {
    return { ok: false, response: json({ error: 'TOKEN_REVOKED', message: 'Session expired after account update. Please sign in again.' }, 401, request, env) };
  }
  return {
    ok: true,
    user: { id: user.id, email: user.email, full_name: user.full_name, role: user.role, is_active: Boolean(user.is_active) },
  };
}

function requireRole(user, allowedRoles, request) {
  if (!allowedRoles.includes(user.role)) {
    return json(
      { error: 'FORBIDDEN', message: `Role '${user.role}' lacks permission for this action.` },
      403,
      request
    );
  }
  return null;
}

function validateErrorResponse(issues, request) {
  return json({ error: 'VALIDATION_ERROR', message: 'Invalid request payload.', issues }, 400, request);
}

async function handleApi(request, env, url) {
  const method = request.method.toUpperCase();
  const path = url.pathname.replace(/\/+$/, '') || '/';
  const db = env.DB;

  if (method === 'OPTIONS') {
    return new Response(null, { status: 204, headers: corsHeaders(request, env) });
  }

  // --- PUBLIC ---
  if ((method === 'GET' || method === 'HEAD') && path === '/api/v1/health') {
    const meta = await getCurrentVersion(db);
    if (method === 'HEAD') {
      return new Response(null, { status: 200, headers: { 'Content-Type': 'application/json; charset=utf-8', ...BASE_SECURITY_HEADERS, ...corsHeaders(request, env) } });
    }
    return json(
      {
        status: 'ok',
        service: 'chetaibi-guide-api',
        runtime: 'cloudflare-workers',
        global_version: meta.global_version,
        last_changed_at: meta.last_changed_at,
        timestamp: new Date().toISOString(),
      },
      200,
      request,
      env
    );
  }

  if (method === 'GET' && path === '/api/v1/categories') {
    const { results } = await db.prepare('SELECT * FROM categories ORDER BY sort_order ASC').all();
    return json({ items: results || [] }, 200, request, env);
  }

  if (method === 'GET' && path === '/api/v1/places') {
    const category = url.searchParams.get('category');
    const q = url.searchParams.get('q');
    const featured = url.searchParams.get('featured');
    const clauses = ['p.is_published = 1', 'p.deleted_at IS NULL'];
    const params = [];

    if (category && category !== 'all') {
      clauses.push('(c.slug = ? OR p.category_id = ?)');
      params.push(category.slice(0, 64), category.slice(0, 64));
    }
    if (featured === '1' || featured === 'true') {
      clauses.push('p.is_featured = 1');
    }
    if (q && q.trim().length > 0) {
      const safeQ = escapeLikePattern(q.trim().slice(0, 100));
      const like = `%${safeQ}%`;
      clauses.push("(p.name_ar LIKE ? ESCAPE '\\' OR p.name_fr LIKE ? ESCAPE '\\' OR p.summary_ar LIKE ? ESCAPE '\\' OR p.summary_fr LIKE ? ESCAPE '\\')");
      params.push(like, like, like, like);
    }

    const sql = `
      SELECT p.*,
        COALESCE(AVG(CASE WHEN r.status = 'approved' THEN r.rating END), 0) AS avg_rating,
        COUNT(CASE WHEN r.status = 'approved' THEN 1 END) AS review_count
      FROM places p
      JOIN categories c ON c.id = p.category_id
      LEFT JOIN reviews r ON r.place_id = p.id
      WHERE ${clauses.join(' AND ')}
      GROUP BY p.id
      ORDER BY p.is_featured DESC, p.updated_at DESC
    `;
    const [{ results: rows }, mediaMap] = await Promise.all([
      db.prepare(sql).bind(...params).all(),
      getMediaMap(db),
    ]);
    return json({ items: (rows || []).map((r) => mapPlace(r, mediaMap.get(r.id) || [])) }, 200, request, env);
  }

  const placeDetailMatch = path.match(/^\/api\/v1\/places\/([^/]+)$/);
  if (method === 'GET' && placeDetailMatch) {
    const key = safeDecodeParam(placeDetailMatch[1]);
    if (!key) return json({ error: 'INVALID_PARAM', message: 'Invalid place identifier.' }, 400, request, env);
    const row = await db
      .prepare(`
        SELECT p.*,
          COALESCE(AVG(CASE WHEN r.status = 'approved' THEN r.rating END), 0) AS avg_rating,
          COUNT(CASE WHEN r.status = 'approved' THEN 1 END) AS review_count
        FROM places p
        LEFT JOIN reviews r ON r.place_id = p.id
        WHERE (p.id = ? OR p.slug = ?) AND p.is_published = 1 AND p.deleted_at IS NULL
        GROUP BY p.id
      `)
      .bind(key, key)
      .first();
    if (!row) return json({ error: 'NOT_FOUND', message: 'Place not found.' }, 404, request);
    const [{ results: reviews }, { results: media }] = await Promise.all([
      db
        .prepare("SELECT id, author_name, rating, comment, created_at FROM reviews WHERE place_id = ? AND status = 'approved' ORDER BY created_at DESC LIMIT 50")
        .bind(row.id)
        .all(),
      db
        .prepare('SELECT id, url, caption_ar, caption_fr, license_note FROM place_media WHERE place_id = ? ORDER BY sort_order ASC, created_at ASC')
        .bind(row.id)
        .all(),
    ]);
    return json({ item: mapPlace(row, media || []), reviews: reviews || [], media: media || [] }, 200, request);
  }

  if (method === 'GET' && path === '/api/v1/itineraries') {
    const [{ results: items }, { results: stops }] = await Promise.all([
      db.prepare('SELECT * FROM itineraries WHERE is_published = 1 AND deleted_at IS NULL ORDER BY updated_at DESC').all(),
      db
        .prepare(`
          SELECT s.id, s.itinerary_id, s.place_id, s.stop_order, s.note_ar, s.note_fr,
                 p.name_ar AS place_name_ar, p.name_fr AS place_name_fr,
                 p.latitude, p.longitude, p.image_key, p.image_url
          FROM itinerary_stops s
          JOIN places p ON p.id = s.place_id
          WHERE p.deleted_at IS NULL
          ORDER BY s.stop_order ASC
        `)
        .all(),
    ]);
    const stopMap = new Map();
    for (const s of stops || []) {
      if (!stopMap.has(s.itinerary_id)) stopMap.set(s.itinerary_id, []);
      stopMap.get(s.itinerary_id).push(s);
    }
    return json(
      {
        items: (items || []).map((it) => ({
          ...it,
          is_published: Boolean(it.is_published),
          stops: stopMap.get(it.id) || [],
        })),
      },
      200,
      request
    );
  }

  if (method === 'GET' && path === '/api/v1/events') {
    const { results } = await db
      .prepare('SELECT * FROM events WHERE is_published = 1 AND deleted_at IS NULL ORDER BY COALESCE(starts_at, updated_at) DESC')
      .all();
    return json({ items: (results || []).map((e) => ({ ...e, is_published: Boolean(e.is_published) })) }, 200, request);
  }

  if (method === 'GET' && path === '/api/v1/emergency') {
    const { results } = await db
      .prepare('SELECT * FROM emergency_contacts WHERE deleted_at IS NULL ORDER BY priority ASC')
      .all();
    return json({ items: results || [] }, 200, request);
  }

  if (method === 'GET' && path === '/api/v1/history') {
    const { results } = await db.prepare('SELECT * FROM history_entries WHERE deleted_at IS NULL ORDER BY sort_order ASC').all();
    return json({ items: results || [] }, 200, request);
  }

  const mapMunicipality = (row) => {
    if (!row) return null;
    let services = [];
    try { services = JSON.parse(row.services_json || '[]'); } catch { services = []; }
    return { ...row, services };
  };

  if (method === 'GET' && path === '/api/v1/municipality') {
    const [profileRow, { results: mayors }, { results: history }, { results: archivePhotos }, { results: thenAndNow }] = await Promise.all([
      db.prepare('SELECT * FROM municipality_profile WHERE id = ?').bind('apc-chetaibi').first(),
      db.prepare('SELECT * FROM mayors WHERE deleted_at IS NULL ORDER BY is_current DESC, sort_order DESC').all(),
      db.prepare('SELECT * FROM history_entries WHERE deleted_at IS NULL ORDER BY sort_order ASC').all(),
      db.prepare('SELECT * FROM archive_photos WHERE deleted_at IS NULL ORDER BY sort_order ASC, created_at DESC').all(),
      db.prepare('SELECT * FROM then_and_now WHERE deleted_at IS NULL ORDER BY sort_order ASC, created_at DESC').all(),
    ]);
    return json(
      {
        profile: mapMunicipality(profileRow),
        mayors: (mayors || []).map((m) => ({ ...m, is_dec: Boolean(m.is_dec), is_current: Boolean(m.is_current) })),
        history: history || [],
        archive_photos: archivePhotos || [],
        then_and_now: thenAndNow || [],
      },
      200,
      request
    );
  }

  // PUBLIC MUNICIPAL ANNOUNCEMENTS (Image-Only Story Posters)
  if (method === 'GET' && path === '/api/v1/announcements') {
    const today = new Date().toISOString().slice(0, 10);
    const { results } = await db
      .prepare(`
        SELECT * FROM announcements
        WHERE deleted_at IS NULL
          AND is_published = 1
          AND image_url != ''
          AND (starts_at IS NULL OR starts_at = '' OR starts_at <= ?)
          AND (ends_at IS NULL OR ends_at = '' OR ends_at >= ?)
        ORDER BY sort_order DESC, created_at DESC
      `)
      .bind(today, today)
      .all();
    return json(
      { items: (results || []).map(mapAnnouncement) },
      200,
      request
    );
  }

  // PUBLIC CHETAIBI DIRECTORY ("دليل شطايبي" — Facilities, Institutions & Services)
  if (method === 'GET' && path === '/api/v1/directory') {
    const { results } = await db
      .prepare('SELECT * FROM directory_items WHERE deleted_at IS NULL AND is_published = 1 ORDER BY sort_order ASC, id ASC')
      .all();
    return json(
      { items: (results || []).map((d) => ({ ...d, is_published: Boolean(d.is_published) })) },
      200,
      request
    );
  }

  // PUBLIC HERO MOOD IMAGES (weather-adaptive daily cover library)
  if (method === 'GET' && path === '/api/v1/hero-moods') {
    await ensureHeroMoodTable(db);
    const moodFilter = (url.searchParams.get('mood') || '').trim();
    const validMoods = new Set(['sunny', 'cloudy', 'rainy', 'windy']);
    const stmt = validMoods.has(moodFilter)
      ? db.prepare('SELECT * FROM hero_mood_images WHERE deleted_at IS NULL AND is_published = 1 AND mood = ? ORDER BY sort_order ASC, created_at DESC').bind(moodFilter)
      : db.prepare('SELECT * FROM hero_mood_images WHERE deleted_at IS NULL AND is_published = 1 ORDER BY sort_order ASC, created_at DESC');
    const { results } = await stmt.all();
      const { custom_subtitle_ar, custom_subtitle_fr } = await getHeroCustomSubtitles(db);
    return json(
      { items: (results || []).map((m) => ({ ...m, is_published: Boolean(m.is_published) })), custom_subtitle_ar, custom_subtitle_fr },
      200,
      request
    );
  }

  // PUBLIC ONBOARDING SLIDES (customizable first-launch welcome screen)
  if (method === 'GET' && path === '/api/v1/onboarding') {
    const { results } = await db
      .prepare('SELECT * FROM onboarding_slides WHERE deleted_at IS NULL AND is_published = 1 ORDER BY sort_order ASC, id ASC')
      .all();
    return json(
      { items: (results || []).map((s) => ({ ...s, is_published: Boolean(s.is_published) })) },
      200,
      request
    );
  }

  // LIVE WEATHER & SEA CONDITIONS (Chétaïbi ONLY — Open-Meteo + Marine + Smart Seasonal Engine: June 2 - Sep 30)
  if (method === 'GET' && path === '/api/v1/weather') {
    const cache = typeof caches !== 'undefined' && caches.default ? caches.default : null;
    const cacheKey = new Request(`${url.origin}/api/v1/weather?zone=chetaibi-v2`, { method: 'GET' });
    if (cache) {
      const hit = await cache.match(cacheKey);
      if (hit) {
        const hdrs = new Headers(hit.headers);
        Object.entries(corsHeaders(request, env)).forEach(([k, v]) => hdrs.set(k, v));
        return new Response(hit.body, { status: hit.status, headers: hdrs });
      }
    }

    const weatherUrl =
      'https://api.open-meteo.com/v1/forecast?latitude=37.0681&longitude=7.3814' +
      '&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,precipitation,weather_code,cloud_cover,wind_speed_10m,wind_direction_10m,wind_gusts_10m,surface_pressure' +
      '&hourly=temperature_2m,weather_code,wind_speed_10m,wind_direction_10m,precipitation_probability' +
      '&daily=weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset,uv_index_max,precipitation_probability_max,wind_speed_10m_max' +
      '&timezone=Africa%2FAlgiers&forecast_days=5';
    const marineUrl =
      'https://marine-api.open-meteo.com/v1/marine?latitude=37.08&longitude=7.38' +
      '&current=wave_height,wave_direction,wave_period,sea_surface_temperature,swell_wave_height,swell_wave_period' +
      '&hourly=wave_height,wave_direction,sea_surface_temperature' +
      '&timezone=Africa%2FAlgiers&forecast_days=3';

    let wRes;
    let mRes = null;
    try {
      const results = await Promise.allSettled([
        fetch(weatherUrl, { signal: AbortSignal.timeout(7000) }),
        fetch(marineUrl, { signal: AbortSignal.timeout(7000) }),
      ]);
      wRes = results[0].status === 'fulfilled' ? results[0].value : null;
      mRes = results[1].status === 'fulfilled' ? results[1].value : null;
    } catch {
      wRes = null;
    }

    if (!wRes || !wRes.ok) {
      return json({ error: 'WEATHER_UNAVAILABLE', message: 'Unable to fetch Chétaïbi weather.' }, 502, request, env);
    }
    let w;
    let m = null;
    try {
      w = await wRes.json();
    } catch {
      return json({ error: 'WEATHER_UNAVAILABLE', message: 'Invalid weather upstream response.' }, 502, request, env);
    }
    if (mRes && mRes.ok) {
      try {
        m = await mRes.json();
      } catch {
        m = null;
      }
    }

    const cur = w.current || {};
    const mCur = m?.current || {};
    const waveH = typeof mCur.wave_height === 'number' ? mCur.wave_height : null;
    const waveP = typeof mCur.wave_period === 'number' ? mCur.wave_period : null;
    const seaTemp = typeof mCur.sea_surface_temperature === 'number' ? mCur.sea_surface_temperature : null;
    const windSpd = typeof cur.wind_speed_10m === 'number' ? cur.wind_speed_10m : 0;
    const gusts = typeof cur.wind_gusts_10m === 'number' ? cur.wind_gusts_10m : 0;
    const code = typeof cur.weather_code === 'number' ? cur.weather_code : 0;
    const stormy = code >= 95 || (code >= 63 && code <= 67) || (code >= 81 && code <= 82);
    const rainy = code >= 51 && code <= 82;

    // Determine Algeria local month/day from current weather timestamp (timezone=Africa/Algiers)
    const curDatePart = String(cur.time || '').slice(0, 10);
    const parts = curDatePart.split('-').map((n) => Number.parseInt(n, 10));
    const month = parts.length === 3 && !Number.isNaN(parts[1]) ? parts[1] : new Date().getUTCMonth() + 1;
    const day = parts.length === 3 && !Number.isNaN(parts[2]) ? parts[2] : new Date().getUTCDate();

    // Official Chétaïbi swimming season: June 2 -> September 30
    const isSummerSeason = (month === 6 && day >= 2) || (month >= 7 && month <= 9);
    const isShoulderSeason = month === 5 || (month === 6 && day === 1) || month === 10;
    const seasonId = isSummerSeason ? 'summer' : (isShoulderSeason ? 'shoulder' : 'off_season');

    const season = {
      id: seasonId,
      is_swimming_season: isSummerSeason,
      label_ar: isSummerSeason
        ? 'موسم الاصطياف الرسمي (2 جوان – 30 سبتمبر)'
        : isShoulderSeason
          ? 'فترة انتقالية · خارج الحراسة الرسمية'
          : 'خارج موسم السباحة المحروسة',
      label_fr: isSummerSeason
        ? 'Saison estivale officielle (2 juin – 30 sept.)'
        : isShoulderSeason
          ? 'Inter-saison · plages non surveillées'
          : 'Hors saison balnéaire surveillée',
      dates_ar: '2 جوان – 30 سبتمبر',
      dates_fr: '2 juin – 30 septembre',
    };

    const isRoughSea = stormy || (waveH != null && waveH >= 1.5) || windSpd >= 35 || gusts >= 55;
    const isModerateSea = (waveH != null && waveH >= 0.9) || windSpd >= 24 || gusts >= 40;
    const isLightChop = (waveH != null && waveH >= 0.5) || windSpd >= 16;

    let level = 'safe';
    let labelAr = '';
    let labelFr = '';
    let adviceAr = '';
    let adviceFr = '';

    if (isSummerSeason) {
      if (isRoughSea) {
        level = 'dangerous';
        labelAr = 'بحر هائج — السباحة غير منصوح بها';
        labelFr = 'Mer agitée — baignade déconseillée';
        adviceAr = 'أمواج عالية أو رياح قوية قد تسبب تيارات خطرة. التزم بالراية الحمراء وتعليمات الحماية المدنية.';
        adviceFr = 'Vagues fortes ou vent violent. Respectez le drapeau rouge et les maîtres-nageurs.';
      } else if (isModerateSea) {
        level = 'rough';
        labelAr = 'متموّج — حذر شديد عند السباحة';
        labelFr = 'Mer formée — grande prudence';
        adviceAr = 'البحر متموّج وغير مناسب للأطفال. يُنصح بالاكتفاء بالشواطئ المحروسة ومراقبة الراية.';
        adviceFr = 'Mer agitée, déconseillée aux enfants. Restez dans les zones surveillées.';
      } else if (isLightChop) {
        level = 'caution';
        labelAr = 'معتدل — سباحة بحذر';
        labelFr = 'Mer modérée — vigilance';
        adviceAr = 'تموجات خفيفة إلى متوسطة؛ اختر الخليج الغربي أو الرمال الذهبية والتزم برايات الحراسة.';
        adviceFr = 'Légère houle : privilégiez les plages surveillées.';
      } else {
        level = 'safe';
        labelAr = 'مناسب وهادئ للسباحة';
        labelFr = 'Mer calme — propice à la baignade';
        adviceAr = 'ظروف مثالية للسباحة في شطايبي. لا تنسَ الواقي الشمسي واحترام رايات الحراسة البحرية.';
        adviceFr = 'Conditions idéales à Chétaïbi. Pensez à la protection solaire et aux drapeaux.';
      }
    } else if (isShoulderSeason) {
      if (isRoughSea) {
        level = 'dangerous';
        labelAr = 'تحذير بحري — رياح وأمواج قوية';
        labelFr = 'Alerte mer — vagues et vent forts';
        adviceAr = 'لا توجد حراسة بحرية رسمية (الموسم يبدأ 2 جوان). ابتعد عن الصخور والأرصفة المكشوفة.';
        adviceFr = 'Plages non surveillées (saison dès le 2 juin). Évitez rochers et jetées.';
      } else if (isModerateSea) {
        level = 'rough';
        labelAr = 'بحر متموّج · خارج الحراسة الرسمية';
        labelFr = 'Mer agitée · hors surveillance';
        adviceAr = 'موسم السباحة الرسمي يبدأ 2 جوان؛ يُنصح بالتنزّه الساحلي فقط مع أخذ الحيطة.';
        adviceFr = 'La saison officielle débute le 2 juin ; privilégiez la promenade côtière.';
      } else {
        level = 'caution';
        labelAr = seaTemp != null && seaTemp < 20
          ? `مياه باردة نسبياً (${Math.round(seaTemp)}°) · بلا حراسة رسمية`
          : 'مناسب للتنزّه · بلا حراسة رسمية';
        labelFr = seaTemp != null && seaTemp < 20
          ? `Eau fraîche (${Math.round(seaTemp)}°) · sans surveillance`
          : 'Idéal promenade · sans surveillance';
        adviceAr = 'قبل 2 جوان أو بعد سبتمبر لا توجد حراسة على الشواطئ. استمتع بالجو الساحلي والمسارات.';
        adviceFr = 'Hors période 2 juin–30 sept., aucune surveillance active. Profitez des paysages.';
      }
    } else {
      // Off-season (Nov–Apr): NEVER frame as swimming advice — focus on coastal walk, cliff safety, wind & sea view!
      if (isRoughSea) {
        level = 'dangerous';
        labelAr = 'تحذير بحري · رياح وأمواج عالية';
        labelFr = 'Alerte côtière · houle et vent forts';
        adviceAr = 'خارج موسم السباحة. يُنصح بالابتعاد عن الصخور الساحلية وأرصفة الميناء وتأجيل القوارب الصغيرة.';
        adviceFr = 'Hors saison balnéaire. Éloignez-vous des rochers et jetées ; sorties bateau déconseillées.';
      } else if (rainy) {
        level = 'rough';
        labelAr = 'طقس ماطر · خارج موسم السباحة';
        labelFr = 'Temps pluvieux · hors saison';
        adviceAr = 'الأمطار تجعل مسالك غابة إيدوغ والشواطئ الصخرية زلقة؛ يُنصح بالحذر عند التنقّل.';
        adviceFr = 'Sentiers d’Edough et rochers glissants avec la pluie ; soyez prudents.';
      } else if (isModerateSea) {
        level = 'caution';
        labelAr = 'أجواء عاصفة نسبياً للتنزّه';
        labelFr = 'Vent présent sur la côte';
        adviceAr = 'خارج موسم السباحة (يبدأ 2 جوان). مناسب للمشاهدة من بعيد مع لباس دافئ وحذر قرب الأمواج.';
        adviceFr = 'Hors saison (dès le 2 juin). Privilégiez les points de vue abrités.';
      } else {
        level = 'safe';
        labelAr = 'أجواء هادئة ومثالية للتنزّه الساحلي';
        labelFr = 'Idéal pour une balade côtière';
        adviceAr = 'خارج موسم السباحة المحروسة (2 جوان – 30 سبتمبر). يوم جميل للمشي قرب الميناء وغابات إيدوغ.';
        adviceFr = 'Hors saison balnéaire (2 juin–30 sept.). Belle journée pour le port et l’Edough.';
      }
    }

    // Boating & traditional fishing advisory (valuable for Chétaïbi's fishing port)
    let boatingLevel = 'safe';
    let boatingAr = 'ملائم للصيد والقوارب الصغيرة';
    let boatingFr = 'Favorable à la pêche côtière';
    if (stormy || (waveH != null && waveH >= 1.3) || windSpd >= 30 || gusts >= 50) {
      boatingLevel = 'dangerous';
      boatingAr = 'غير ملائم للصيد التقليدي والإبحار';
      boatingFr = 'Sorties en mer déconseillées';
    } else if ((waveH != null && waveH >= 0.7) || windSpd >= 20 || (waveP != null && waveP >= 9)) {
      boatingLevel = 'caution';
      boatingAr = 'إبحار بحذر (مراقبة الهبّات والأمواج)';
      boatingFr = 'Navigation prudente recommandée';
    }
    const boatingAdvice = { level: boatingLevel, label_ar: boatingAr, label_fr: boatingFr };

    // Align next 24 hourly samples starting from current local hour
    const hTimes = w.hourly?.time || [];
    const curHourPrefix = String(cur.time || '').slice(0, 13);
    let startIdx = hTimes.findIndex((t) => String(t).slice(0, 13) === curHourPrefix);
    if (startIdx < 0) startIdx = 0;

    const mTimes = m?.hourly?.time || [];
    const mMap = new Map();
    for (let i = 0; i < mTimes.length; i++) {
      mMap.set(String(mTimes[i]).slice(0, 13), {
        wave_height: m.hourly.wave_height?.[i] ?? null,
        wave_direction: m.hourly.wave_direction?.[i] ?? null,
        sea_surface_temperature: m.hourly.sea_surface_temperature?.[i] ?? null,
      });
    }

    const hourly = [];
    for (let i = startIdx; i < Math.min(startIdx + 24, hTimes.length); i++) {
      const ts = String(hTimes[i]);
      const mk = mMap.get(ts.slice(0, 13)) || {};
      hourly.push({
        time: ts,
        temperature: w.hourly.temperature_2m?.[i] ?? null,
        weather_code: w.hourly.weather_code?.[i] ?? 0,
        wind_speed: w.hourly.wind_speed_10m?.[i] ?? null,
        wind_direction: w.hourly.wind_direction_10m?.[i] ?? null,
        precip_probability: w.hourly.precipitation_probability?.[i] ?? 0,
        wave_height: mk.wave_height ?? null,
        wave_direction: mk.wave_direction ?? null,
        sea_temp: mk.sea_surface_temperature ?? null,
      });
    }

    // Best calm window in next 18 hours
    let bestWindowAr = '';
    let bestWindowFr = '';
    if (hourly.length > 2) {
      const candidates = hourly.slice(1, Math.min(18, hourly.length));
      let best = candidates[0];
      let bestScore = Infinity;
      for (const h of candidates) {
        const wScore = (h.wind_speed ?? 20) + (h.wave_height ?? 1) * 18 + (h.precip_probability ?? 0) * 0.6;
        if (wScore < bestScore) {
          bestScore = wScore;
          best = h;
        }
      }
      const hh = String(best.time || '').split('T')[1]?.slice(0, 5) || '';
      if (hh) {
        bestWindowAr = `أهدأ فترة متوقعة: ${hh}`;
        bestWindowFr = `Créneau calme : ${hh}`;
      }
    }

    const dTimes = w.daily?.time || [];
    const daily = dTimes.map((date, i) => ({
      date,
      weather_code: w.daily.weather_code?.[i] ?? 0,
      temp_max: w.daily.temperature_2m_max?.[i] ?? null,
      temp_min: w.daily.temperature_2m_min?.[i] ?? null,
      sunrise: w.daily.sunrise?.[i] ?? null,
      sunset: w.daily.sunset?.[i] ?? null,
      uv_max: w.daily.uv_index_max?.[i] ?? null,
      precip_probability_max: w.daily.precipitation_probability_max?.[i] ?? 0,
      wind_speed_max: w.daily.wind_speed_10m_max?.[i] ?? null,
    }));

    const payload = {
      location: {
        name_ar: 'شطايبي',
        name_fr: 'Chétaïbi',
        wilaya_ar: 'عنابة',
        wilaya_fr: 'Annaba',
        latitude: 37.0681,
        longitude: 7.3814,
      },
      season,
      current: {
        time: cur.time || new Date().toISOString(),
        temperature: cur.temperature_2m ?? null,
        apparent_temperature: cur.apparent_temperature ?? null,
        humidity: cur.relative_humidity_2m ?? null,
        is_day: cur.is_day === 1,
        precipitation: cur.precipitation ?? 0,
        weather_code: code,
        cloud_cover: cur.cloud_cover ?? 0,
        wind_speed: windSpd,
        wind_direction: cur.wind_direction_10m ?? 0,
        wind_gusts: gusts,
        pressure: cur.surface_pressure ?? null,
      },
      marine: {
        wave_height: waveH,
        wave_direction: mCur.wave_direction ?? null,
        wave_period: waveP,
        sea_surface_temperature: seaTemp,
        swell_wave_height: mCur.swell_wave_height ?? null,
        swell_wave_period: mCur.swell_wave_period ?? null,
      },
      sea_advice: {
        level,
        label_ar: labelAr,
        label_fr: labelFr,
        advice_ar: adviceAr,
        advice_fr: adviceFr,
      },
      boating_advice: boatingAdvice,
      best_window_ar: bestWindowAr,
      best_window_fr: bestWindowFr,
      hourly,
      daily,
      fetched_at: new Date().toISOString(),
    };

    const baseWeatherHeaders = {
      'Content-Type': 'application/json; charset=utf-8',
      'Cache-Control': 'public, max-age=900',
      ...BASE_SECURITY_HEADERS,
    };
    const bodyStr = JSON.stringify(payload);
    if (cache) {
      await cache.put(cacheKey, new Response(bodyStr, { status: 200, headers: baseWeatherHeaders }));
    }
    return new Response(bodyStr, {
      status: 200,
      headers: {
        ...baseWeatherHeaders,
        ...corsHeaders(request, env),
      },
    });
  }

  if (method === 'GET' && path === '/api/v1/sync') {
    const sinceVersion = Math.max(0, Number.parseInt(url.searchParams.get('sinceVersion') || '0', 10) || 0);
    const [
      meta,
      mediaMap,
      { results: categories },
      { results: placesRows },
      { results: itineraries },
      { results: stops },
      { results: events },
      { results: emergency },
      { results: history },
      muniProfile,
      { results: mayors },
      { results: archivePhotos },
      { results: thenAndNow },
      { results: announcements },
      { results: directoryItems },
      { results: onboardingSlides },
    ] = await Promise.all([
      getCurrentVersion(db),
      getMediaMap(db),
      db.prepare('SELECT * FROM categories WHERE version > ? ORDER BY sort_order ASC').bind(sinceVersion).all(),
      db
        .prepare(`
          SELECT p.*,
            COALESCE(AVG(CASE WHEN r.status = 'approved' THEN r.rating END), 0) AS avg_rating,
            COUNT(CASE WHEN r.status = 'approved' THEN 1 END) AS review_count
          FROM places p
          LEFT JOIN reviews r ON r.place_id = p.id
          WHERE p.version > ? AND (? > 0 OR p.is_published = 1 OR p.deleted_at IS NOT NULL)
          GROUP BY p.id
          ORDER BY p.version ASC
        `)
        .bind(sinceVersion, sinceVersion)
        .all(),
      db.prepare('SELECT * FROM itineraries WHERE version > ? AND (? > 0 OR is_published = 1 OR deleted_at IS NOT NULL)').bind(sinceVersion, sinceVersion).all(),
      db.prepare('SELECT * FROM itinerary_stops ORDER BY stop_order ASC').all(),
      db.prepare('SELECT * FROM events WHERE version > ? AND (? > 0 OR is_published = 1 OR deleted_at IS NOT NULL)').bind(sinceVersion, sinceVersion).all(),
      db.prepare('SELECT * FROM emergency_contacts WHERE version > ?').bind(sinceVersion).all(),
      db.prepare('SELECT * FROM history_entries WHERE version > ? ORDER BY sort_order ASC').bind(sinceVersion).all(),
      db.prepare('SELECT * FROM municipality_profile WHERE id = ? AND version > ?').bind('apc-chetaibi', sinceVersion).first(),
      db.prepare('SELECT * FROM mayors WHERE version > ? ORDER BY is_current DESC, sort_order DESC').bind(sinceVersion).all(),
      db.prepare('SELECT * FROM archive_photos WHERE version > ? ORDER BY sort_order ASC').bind(sinceVersion).all(),
      db.prepare('SELECT * FROM then_and_now WHERE version > ? ORDER BY sort_order ASC').bind(sinceVersion).all(),
      db.prepare('SELECT * FROM announcements WHERE version > ? ORDER BY sort_order DESC, created_at DESC').bind(sinceVersion).all(),
      db.prepare('SELECT * FROM directory_items WHERE version > ? ORDER BY sort_order ASC, id ASC').bind(sinceVersion).all(),
      db.prepare('SELECT * FROM onboarding_slides WHERE version > ? ORDER BY sort_order ASC, id ASC').bind(sinceVersion).all(),
    ]);
    const stopMap = new Map();
    for (const s of stops || []) {
      if (!stopMap.has(s.itinerary_id)) stopMap.set(s.itinerary_id, []);
      stopMap.get(s.itinerary_id).push(s);
    }
    return json(
      {
        latest_version: meta.global_version,
        since_version: sinceVersion,
        server_time: new Date().toISOString(),
        categories: categories || [],
        places: (placesRows || []).map((r) => mapPlace(r, mediaMap.get(r.id) || [])),
        itineraries: (itineraries || []).map((it) => ({
          ...it,
          is_published: Boolean(it.is_published),
          stops: stopMap.get(it.id) || [],
        })),
        events: (events || []).map((e) => ({ ...e, is_published: Boolean(e.is_published) })),
        emergency_contacts: emergency || [],
        history_entries: history || [],
        municipality_profile: mapMunicipality(muniProfile),
        mayors: (mayors || []).map((m) => ({ ...m, is_dec: Boolean(m.is_dec), is_current: Boolean(m.is_current) })),
        archive_photos: archivePhotos || [],
        then_and_now: thenAndNow || [],
        announcements: (announcements || []).map(mapAnnouncement),
        directory_items: (directoryItems || []).map((d) => ({ ...d, is_published: Boolean(d.is_published) })),
        onboarding_slides: (onboardingSlides || []).map((s) => ({ ...s, is_published: Boolean(s.is_published) })),
      },
      200,
      request
    );
  }

  // --- AUTH ---
  if (method === 'POST' && path === '/api/v1/auth/login') {
    const parsed = await readJsonBody(request);
    if (!parsed.ok) return json({ error: 'INVALID_JSON', message: parsed.error }, 400, request, env);
    const v = validateLogin(parsed.data);
    if (!v.ok) return validateErrorResponse(v.issues, request);
    const email = v.data.email.toLowerCase();
    const ip = getClientIp(request);

    // D1-backed lockout by BOTH email (10/15m) and IP (20/15m)
    const since = new Date(Date.now() - 15 * 60 * 1000).toISOString();
    const [failedEmailRow, failedIpRow] = await Promise.all([
      db
        .prepare("SELECT COUNT(*) AS c FROM audit_logs WHERE action = 'LOGIN_FAILED' AND actor_email = ? AND created_at > ?")
        .bind(email, since)
        .first(),
      db
        .prepare("SELECT COUNT(*) AS c FROM audit_logs WHERE action = 'LOGIN_FAILED' AND entity_id = ? AND created_at > ?")
        .bind(ip, since)
        .first(),
    ]);
    if ((failedEmailRow?.c || 0) >= 10 || (failedIpRow?.c || 0) >= 20) {
      return json({ error: 'RATE_LIMITED', message: 'Too many failed login attempts. Try again in 15 minutes.' }, 429, request, env);
    }

    const user = await db.prepare('SELECT * FROM users WHERE email = ?').bind(email).first();
    let passOk = false;
    if (user && user.is_active) {
      passOk = await verifyPassword(v.data.password, user.password_hash);
    } else {
      await burnDummyPasswordCheck(v.data.password);
    }
    if (!user || !user.is_active || !passOk) {
      await writeAuditLog(db, { id: null, email }, 'LOGIN_FAILED', 'auth', ip, {});
      return json({ error: 'INVALID_CREDENTIALS', message: 'Invalid email or password.' }, 401, request, env);
    }

    const token = await signJwt({ sub: user.id, role: user.role, email: user.email }, env.JWT_SECRET);
    await writeAuditLog(db, user, 'LOGIN_SUCCESS', 'auth', user.id, { role: user.role });
    return json(
      {
        token,
        expires_in: getJwtExpiresLabel(),
        user: {
          id: user.id,
          email: user.email,
          full_name: user.full_name,
          role: user.role,
        },
      },
      200,
      request,
      env
    );
  }

  if (method === 'GET' && path === '/api/v1/auth/me') {
    const auth = await authenticate(request, env);
    if (!auth.ok) return auth.response;
    return json({ user: auth.user }, 200, request, env);
  }

  // --- COMMUNITY --- (supports both canonical /community/* and legacy short aliases used by earlier APK builds)
  if (method === 'POST' && (path === '/api/v1/community/reviews' || path === '/api/v1/reviews')) {
    const ip = getClientIp(request);
    const submitSince = new Date(Date.now() - 10 * 60 * 1000).toISOString();
    const recentCount = await db
      .prepare("SELECT COUNT(*) AS c FROM audit_logs WHERE action = 'PUBLIC_SUBMIT' AND entity_id = ? AND created_at > ?")
      .bind(ip, submitSince)
      .first();
    if ((recentCount?.c || 0) >= 20) {
      return json({ error: 'RATE_LIMITED', message: 'Too many submissions. Please try again shortly.' }, 429, request, env);
    }
    const parsed = await readJsonBody(request);
    if (!parsed.ok) return json({ error: 'INVALID_JSON', message: parsed.error }, 400, request, env);
    const v = validateReviewCreate(parsed.data);
    if (!v.ok) return validateErrorResponse(v.issues, request);
    const data = v.data;

    const place = await db
      .prepare('SELECT id FROM places WHERE id = ? AND is_published = 1 AND deleted_at IS NULL')
      .bind(data.place_id)
      .first();
    if (!place) return json({ error: 'PLACE_NOT_FOUND', message: 'Place does not exist.' }, 404, request, env);

    if (data.client_uuid) {
      const existing = await db.prepare('SELECT id, status FROM reviews WHERE client_uuid = ?').bind(data.client_uuid).first();
      if (existing) return json({ id: existing.id, status: existing.status, deduplicated: true }, 200, request, env);
    }

    const id = crypto.randomUUID();
    const now = new Date().toISOString();
    await db.batch([
      db
        .prepare("INSERT INTO reviews (id, place_id, author_name, rating, comment, status, client_uuid, created_at) VALUES (?, ?, ?, ?, ?, 'pending', ?, ?)")
        .bind(id, data.place_id, data.author_name, data.rating, data.comment, data.client_uuid || null, now),
      auditStmt(db, { id: null, email: 'public' }, 'PUBLIC_SUBMIT', 'review', ip, { review_id: id }),
    ]);
    return json({ id, status: 'pending', message: 'Review submitted and awaiting moderation.' }, 201, request, env);
  }

  if (method === 'POST' && (path === '/api/v1/community/reports' || path === '/api/v1/reports')) {
    const ip = getClientIp(request);
    const submitSince = new Date(Date.now() - 10 * 60 * 1000).toISOString();
    const recentCount = await db
      .prepare("SELECT COUNT(*) AS c FROM audit_logs WHERE action = 'PUBLIC_SUBMIT' AND entity_id = ? AND created_at > ?")
      .bind(ip, submitSince)
      .first();
    if ((recentCount?.c || 0) >= 20) {
      return json({ error: 'RATE_LIMITED', message: 'Too many submissions. Please try again shortly.' }, 429, request, env);
    }
    const parsed = await readJsonBody(request);
    if (!parsed.ok) return json({ error: 'INVALID_JSON', message: parsed.error }, 400, request, env);
    const v = validateReportCreate(parsed.data);
    if (!v.ok) return validateErrorResponse(v.issues, request);
    const data = v.data;

    if (data.place_id) {
      const place = await db.prepare('SELECT id FROM places WHERE id = ? AND deleted_at IS NULL').bind(data.place_id).first();
      if (!place) return json({ error: 'PLACE_NOT_FOUND', message: 'Referenced place does not exist.' }, 404, request, env);
    }

    if (data.client_uuid) {
      const existing = await db.prepare('SELECT id, status FROM community_reports WHERE client_uuid = ?').bind(data.client_uuid).first();
      if (existing) return json({ id: existing.id, status: existing.status, deduplicated: true }, 200, request, env);
    }

    const id = crypto.randomUUID();
    const now = new Date().toISOString();
    await db.batch([
      db
        .prepare(`
          INSERT INTO community_reports (
            id, report_type, place_id, title, details, reporter_contact,
            latitude, longitude, status, admin_note, client_uuid, created_at, updated_at
          ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'open', '', ?, ?, ?)
        `)
        .bind(
          id,
          data.report_type,
          data.place_id || null,
          data.title,
          data.details,
          data.reporter_contact || '',
          data.latitude ?? null,
          data.longitude ?? null,
          data.client_uuid || null,
          now,
          now
        ),
      auditStmt(db, { id: null, email: 'public' }, 'PUBLIC_SUBMIT', 'report', ip, { report_id: id }),
    ]);
    return json({ id, status: 'open', message: 'Report received and queued for review.' }, 201, request, env);
  }

  // --- ADMIN (Protected) ---
  if (path.startsWith('/api/v1/admin/')) {
    const auth = await authenticate(request, env);
    if (!auth.ok) return auth.response;
    const user = auth.user;

    if (method === 'GET' && path === '/api/v1/admin/stats') {
      const [
        meta,
        totalPlaces,
        publishedPlaces,
        pendingCheckPlaces,
        totalItineraries,
        totalEvents,
        pendingReviews,
        openReports,
        activeUsers,
        totalMedia,
        byCategoryRes,
        byVerificationRes,
      ] = await Promise.all([
        getCurrentVersion(db),
        db.prepare('SELECT COUNT(*) AS c FROM places WHERE deleted_at IS NULL').first(),
        db.prepare('SELECT COUNT(*) AS c FROM places WHERE is_published = 1 AND deleted_at IS NULL').first(),
        db.prepare("SELECT COUNT(*) AS c FROM places WHERE verification_status != 'verified' AND deleted_at IS NULL").first(),
        db.prepare('SELECT COUNT(*) AS c FROM itineraries WHERE deleted_at IS NULL').first(),
        db.prepare('SELECT COUNT(*) AS c FROM events WHERE deleted_at IS NULL').first(),
        db.prepare("SELECT COUNT(*) AS c FROM reviews WHERE status = 'pending'").first(),
        db.prepare("SELECT COUNT(*) AS c FROM community_reports WHERE status IN ('open', 'in_review')").first(),
        db.prepare('SELECT COUNT(*) AS c FROM users WHERE is_active = 1').first(),
        db.prepare('SELECT COUNT(*) AS c FROM place_media').first(),
        db
          .prepare(`
            SELECT c.id, c.slug, c.name_ar, c.name_fr, COUNT(p.id) AS count
            FROM categories c
            LEFT JOIN places p ON p.category_id = c.id AND p.deleted_at IS NULL
            GROUP BY c.id
            ORDER BY c.sort_order ASC
          `)
          .all(),
        db
          .prepare('SELECT verification_status AS status, COUNT(*) AS count FROM places WHERE deleted_at IS NULL GROUP BY verification_status')
          .all(),
      ]);

      return json(
        {
          sync: meta,
          counts: {
            totalPlaces: totalPlaces?.c || 0,
            publishedPlaces: publishedPlaces?.c || 0,
            pendingCheckPlaces: pendingCheckPlaces?.c || 0,
            totalItineraries: totalItineraries?.c || 0,
            totalEvents: totalEvents?.c || 0,
            pendingReviews: pendingReviews?.c || 0,
            openReports: openReports?.c || 0,
            activeUsers: activeUsers?.c || 0,
            totalMedia: totalMedia?.c || 0,
          },
          byCategory: byCategoryRes.results || [],
          byVerification: byVerificationRes.results || [],
        },
        200,
        request
      );
    }

    if (method === 'POST' && path === '/api/v1/admin/upload') {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const up = await handleImageUpload(request, env);
      if (!up.ok) return json(up.body, up.status, request);
      await writeAuditLog(db, user, 'UPLOAD_IMAGE', 'media', up.filename, { size: up.size, mimetype: up.contentType });
      return json({ url: up.url, filename: up.filename, size: up.size }, 201, request);
    }

    const coverMatch = path.match(/^\/api\/v1\/admin\/places\/([^/]+)\/cover$/);
    if (method === 'POST' && coverMatch) {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const placeId = safeDecodeParam(coverMatch[1]);
      if (!placeId) return json({ error: 'INVALID_PARAM', message: 'Invalid URL parameter.' }, 400, request, env);
      const existing = await db.prepare('SELECT id, slug, image_url FROM places WHERE id = ? AND deleted_at IS NULL').bind(placeId).first();
      if (!existing) return json({ error: 'NOT_FOUND', message: 'Place not found.' }, 404, request);
      const up = await handleImageUpload(request, env);
      if (!up.ok) return json(up.body, up.status, request);
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db.prepare('UPDATE places SET image_url = ?, version = ?, updated_at = ? WHERE id = ?').bind(up.url, version, updatedAt, placeId),
        auditStmt(db, user, 'UPLOAD_PLACE_COVER', 'place', placeId, { url: up.url, size: up.size, version }),
      ]);
      if (existing.image_url && existing.image_url !== up.url) {
        await deleteR2IfUnused(db, env, [existing.image_url]);
      }
      const item = await getPlaceWithMedia(db, placeId);
      return json({ url: up.url, item }, 201, request);
    }

    const mediaAddMatch = path.match(/^\/api\/v1\/admin\/places\/([^/]+)\/media$/);
    if (method === 'POST' && mediaAddMatch) {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const placeId = safeDecodeParam(mediaAddMatch[1]);
      if (!placeId) return json({ error: 'INVALID_PARAM', message: 'Invalid URL parameter.' }, 400, request, env);
      const existing = await db.prepare('SELECT id FROM places WHERE id = ? AND deleted_at IS NULL').bind(placeId).first();
      if (!existing) return json({ error: 'NOT_FOUND', message: 'Place not found.' }, 404, request);
      const up = await handleImageUpload(request, env);
      if (!up.ok) return json(up.body, up.status, request);
      const captionAr = String(up.form.get('caption_ar') || '').slice(0, 200);
      const captionFr = String(up.form.get('caption_fr') || '').slice(0, 200);
      const licenseNote = String(up.form.get('license_note') || '').slice(0, 200);
      const mediaId = `med-${crypto.randomUUID().slice(0, 8)}`;
      const { version, updatedAt } = await bumpSyncVersion(db);
      const countRow = await db.prepare('SELECT COUNT(*) AS c FROM place_media WHERE place_id = ?').bind(placeId).first();
      await db.batch([
        db
          .prepare('INSERT INTO place_media (id, place_id, url, caption_ar, caption_fr, license_note, sort_order, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)')
          .bind(mediaId, placeId, up.url, captionAr, captionFr, licenseNote, (countRow?.c || 0) + 1, updatedAt),
        db.prepare('UPDATE places SET version = ?, updated_at = ? WHERE id = ?').bind(version, updatedAt, placeId),
        auditStmt(db, user, 'ADD_PLACE_MEDIA', 'place_media', mediaId, { place_id: placeId, url: up.url, version }),
      ]);
      return json(
        { item: { id: mediaId, place_id: placeId, url: up.url, caption_ar: captionAr, caption_fr: captionFr, license_note: licenseNote } },
        201,
        request
      );
    }

    const mediaDelMatch = path.match(/^\/api\/v1\/admin\/media\/([^/]+)$/);
    if (method === 'DELETE' && mediaDelMatch) {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const mediaId = safeDecodeParam(mediaDelMatch[1]);
      if (!mediaId) return json({ error: 'INVALID_PARAM', message: 'Invalid URL parameter.' }, 400, request, env);
      const row = await db.prepare('SELECT id, place_id, url FROM place_media WHERE id = ?').bind(mediaId).first();
      if (!row) return json({ error: 'NOT_FOUND', message: 'Media not found.' }, 404, request);
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db.prepare('DELETE FROM place_media WHERE id = ?').bind(mediaId),
        db.prepare('UPDATE places SET version = ?, updated_at = ? WHERE id = ?').bind(version, updatedAt, row.place_id),
        auditStmt(db, user, 'DELETE_PLACE_MEDIA', 'place_media', mediaId, { place_id: row.place_id, url: row.url, version }),
      ]);
      await deleteR2IfUnused(db, env, [row.url]);
      return json({ ok: true, id: mediaId }, 200, request);
    }

    const setPrimaryMatch = path.match(/^\/api\/v1\/admin\/places\/([^/]+)\/media\/([^/]+)\/set-primary$/);
    if (method === 'POST' && setPrimaryMatch) {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const placeId = safeDecodeParam(setPrimaryMatch[1]);
      const mediaId = safeDecodeParam(setPrimaryMatch[2]);
      if (!placeId || !mediaId) return json({ error: 'INVALID_PARAM', message: 'Invalid URL parameter.' }, 400, request, env);
      const place = await db.prepare('SELECT id, image_url FROM places WHERE id = ? AND deleted_at IS NULL').bind(placeId).first();
      if (!place) return json({ error: 'NOT_FOUND', message: 'Place not found.' }, 404, request);
      const media = await db.prepare('SELECT id, url FROM place_media WHERE id = ? AND place_id = ?').bind(mediaId, placeId).first();
      if (!media) return json({ error: 'NOT_FOUND', message: 'Media not found.' }, 404, request);
      const { version, updatedAt } = await bumpSyncVersion(db);
      const stmts = [
        db.prepare('UPDATE places SET image_url = ?, version = ?, updated_at = ? WHERE id = ?').bind(media.url, version, updatedAt, placeId),
        db.prepare('DELETE FROM place_media WHERE id = ?').bind(mediaId),
      ];
      const oldCover = typeof place.image_url === 'string' ? place.image_url.trim() : '';
      if (oldCover && oldCover !== media.url) {
        const existsOld = await db.prepare('SELECT id FROM place_media WHERE place_id = ? AND url = ?').bind(placeId, oldCover).first();
        if (!existsOld) {
          const oldMediaId = `med-${crypto.randomUUID().slice(0, 8)}`;
          stmts.push(
            db
              .prepare('INSERT INTO place_media (id, place_id, url, caption_ar, caption_fr, license_note, sort_order, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)')
              .bind(oldMediaId, placeId, oldCover, '', '', '', 0, updatedAt)
          );
        }
      }
      stmts.push(auditStmt(db, user, 'SET_PLACE_PRIMARY_MEDIA', 'place', placeId, { media_id: mediaId, url: media.url, version }));
      await db.batch(stmts);
      const item = await getPlaceWithMedia(db, placeId);
      return json({ item }, 200, request);
    }

    const locMatch = path.match(/^\/api\/v1\/admin\/places\/([^/]+)\/location$/);
    if (method === 'PATCH' && locMatch) {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const placeId = safeDecodeParam(locMatch[1]);
      if (!placeId) return json({ error: 'INVALID_PARAM', message: 'Invalid URL parameter.' }, 400, request, env);
      const existing = await db.prepare('SELECT id FROM places WHERE id = ? AND deleted_at IS NULL').bind(placeId).first();
      if (!existing) return json({ error: 'NOT_FOUND', message: 'Place not found.' }, 404, request);
      const parsed = await readJsonBody(request);
      if (!parsed.ok) return json({ error: 'INVALID_JSON', message: parsed.error }, 400, request);
      const v = validateLocationPatch(parsed.data);
      if (!v.ok) return validateErrorResponse(v.issues, request);
      const { latitude, longitude, coordinates_verified } = v.data;
      const { version, updatedAt } = await bumpSyncVersion(db);
      const verifiedFlag = coordinates_verified ? 1 : 0;
      const nextVerification = coordinates_verified ? 'verified' : 'pending_field_check';
      await db.batch([
        db
          .prepare(`
            UPDATE places
            SET latitude = ?, longitude = ?, coordinates_verified = ?,
                verification_status = CASE WHEN verification_status = 'pending_field_check' AND ? = 1 THEN 'verified' ELSE verification_status END,
                version = ?, updated_at = ?
            WHERE id = ?
          `)
          .bind(latitude, longitude, verifiedFlag, verifiedFlag, version, updatedAt, placeId),
        auditStmt(db, user, 'UPDATE_PLACE_LOCATION', 'place', placeId, { latitude, longitude, nextVerification, version }),
      ]);
      const item = await getPlaceWithMedia(db, placeId);
      return json({ item }, 200, request);
    }

    if (method === 'GET' && path === '/api/v1/admin/places') {
      const [{ results: rows }, mediaMap] = await Promise.all([
        db
          .prepare(`
            SELECT p.*,
              COALESCE(AVG(CASE WHEN r.status = 'approved' THEN r.rating END), 0) AS avg_rating,
              COUNT(CASE WHEN r.status = 'approved' THEN 1 END) AS review_count
            FROM places p
            LEFT JOIN reviews r ON r.place_id = p.id
            WHERE p.deleted_at IS NULL
            GROUP BY p.id
            ORDER BY p.updated_at DESC
          `)
          .all(),
        getMediaMap(db),
      ]);
      return json({ items: (rows || []).map((r) => mapPlace(r, mediaMap.get(r.id) || [])) }, 200, request);
    }

    if (method === 'POST' && path === '/api/v1/admin/places') {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const parsed = await readJsonBody(request);
      if (!parsed.ok) return json({ error: 'INVALID_JSON', message: parsed.error }, 400, request);
      const v = validatePlace(parsed.data);
      if (!v.ok) return validateErrorResponse(v.issues, request);
      const d = v.data;
      const cat = await db.prepare('SELECT id FROM categories WHERE id = ?').bind(d.category_id).first();
      if (!cat) return json({ error: 'INVALID_CATEGORY', message: 'Category does not exist.' }, 400, request);
      const id = `plc-${crypto.randomUUID().slice(0, 8)}`;
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db
          .prepare(`
            INSERT INTO places (
              id, category_id, slug, name_ar, name_fr, summary_ar, summary_fr,
              description_ar, description_fr, tips_ar, tips_fr, latitude, longitude,
              coordinates_verified, access_difficulty, swimming_status, verification_status,
              source_note, phone, opening_hours, amenities_json, image_key, image_url,
              is_featured, is_published, version, created_by, created_at, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
          `)
          .bind(
            id, d.category_id, d.slug, d.name_ar, d.name_fr, d.summary_ar, d.summary_fr,
            d.description_ar, d.description_fr, d.tips_ar, d.tips_fr,
            d.latitude ?? null, d.longitude ?? null, d.coordinates_verified ? 1 : 0,
            d.access_difficulty, d.swimming_status, d.verification_status,
            d.source_note, d.phone, d.opening_hours, JSON.stringify(d.amenities || []),
            d.image_key, d.image_url, d.is_featured ? 1 : 0, d.is_published ? 1 : 0,
            version, user.id, updatedAt, updatedAt
          ),
        ...(d.media_urls || []).map((url, idx) =>
          db
            .prepare('INSERT INTO place_media (id, place_id, url, caption_ar, caption_fr, license_note, sort_order, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)')
            .bind(`med-${crypto.randomUUID().slice(0, 8)}`, id, url, '', '', '', idx + 1, updatedAt)
        ),
        auditStmt(db, user, 'CREATE_PLACE', 'place', id, { slug: d.slug, media_count: (d.media_urls || []).length, version }),
      ]);
      const item = await getPlaceWithMedia(db, id);
      return json({ item }, 201, request);
    }

    const adminPlaceMatch = path.match(/^\/api\/v1\/admin\/places\/([^/]+)$/);
    if (adminPlaceMatch && method === 'PUT') {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const placeId = safeDecodeParam(adminPlaceMatch[1]);
      if (!placeId) return json({ error: 'INVALID_PARAM', message: 'Invalid URL parameter.' }, 400, request, env);
      const existing = await db.prepare('SELECT id, image_url FROM places WHERE id = ? AND deleted_at IS NULL').bind(placeId).first();
      if (!existing) return json({ error: 'NOT_FOUND', message: 'Place not found.' }, 404, request);
      const parsed = await readJsonBody(request);
      if (!parsed.ok) return json({ error: 'INVALID_JSON', message: parsed.error }, 400, request);
      const v = validatePlace(parsed.data);
      if (!v.ok) return validateErrorResponse(v.issues, request);
      const d = v.data;
      const cat = await db.prepare('SELECT id FROM categories WHERE id = ?').bind(d.category_id).first();
      if (!cat) return json({ error: 'INVALID_CATEGORY', message: 'Category does not exist.' }, 400, request);
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db
          .prepare(`
            UPDATE places SET
              category_id = ?, slug = ?, name_ar = ?, name_fr = ?, summary_ar = ?, summary_fr = ?,
              description_ar = ?, description_fr = ?, tips_ar = ?, tips_fr = ?, latitude = ?, longitude = ?,
              coordinates_verified = ?, access_difficulty = ?, swimming_status = ?, verification_status = ?,
              source_note = ?, phone = ?, opening_hours = ?, amenities_json = ?, image_key = ?, image_url = ?,
              is_featured = ?, is_published = ?, version = ?, updated_at = ?
            WHERE id = ?
          `)
          .bind(
            d.category_id, d.slug, d.name_ar, d.name_fr, d.summary_ar, d.summary_fr,
            d.description_ar, d.description_fr, d.tips_ar, d.tips_fr,
            d.latitude ?? null, d.longitude ?? null, d.coordinates_verified ? 1 : 0,
            d.access_difficulty, d.swimming_status, d.verification_status,
            d.source_note, d.phone, d.opening_hours, JSON.stringify(d.amenities || []),
            d.image_key, d.image_url, d.is_featured ? 1 : 0, d.is_published ? 1 : 0,
            version, updatedAt, placeId
          ),
        auditStmt(db, user, 'UPDATE_PLACE', 'place', placeId, { slug: d.slug, version }),
      ]);
      if (existing.image_url && existing.image_url !== d.image_url) {
        await deleteR2IfUnused(db, env, [existing.image_url]);
      }
      const item = await getPlaceWithMedia(db, placeId);
      return json({ item }, 200, request);
    }

    if (adminPlaceMatch && method === 'DELETE') {
      const denied = requireRole(user, ['super_admin'], request);
      if (denied) return denied;
      const placeId = safeDecodeParam(adminPlaceMatch[1]);
      if (!placeId) return json({ error: 'INVALID_PARAM', message: 'Invalid URL parameter.' }, 400, request, env);
      const existing = await db.prepare('SELECT id, slug, image_url FROM places WHERE id = ? AND deleted_at IS NULL').bind(placeId).first();
      if (!existing) return json({ error: 'NOT_FOUND', message: 'Place not found.' }, 404, request);
      const { results: mediaRows } = await db.prepare('SELECT url FROM place_media WHERE place_id = ?').bind(placeId).all();
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db.prepare('DELETE FROM place_media WHERE place_id = ?').bind(placeId),
        db.prepare('UPDATE places SET deleted_at = ?, is_published = 0, version = ?, updated_at = ? WHERE id = ?').bind(updatedAt, version, updatedAt, placeId),
        auditStmt(db, user, 'DELETE_PLACE', 'place', placeId, { slug: existing.slug, version }),
      ]);
      await deleteR2IfUnused(db, env, [existing.image_url, ...(mediaRows || []).map((m) => m.url)]);
      return json({ ok: true, id: placeId }, 200, request);
    }

    // ITINERARIES
    if (method === 'GET' && path === '/api/v1/admin/itineraries') {
      const [{ results: items }, { results: stops }] = await Promise.all([
        db.prepare('SELECT * FROM itineraries WHERE deleted_at IS NULL ORDER BY updated_at DESC').all(),
        db.prepare('SELECT * FROM itinerary_stops ORDER BY stop_order ASC').all(),
      ]);
      const stopMap = new Map();
      for (const s of stops || []) {
        if (!stopMap.has(s.itinerary_id)) stopMap.set(s.itinerary_id, []);
        stopMap.get(s.itinerary_id).push(s);
      }
      return json({ items: (items || []).map((it) => ({ ...it, is_published: Boolean(it.is_published), stops: stopMap.get(it.id) || [] })) }, 200, request);
    }

    if (method === 'POST' && path === '/api/v1/admin/itineraries') {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const parsed = await readJsonBody(request);
      if (!parsed.ok) return json({ error: 'INVALID_JSON', message: parsed.error }, 400, request);
      const v = validateItinerary(parsed.data);
      if (!v.ok) return validateErrorResponse(v.issues, request);
      const d = v.data;
      if (d.stops.length > 0) {
        const uniquePlaceIds = [...new Set(d.stops.map((s) => s.place_id))];
        const placeholders = uniquePlaceIds.map(() => '?').join(',');
        const { results: foundPlaces } = await db
          .prepare(`SELECT id FROM places WHERE id IN (${placeholders}) AND deleted_at IS NULL`)
          .bind(...uniquePlaceIds)
          .all();
        if ((foundPlaces || []).length !== uniquePlaceIds.length) {
          return json({ error: 'INVALID_PLACE_REF', message: 'One or more itinerary stop places do not exist.' }, 400, request, env);
        }
      }
      const id = `itn-${crypto.randomUUID().slice(0, 8)}`;
      const { version, updatedAt } = await bumpSyncVersion(db);
      const stmts = [
        db
          .prepare(`
            INSERT INTO itineraries (
              id, title_ar, title_fr, summary_ar, summary_fr, distance_km,
              duration_minutes, difficulty, image_key, image_url, is_published, version, created_at, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
          `)
          .bind(id, d.title_ar, d.title_fr, d.summary_ar, d.summary_fr, d.distance_km, d.duration_minutes, d.difficulty, d.image_key, d.image_url || '', d.is_published ? 1 : 0, version, updatedAt, updatedAt),
        ...d.stops.map((s) =>
          db
            .prepare('INSERT INTO itinerary_stops (id, itinerary_id, place_id, stop_order, note_ar, note_fr) VALUES (?, ?, ?, ?, ?, ?)')
            .bind(`stp-${crypto.randomUUID().slice(0, 8)}`, id, s.place_id, s.stop_order, s.note_ar, s.note_fr)
        ),
        auditStmt(db, user, 'CREATE_ITINERARY', 'itinerary', id, { version }),
      ];
      await db.batch(stmts);
      const saved = await db.prepare('SELECT * FROM itineraries WHERE id = ?').bind(id).first();
      const { results: savedStops } = await db.prepare('SELECT * FROM itinerary_stops WHERE itinerary_id = ? ORDER BY stop_order ASC').bind(id).all();
      return json({ item: { ...saved, is_published: Boolean(saved.is_published), stops: savedStops || [] } }, 201, request);
    }

    const itnMatch = path.match(/^\/api\/v1\/admin\/itineraries\/([^/]+)$/);
    if (method === 'PUT' && itnMatch) {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const id = safeDecodeParam(itnMatch[1]);
      if (!id) return json({ error: 'INVALID_PARAM', message: 'Invalid URL parameter.' }, 400, request, env);
      const existing = await db.prepare('SELECT id, image_url FROM itineraries WHERE id = ? AND deleted_at IS NULL').bind(id).first();
      if (!existing) return json({ error: 'NOT_FOUND', message: 'Itinerary not found.' }, 404, request);
      const parsed = await readJsonBody(request);
      if (!parsed.ok) return json({ error: 'INVALID_JSON', message: parsed.error }, 400, request);
      const v = validateItinerary(parsed.data);
      if (!v.ok) return validateErrorResponse(v.issues, request);
      const d = v.data;
      if (d.stops.length > 0) {
        const uniquePlaceIds = [...new Set(d.stops.map((s) => s.place_id))];
        const placeholders = uniquePlaceIds.map(() => '?').join(',');
        const { results: foundPlaces } = await db
          .prepare(`SELECT id FROM places WHERE id IN (${placeholders}) AND deleted_at IS NULL`)
          .bind(...uniquePlaceIds)
          .all();
        if ((foundPlaces || []).length !== uniquePlaceIds.length) {
          return json({ error: 'INVALID_PLACE_REF', message: 'One or more itinerary stop places do not exist.' }, 400, request, env);
        }
      }
      const { version, updatedAt } = await bumpSyncVersion(db);
      const stmts = [
        db
          .prepare(`
            UPDATE itineraries SET
              title_ar = ?, title_fr = ?, summary_ar = ?, summary_fr = ?, distance_km = ?,
              duration_minutes = ?, difficulty = ?, image_key = ?, image_url = ?,
              is_published = ?, version = ?, updated_at = ?
            WHERE id = ?
          `)
          .bind(d.title_ar, d.title_fr, d.summary_ar, d.summary_fr, d.distance_km, d.duration_minutes, d.difficulty, d.image_key, d.image_url || '', d.is_published ? 1 : 0, version, updatedAt, id),
        db.prepare('DELETE FROM itinerary_stops WHERE itinerary_id = ?').bind(id),
        ...d.stops.map((s) =>
          db
            .prepare('INSERT INTO itinerary_stops (id, itinerary_id, place_id, stop_order, note_ar, note_fr) VALUES (?, ?, ?, ?, ?, ?)')
            .bind(`stp-${crypto.randomUUID().slice(0, 8)}`, id, s.place_id, s.stop_order, s.note_ar, s.note_fr)
        ),
        auditStmt(db, user, 'UPDATE_ITINERARY', 'itinerary', id, { version }),
      ];
      await db.batch(stmts);
      if (existing.image_url && existing.image_url !== (d.image_url || '')) {
        await deleteR2IfUnused(db, env, [existing.image_url]);
      }
      const saved = await db.prepare('SELECT * FROM itineraries WHERE id = ?').bind(id).first();
      const { results: savedStops } = await db.prepare('SELECT * FROM itinerary_stops WHERE itinerary_id = ? ORDER BY stop_order ASC').bind(id).all();
      return json({ item: { ...saved, is_published: Boolean(saved.is_published), stops: savedStops || [] } }, 200, request);
    }

    if (method === 'DELETE' && itnMatch) {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const id = safeDecodeParam(itnMatch[1]);
      if (!id) return json({ error: 'INVALID_PARAM', message: 'Invalid URL parameter.' }, 400, request, env);
      const existing = await db.prepare('SELECT id, image_url FROM itineraries WHERE id = ? AND deleted_at IS NULL').bind(id).first();
      if (!existing) return json({ error: 'NOT_FOUND', message: 'Itinerary not found.' }, 404, request);
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db.prepare('UPDATE itineraries SET deleted_at = ?, is_published = 0, version = ?, updated_at = ? WHERE id = ?').bind(updatedAt, version, updatedAt, id),
        auditStmt(db, user, 'DELETE_ITINERARY', 'itinerary', id, { version }),
      ]);
      await deleteR2IfUnused(db, env, [existing.image_url]);
      return json({ ok: true }, 200, request);
    }

    // EVENTS
    if (method === 'GET' && path === '/api/v1/admin/events') {
      const { results } = await db.prepare('SELECT * FROM events WHERE deleted_at IS NULL ORDER BY updated_at DESC').all();
      return json({ items: (results || []).map((e) => ({ ...e, is_published: Boolean(e.is_published) })) }, 200, request);
    }

    if (method === 'POST' && path === '/api/v1/admin/events') {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const parsed = await readJsonBody(request);
      if (!parsed.ok) return json({ error: 'INVALID_JSON', message: parsed.error }, 400, request);
      const v = validateEvent(parsed.data);
      if (!v.ok) return validateErrorResponse(v.issues, request);
      const d = v.data;
      const id = `evt-${crypto.randomUUID().slice(0, 8)}`;
      const { version, updatedAt } = await bumpSyncVersion(db);
      await ensureEventsTableSupportsAllTypes(db);
      await db.batch([
        db
          .prepare(`
            INSERT INTO events (
              id, title_ar, title_fr, body_ar, body_fr, event_type,
              starts_at, ends_at, is_published, version, created_at, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
          `)
          .bind(id, d.title_ar, d.title_fr, d.body_ar, d.body_fr, d.event_type, d.starts_at || null, d.ends_at || null, d.is_published ? 1 : 0, version, updatedAt, updatedAt),
        auditStmt(db, user, 'CREATE_EVENT', 'event', id, { version }),
      ]);
      const saved = await db.prepare('SELECT * FROM events WHERE id = ?').bind(id).first();
      return json({ item: saved }, 201, request);
    }

    const evtMatch = path.match(/^\/api\/v1\/admin\/events\/([^/]+)$/);
    if (method === 'PUT' && evtMatch) {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const id = safeDecodeParam(evtMatch[1]);
      if (!id) return json({ error: 'INVALID_PARAM', message: 'Invalid URL parameter.' }, 400, request, env);
      const existing = await db.prepare('SELECT id FROM events WHERE id = ? AND deleted_at IS NULL').bind(id).first();
      if (!existing) return json({ error: 'NOT_FOUND', message: 'Event not found.' }, 404, request);
      const parsed = await readJsonBody(request);
      if (!parsed.ok) return json({ error: 'INVALID_JSON', message: parsed.error }, 400, request);
      const v = validateEvent(parsed.data);
      if (!v.ok) return validateErrorResponse(v.issues, request);
      const d = v.data;
      const { version, updatedAt } = await bumpSyncVersion(db);
await ensureEventsTableSupportsAllTypes(db);
      await db.batch([
        db.prepare(`
          UPDATE events SET title_ar = ?, title_fr = ?, body_ar = ?, body_fr = ?,
            event_type = ?, starts_at = ?, ends_at = ?, is_published = ?, version = ?, updated_at = ?
          WHERE id = ?
        `).bind(d.title_ar, d.title_fr, d.body_ar, d.body_fr, d.event_type, d.starts_at || null, d.ends_at || null, d.is_published ? 1 : 0, version, updatedAt, id),
        auditStmt(db, user, 'UPDATE_EVENT', 'event', id, { event_type: d.event_type, version }),
      ]);
      const saved = await db.prepare('SELECT * FROM events WHERE id = ?').bind(id).first();
      return json({ item: { ...saved, is_published: Boolean(saved.is_published) } }, 200, request);
    }

    if (method === 'DELETE' && evtMatch) {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const id = safeDecodeParam(evtMatch[1]);
      if (!id) return json({ error: 'INVALID_PARAM', message: 'Invalid URL parameter.' }, 400, request, env);
      const existing = await db.prepare('SELECT id FROM events WHERE id = ? AND deleted_at IS NULL').bind(id).first();
      if (!existing) return json({ error: 'NOT_FOUND', message: 'Event not found.' }, 404, request);
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db.prepare('UPDATE events SET deleted_at = ?, is_published = 0, version = ?, updated_at = ? WHERE id = ?').bind(updatedAt, version, updatedAt, id),
        auditStmt(db, user, 'DELETE_EVENT', 'event', id, { version }),
      ]);
      return json({ ok: true }, 200, request);
    }

    // EMERGENCY
    if (method === 'GET' && path === '/api/v1/admin/emergency') {
      const { results } = await db.prepare('SELECT * FROM emergency_contacts WHERE deleted_at IS NULL ORDER BY priority ASC').all();
      return json({ items: results || [] }, 200, request);
    }

    if (method === 'POST' && path === '/api/v1/admin/emergency') {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const parsed = await readJsonBody(request);
      if (!parsed.ok) return json({ error: 'INVALID_JSON', message: parsed.error }, 400, request);
      const v = validateEmergency(parsed.data);
      if (!v.ok) return validateErrorResponse(v.issues, request);
      const d = v.data;
      const id = `emg-${crypto.randomUUID().slice(0, 8)}`;
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db
          .prepare(`
            INSERT INTO emergency_contacts (
              id, label_ar, label_fr, number, category, description_ar, description_fr, priority, version, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
          `)
          .bind(id, d.label_ar, d.label_fr, d.number, d.category, d.description_ar, d.description_fr, d.priority, version, updatedAt),
        auditStmt(db, user, 'CREATE_EMERGENCY', 'emergency_contact', id, { number: d.number, version }),
      ]);
      const saved = await db.prepare('SELECT * FROM emergency_contacts WHERE id = ?').bind(id).first();
      return json({ item: saved }, 201, request);
    }

    const emgMatch = path.match(/^\/api\/v1\/admin\/emergency\/([^/]+)$/);
    if (method === 'DELETE' && emgMatch) {
      const denied = requireRole(user, ['super_admin'], request);
      if (denied) return denied;
      const id = safeDecodeParam(emgMatch[1]);
      if (!id) return json({ error: 'INVALID_PARAM', message: 'Invalid URL parameter.' }, 400, request, env);
      const existing = await db.prepare('SELECT id FROM emergency_contacts WHERE id = ? AND deleted_at IS NULL').bind(id).first();
      if (!existing) return json({ error: 'NOT_FOUND', message: 'Contact not found.' }, 404, request);
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db.prepare('UPDATE emergency_contacts SET deleted_at = ?, version = ?, updated_at = ? WHERE id = ?').bind(updatedAt, version, updatedAt, id),
        auditStmt(db, user, 'DELETE_EMERGENCY', 'emergency_contact', id, { version }),
      ]);
      return json({ ok: true }, 200, request);
    }

    // REVIEWS
    if (method === 'GET' && path === '/api/v1/admin/reviews') {
      const status = url.searchParams.get('status');
      let stmt;
      if (status && ['pending', 'approved', 'rejected'].includes(status)) {
        stmt = db
          .prepare('SELECT r.*, COALESCE(p.name_ar, r.place_id) AS place_name_ar, COALESCE(p.name_fr, r.place_id) AS place_name_fr FROM reviews r LEFT JOIN places p ON p.id = r.place_id WHERE r.status = ? ORDER BY r.created_at DESC')
          .bind(status);
      } else {
        stmt = db.prepare('SELECT r.*, COALESCE(p.name_ar, r.place_id) AS place_name_ar, COALESCE(p.name_fr, r.place_id) AS place_name_fr FROM reviews r LEFT JOIN places p ON p.id = r.place_id ORDER BY r.created_at DESC');
      }
      const { results } = await stmt.all();
      return json({ items: results || [] }, 200, request);
    }

    const revMatch = path.match(/^\/api\/v1\/admin\/reviews\/([^/]+)$/);
    if (method === 'PATCH' && revMatch) {
      const denied = requireRole(user, ['super_admin', 'editor', 'moderator'], request);
      if (denied) return denied;
      const id = safeDecodeParam(revMatch[1]);
      if (!id) return json({ error: 'INVALID_PARAM', message: 'Invalid URL parameter.' }, 400, request, env);
      const existing = await db.prepare('SELECT id, place_id FROM reviews WHERE id = ?').bind(id).first();
      if (!existing) return json({ error: 'NOT_FOUND', message: 'Review not found.' }, 404, request);
      const parsed = await readJsonBody(request);
      if (!parsed.ok) return json({ error: 'INVALID_JSON', message: parsed.error }, 400, request);
      const v = validateModeration(parsed.data);
      if (!v.ok) return validateErrorResponse(v.issues, request);
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db.prepare('UPDATE reviews SET status = ?, moderated_at = ?, moderated_by = ? WHERE id = ?').bind(v.data.status, updatedAt, user.id, id),
        db.prepare('UPDATE places SET version = ?, updated_at = ? WHERE id = ?').bind(version, updatedAt, existing.place_id),
        auditStmt(db, user, 'MODERATE_REVIEW', 'review', id, { status: v.data.status }),
      ]);
      return json({ ok: true, id, status: v.data.status }, 200, request);
    }

    // REPORTS
    if (method === 'GET' && path === '/api/v1/admin/reports') {
      const { results } = await db
        .prepare('SELECT cr.*, p.name_ar AS place_name_ar, p.name_fr AS place_name_fr FROM community_reports cr LEFT JOIN places p ON p.id = cr.place_id ORDER BY cr.created_at DESC')
        .all();
      return json({ items: results || [] }, 200, request);
    }

    const repMatch = path.match(/^\/api\/v1\/admin\/reports\/([^/]+)$/);
    if (method === 'PATCH' && repMatch) {
      const denied = requireRole(user, ['super_admin', 'editor', 'moderator'], request);
      if (denied) return denied;
      const id = safeDecodeParam(repMatch[1]);
      if (!id) return json({ error: 'INVALID_PARAM', message: 'Invalid URL parameter.' }, 400, request, env);
      const existing = await db.prepare('SELECT id FROM community_reports WHERE id = ?').bind(id).first();
      if (!existing) return json({ error: 'NOT_FOUND', message: 'Report not found.' }, 404, request);
      const parsed = await readJsonBody(request);
      if (!parsed.ok) return json({ error: 'INVALID_JSON', message: parsed.error }, 400, request);
      const v = validateReportStatus(parsed.data);
      if (!v.ok) return validateErrorResponse(v.issues, request);
      const now = new Date().toISOString();
      await db.batch([
        db.prepare('UPDATE community_reports SET status = ?, admin_note = ?, handled_by = ?, updated_at = ? WHERE id = ?').bind(v.data.status, v.data.admin_note, user.id, now, id),
        auditStmt(db, user, 'UPDATE_REPORT', 'community_report', id, { status: v.data.status }),
      ]);
      return json({ ok: true, id, status: v.data.status }, 200, request);
    }

    // USERS (super_admin ONLY)
    if (method === 'GET' && path === '/api/v1/admin/users') {
      const denied = requireRole(user, ['super_admin'], request);
      if (denied) return denied;
      const { results } = await db.prepare('SELECT id, email, full_name, role, is_active, created_at, updated_at FROM users ORDER BY created_at ASC').all();
      return json({ items: (results || []).map((u) => ({ ...u, is_active: Boolean(u.is_active) })) }, 200, request);
    }

    if (method === 'POST' && path === '/api/v1/admin/users') {
      const denied = requireRole(user, ['super_admin'], request);
      if (denied) return denied;
      const parsed = await readJsonBody(request);
      if (!parsed.ok) return json({ error: 'INVALID_JSON', message: parsed.error }, 400, request);
      const v = validateUserCreate(parsed.data);
      if (!v.ok) return validateErrorResponse(v.issues, request);
      const d = v.data;
      const id = crypto.randomUUID();
      const now = new Date().toISOString();
      const hash = await hashPassword(d.password);
      await db.batch([
        db
          .prepare('INSERT INTO users (id, email, full_name, password_hash, role, is_active, created_at, updated_at) VALUES (?, ?, ?, ?, ?, 1, ?, ?)')
          .bind(id, d.email.toLowerCase(), d.full_name, hash, d.role, now, now),
        auditStmt(db, user, 'CREATE_USER', 'user', id, { email: d.email.toLowerCase(), role: d.role }),
      ]);
      return json({ item: { id, email: d.email.toLowerCase(), full_name: d.full_name, role: d.role, is_active: true, created_at: now } }, 201, request);
    }

    const usrMatch = path.match(/^\/api\/v1\/admin\/users\/([^/]+)$/);
    if (method === 'PATCH' && usrMatch) {
      const denied = requireRole(user, ['super_admin'], request);
      if (denied) return denied;
      const targetId = safeDecodeParam(usrMatch[1]);
      if (!targetId) return json({ error: 'INVALID_PARAM', message: 'Invalid URL parameter.' }, 400, request, env);
      const target = await db.prepare('SELECT * FROM users WHERE id = ?').bind(targetId).first();
      if (!target) return json({ error: 'NOT_FOUND', message: 'User not found.' }, 404, request);
      const parsed = await readJsonBody(request);
      if (!parsed.ok) return json({ error: 'INVALID_JSON', message: parsed.error }, 400, request);
      const v = validateUserUpdate(parsed.data);
      if (!v.ok) return validateErrorResponse(v.issues, request);
      const d = v.data;
      const now = new Date().toISOString();
      const fullName = d.full_name ?? target.full_name;
      const role = d.role ?? target.role;
      const isActive = d.is_active === undefined ? target.is_active : (d.is_active ? 1 : 0);
      if (target.role === 'super_admin' && target.is_active === 1 && (role !== 'super_admin' || isActive !== 1)) {
        const countRow = await db.prepare("SELECT COUNT(*) AS c FROM users WHERE role = 'super_admin' AND is_active = 1 AND id != ?").bind(targetId).first();
        if ((countRow?.c || 0) === 0) {
          return json({ error: 'CANNOT_LOCKOUT_LAST_ADMIN', message: 'Cannot deactivate or demote the last active super_admin.' }, 400, request, env);
        }
      }
      const hash = d.password ? await hashPassword(d.password) : target.password_hash;
      await db.batch([
        db.prepare('UPDATE users SET full_name = ?, role = ?, is_active = ?, password_hash = ?, updated_at = ? WHERE id = ?').bind(fullName, role, isActive, hash, now, targetId),
        auditStmt(db, user, 'UPDATE_USER', 'user', targetId, { role, is_active: Boolean(isActive) }),
      ]);
      return json({ ok: true }, 200, request);
    }

    // MUNICIPALITY PROFILE (APC Chétaïbi)
    if (method === 'GET' && path === '/api/v1/admin/municipality') {
      const row = await db.prepare('SELECT * FROM municipality_profile WHERE id = ?').bind('apc-chetaibi').first();
      return json({ item: mapMunicipality(row) }, 200, request);
    }

    if (method === 'PUT' && path === '/api/v1/admin/municipality') {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const parsed = await readJsonBody(request);
      if (!parsed.ok) return json({ error: 'INVALID_JSON', message: parsed.error }, 400, request);
      const v = validateMunicipality(parsed.data);
      if (!v.ok) return validateErrorResponse(v.issues, request);
      const d = v.data;
      const prevMuni = await db.prepare('SELECT hero_image_url FROM municipality_profile WHERE id = ?').bind('apc-chetaibi').first();
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db.prepare(`
          INSERT INTO municipality_profile (
            id, name_ar, name_fr, founded_note_ar, founded_note_fr,
            description_ar, description_fr, address_ar, address_fr,
            postal_code, daira_ar, daira_fr, wilaya_ar, wilaya_fr,
            phone, email, opening_hours_ar, opening_hours_fr,
            services_json, hero_image_url, latitude, longitude, version, updated_at
          ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
          ON CONFLICT(id) DO UPDATE SET
            name_ar = excluded.name_ar, name_fr = excluded.name_fr,
            founded_note_ar = excluded.founded_note_ar, founded_note_fr = excluded.founded_note_fr,
            description_ar = excluded.description_ar, description_fr = excluded.description_fr,
            address_ar = excluded.address_ar, address_fr = excluded.address_fr,
            postal_code = excluded.postal_code, daira_ar = excluded.daira_ar, daira_fr = excluded.daira_fr,
            wilaya_ar = excluded.wilaya_ar, wilaya_fr = excluded.wilaya_fr,
            phone = excluded.phone, email = excluded.email,
            opening_hours_ar = excluded.opening_hours_ar, opening_hours_fr = excluded.opening_hours_fr,
            services_json = excluded.services_json, hero_image_url = excluded.hero_image_url,
            latitude = excluded.latitude, longitude = excluded.longitude,
            version = excluded.version, updated_at = excluded.updated_at
        `).bind(
          'apc-chetaibi', d.name_ar, d.name_fr, d.founded_note_ar, d.founded_note_fr,
          d.description_ar, d.description_fr, d.address_ar, d.address_fr,
          d.postal_code, d.daira_ar, d.daira_fr, d.wilaya_ar, d.wilaya_fr,
          d.phone, d.email, d.opening_hours_ar, d.opening_hours_fr,
          JSON.stringify(d.services || []), d.hero_image_url, d.latitude ?? null, d.longitude ?? null, version, updatedAt
        ),
        auditStmt(db, user, 'UPDATE_MUNICIPALITY', 'municipality_profile', 'apc-chetaibi', { version }),
      ]);
      if (prevMuni?.hero_image_url && prevMuni.hero_image_url !== d.hero_image_url) {
        await deleteR2IfUnused(db, env, [prevMuni.hero_image_url]);
      }
      const updated = await db.prepare('SELECT * FROM municipality_profile WHERE id = ?').bind('apc-chetaibi').first();
      return json({ item: mapMunicipality(updated) }, 200, request);
    }

    if (method === 'POST' && path === '/api/v1/admin/municipality/hero') {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const prevMuni = await db.prepare('SELECT hero_image_url FROM municipality_profile WHERE id = ?').bind('apc-chetaibi').first();
      const up = await handleImageUpload(request, env);
      if (!up.ok) return json(up.body, up.status, request);
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db.prepare('UPDATE municipality_profile SET hero_image_url = ?, version = ?, updated_at = ? WHERE id = ?').bind(up.url, version, updatedAt, 'apc-chetaibi'),
        auditStmt(db, user, 'UPLOAD_MUNICIPALITY_HERO', 'municipality_profile', 'apc-chetaibi', { url: up.url, version }),
      ]);
      if (prevMuni?.hero_image_url && prevMuni.hero_image_url !== up.url) {
        await deleteR2IfUnused(db, env, [prevMuni.hero_image_url]);
      }
      const updated = await db.prepare('SELECT * FROM municipality_profile WHERE id = ?').bind('apc-chetaibi').first();
      return json({ url: up.url, item: mapMunicipality(updated) }, 201, request);
    }

    // MAYORS CRUD
    if (method === 'GET' && path === '/api/v1/admin/mayors') {
      const { results } = await db.prepare('SELECT * FROM mayors WHERE deleted_at IS NULL ORDER BY is_current DESC, sort_order DESC').all();
      return json({ items: (results || []).map((m) => ({ ...m, is_dec: Boolean(m.is_dec), is_current: Boolean(m.is_current) })) }, 200, request);
    }

    if (method === 'POST' && path === '/api/v1/admin/mayors') {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const parsed = await readJsonBody(request);
      if (!parsed.ok) return json({ error: 'INVALID_JSON', message: parsed.error }, 400, request);
      const v = validateMayor(parsed.data);
      if (!v.ok) return validateErrorResponse(v.issues, request);
      const d = v.data;
      const id = `may-${crypto.randomUUID().slice(0, 8)}`;
      const { version, updatedAt } = await bumpSyncVersion(db);
      const stmts = [];
      if (d.is_current) {
        stmts.push(db.prepare('UPDATE mayors SET is_current = 0, version = ?, updated_at = ? WHERE is_current = 1').bind(version, updatedAt));
      }
      stmts.push(
        db.prepare(`
          INSERT INTO mayors (id, name_ar, name_fr, period_ar, period_fr, is_dec, is_current, photo_url, bio_ar, bio_fr, sort_order, version, updated_at)
          VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        `).bind(id, d.name_ar, d.name_fr, d.period_ar, d.period_fr, d.is_dec ? 1 : 0, d.is_current ? 1 : 0, d.photo_url, d.bio_ar, d.bio_fr, d.sort_order, version, updatedAt),
        auditStmt(db, user, 'CREATE_MAYOR', 'mayor', id, { name_ar: d.name_ar, period_ar: d.period_ar, version })
      );
      await db.batch(stmts);
      const saved = await db.prepare('SELECT * FROM mayors WHERE id = ?').bind(id).first();
      return json({ item: { ...saved, is_dec: Boolean(saved.is_dec), is_current: Boolean(saved.is_current) } }, 201, request);
    }

    const mayorPhotoMatch = path.match(/^\/api\/v1\/admin\/mayors\/([^/]+)\/photo$/);
    if (method === 'POST' && mayorPhotoMatch) {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const id = safeDecodeParam(mayorPhotoMatch[1]);
      if (!id) return json({ error: 'INVALID_PARAM', message: 'Invalid URL parameter.' }, 400, request, env);
      const existing = await db.prepare('SELECT id, photo_url FROM mayors WHERE id = ? AND deleted_at IS NULL').bind(id).first();
      if (!existing) return json({ error: 'NOT_FOUND', message: 'Mayor not found.' }, 404, request);
      const up = await handleImageUpload(request, env);
      if (!up.ok) return json(up.body, up.status, request);
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db.prepare('UPDATE mayors SET photo_url = ?, version = ?, updated_at = ? WHERE id = ?').bind(up.url, version, updatedAt, id),
        auditStmt(db, user, 'UPLOAD_MAYOR_PHOTO', 'mayor', id, { url: up.url, version }),
      ]);
      if (existing.photo_url && existing.photo_url !== up.url) {
        await deleteR2IfUnused(db, env, [existing.photo_url]);
      }
      const saved = await db.prepare('SELECT * FROM mayors WHERE id = ?').bind(id).first();
      return json({ url: up.url, item: { ...saved, is_dec: Boolean(saved.is_dec), is_current: Boolean(saved.is_current) } }, 201, request);
    }

    const mayorMatch = path.match(/^\/api\/v1\/admin\/mayors\/([^/]+)$/);
    if (mayorMatch && method === 'PUT') {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const id = safeDecodeParam(mayorMatch[1]);
      if (!id) return json({ error: 'INVALID_PARAM', message: 'Invalid URL parameter.' }, 400, request, env);
      const existing = await db.prepare('SELECT id, photo_url FROM mayors WHERE id = ? AND deleted_at IS NULL').bind(id).first();
      if (!existing) return json({ error: 'NOT_FOUND', message: 'Mayor not found.' }, 404, request);
      const parsed = await readJsonBody(request);
      if (!parsed.ok) return json({ error: 'INVALID_JSON', message: parsed.error }, 400, request);
      const v = validateMayor(parsed.data);
      if (!v.ok) return validateErrorResponse(v.issues, request);
      const d = v.data;
      const { version, updatedAt } = await bumpSyncVersion(db);
      const stmts = [];
      if (d.is_current) {
        stmts.push(db.prepare('UPDATE mayors SET is_current = 0, version = ?, updated_at = ? WHERE is_current = 1 AND id != ?').bind(version, updatedAt, id));
      }
      stmts.push(
        db.prepare(`
          UPDATE mayors SET name_ar = ?, name_fr = ?, period_ar = ?, period_fr = ?, is_dec = ?, is_current = ?,
            photo_url = ?, bio_ar = ?, bio_fr = ?, sort_order = ?, version = ?, updated_at = ?
          WHERE id = ?
        `).bind(d.name_ar, d.name_fr, d.period_ar, d.period_fr, d.is_dec ? 1 : 0, d.is_current ? 1 : 0, d.photo_url, d.bio_ar, d.bio_fr, d.sort_order, version, updatedAt, id),
        auditStmt(db, user, 'UPDATE_MAYOR', 'mayor', id, { name_ar: d.name_ar, version })
      );
      await db.batch(stmts);
      if (existing.photo_url && existing.photo_url !== d.photo_url) {
        await deleteR2IfUnused(db, env, [existing.photo_url]);
      }
      const saved = await db.prepare('SELECT * FROM mayors WHERE id = ?').bind(id).first();
      return json({ item: { ...saved, is_dec: Boolean(saved.is_dec), is_current: Boolean(saved.is_current) } }, 200, request);
    }

    if (mayorMatch && method === 'DELETE') {
      const denied = requireRole(user, ['super_admin'], request);
      if (denied) return denied;
      const id = safeDecodeParam(mayorMatch[1]);
      if (!id) return json({ error: 'INVALID_PARAM', message: 'Invalid URL parameter.' }, 400, request, env);
      const existing = await db.prepare('SELECT id, photo_url FROM mayors WHERE id = ? AND deleted_at IS NULL').bind(id).first();
      if (!existing) return json({ error: 'NOT_FOUND', message: 'Mayor not found.' }, 404, request);
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db.prepare('UPDATE mayors SET deleted_at = ?, version = ?, updated_at = ? WHERE id = ?').bind(updatedAt, version, updatedAt, id),
        auditStmt(db, user, 'DELETE_MAYOR', 'mayor', id, { version }),
      ]);
      await deleteR2IfUnused(db, env, [existing.photo_url]);
      return json({ ok: true, id }, 200, request);
    }

    // HISTORY TIMELINE CRUD
    if (method === 'GET' && path === '/api/v1/admin/history') {
      const { results } = await db.prepare('SELECT * FROM history_entries WHERE deleted_at IS NULL ORDER BY sort_order ASC').all();
      return json({ items: results || [] }, 200, request);
    }

    if (method === 'POST' && path === '/api/v1/admin/history') {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const parsed = await readJsonBody(request);
      if (!parsed.ok) return json({ error: 'INVALID_JSON', message: parsed.error }, 400, request);
      const v = validateHistoryEntry(parsed.data);
      if (!v.ok) return validateErrorResponse(v.issues, request);
      const d = v.data;
      const id = `hst-${crypto.randomUUID().slice(0, 8)}`;
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db.prepare(`
          INSERT INTO history_entries (id, era_label_ar, era_label_fr, year_range, title_ar, title_fr, body_ar, body_fr, sort_order, source_note, image_url, version, updated_at)
          VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        `).bind(id, d.era_label_ar, d.era_label_fr, d.year_range, d.title_ar, d.title_fr, d.body_ar, d.body_fr, d.sort_order, d.source_note, d.image_url, version, updatedAt),
        auditStmt(db, user, 'CREATE_HISTORY', 'history_entry', id, { year_range: d.year_range, version }),
      ]);
      const saved = await db.prepare('SELECT * FROM history_entries WHERE id = ?').bind(id).first();
      return json({ item: saved }, 201, request);
    }

    const histImgMatch = path.match(/^\/api\/v1\/admin\/history\/([^/]+)\/image$/);
    if (method === 'POST' && histImgMatch) {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const id = safeDecodeParam(histImgMatch[1]);
      if (!id) return json({ error: 'INVALID_PARAM', message: 'Invalid URL parameter.' }, 400, request, env);
      const existing = await db.prepare('SELECT id, image_url FROM history_entries WHERE id = ? AND deleted_at IS NULL').bind(id).first();
      if (!existing) return json({ error: 'NOT_FOUND', message: 'History entry not found.' }, 404, request);
      const up = await handleImageUpload(request, env);
      if (!up.ok) return json(up.body, up.status, request);
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db.prepare('UPDATE history_entries SET image_url = ?, version = ?, updated_at = ? WHERE id = ?').bind(up.url, version, updatedAt, id),
        auditStmt(db, user, 'UPLOAD_HISTORY_IMAGE', 'history_entry', id, { url: up.url, version }),
      ]);
      if (existing.image_url && existing.image_url !== up.url) {
        await deleteR2IfUnused(db, env, [existing.image_url]);
      }
      const saved = await db.prepare('SELECT * FROM history_entries WHERE id = ?').bind(id).first();
      return json({ url: up.url, item: saved }, 201, request);
    }

    const histMatch = path.match(/^\/api\/v1\/admin\/history\/([^/]+)$/);
    if (histMatch && method === 'PUT') {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const id = safeDecodeParam(histMatch[1]);
      if (!id) return json({ error: 'INVALID_PARAM', message: 'Invalid URL parameter.' }, 400, request, env);
      const existing = await db.prepare('SELECT id, image_url FROM history_entries WHERE id = ? AND deleted_at IS NULL').bind(id).first();
      if (!existing) return json({ error: 'NOT_FOUND', message: 'History entry not found.' }, 404, request);
      const parsed = await readJsonBody(request);
      if (!parsed.ok) return json({ error: 'INVALID_JSON', message: parsed.error }, 400, request);
      const v = validateHistoryEntry(parsed.data);
      if (!v.ok) return validateErrorResponse(v.issues, request);
      const d = v.data;
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db.prepare(`
          UPDATE history_entries SET era_label_ar = ?, era_label_fr = ?, year_range = ?, title_ar = ?, title_fr = ?,
            body_ar = ?, body_fr = ?, sort_order = ?, source_note = ?, image_url = ?, version = ?, updated_at = ?
          WHERE id = ?
        `).bind(d.era_label_ar, d.era_label_fr, d.year_range, d.title_ar, d.title_fr, d.body_ar, d.body_fr, d.sort_order, d.source_note, d.image_url, version, updatedAt, id),
        auditStmt(db, user, 'UPDATE_HISTORY', 'history_entry', id, { version }),
      ]);
      if (existing.image_url && existing.image_url !== d.image_url) {
        await deleteR2IfUnused(db, env, [existing.image_url]);
      }
      const saved = await db.prepare('SELECT * FROM history_entries WHERE id = ?').bind(id).first();
      return json({ item: saved }, 200, request);
    }

    if (histMatch && method === 'DELETE') {
      const denied = requireRole(user, ['super_admin'], request);
      if (denied) return denied;
      const id = safeDecodeParam(histMatch[1]);
      if (!id) return json({ error: 'INVALID_PARAM', message: 'Invalid URL parameter.' }, 400, request, env);
      const existing = await db.prepare('SELECT id, image_url FROM history_entries WHERE id = ? AND deleted_at IS NULL').bind(id).first();
      if (!existing) return json({ error: 'NOT_FOUND', message: 'History entry not found.' }, 404, request);
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db.prepare('UPDATE history_entries SET deleted_at = ?, version = ?, updated_at = ? WHERE id = ?').bind(updatedAt, version, updatedAt, id),
        auditStmt(db, user, 'DELETE_HISTORY', 'history_entry', id, { version }),
      ]);
      await deleteR2IfUnused(db, env, [existing.image_url]);
      return json({ ok: true, id }, 200, request);
    }

    // ARCHIVE OLD PHOTOS CRUD
    if (method === 'GET' && path === '/api/v1/admin/archive-photos') {
      const { results } = await db.prepare('SELECT * FROM archive_photos WHERE deleted_at IS NULL ORDER BY sort_order ASC, created_at DESC').all();
      return json({ items: results || [] }, 200, request);
    }

    if (method === 'POST' && path === '/api/v1/admin/archive-photos') {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const parsed = await readJsonBody(request);
      if (!parsed.ok) return json({ error: 'INVALID_JSON', message: parsed.error }, 400, request);
      const v = validateArchivePhoto(parsed.data);
      if (!v.ok) return validateErrorResponse(v.issues, request);
      const d = v.data;
      const id = `arc-${crypto.randomUUID().slice(0, 8)}`;
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db.prepare(`
          INSERT INTO archive_photos (id, title_ar, title_fr, era_label, year_label, caption_ar, caption_fr, image_url, credit_note, sort_order, version, created_at, updated_at)
          VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        `).bind(id, d.title_ar, d.title_fr, d.era_label, d.year_label, d.caption_ar, d.caption_fr, d.image_url, d.credit_note, d.sort_order, version, updatedAt, updatedAt),
        auditStmt(db, user, 'CREATE_ARCHIVE_PHOTO', 'archive_photo', id, { title_ar: d.title_ar, version }),
      ]);
      const saved = await db.prepare('SELECT * FROM archive_photos WHERE id = ?').bind(id).first();
      return json({ item: saved }, 201, request);
    }

    const arcImgMatch = path.match(/^\/api\/v1\/admin\/archive-photos\/([^/]+)\/image$/);
    if (method === 'POST' && arcImgMatch) {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const id = safeDecodeParam(arcImgMatch[1]);
      if (!id) return json({ error: 'INVALID_PARAM', message: 'Invalid URL parameter.' }, 400, request, env);
      const existing = await db.prepare('SELECT id, image_url FROM archive_photos WHERE id = ? AND deleted_at IS NULL').bind(id).first();
      if (!existing) return json({ error: 'NOT_FOUND', message: 'Archive photo not found.' }, 404, request);
      const up = await handleImageUpload(request, env);
      if (!up.ok) return json(up.body, up.status, request);
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db.prepare('UPDATE archive_photos SET image_url = ?, version = ?, updated_at = ? WHERE id = ?').bind(up.url, version, updatedAt, id),
        auditStmt(db, user, 'UPLOAD_ARCHIVE_IMAGE', 'archive_photo', id, { url: up.url, version }),
      ]);
      if (existing.image_url && existing.image_url !== up.url) {
        await deleteR2IfUnused(db, env, [existing.image_url]);
      }
      const saved = await db.prepare('SELECT * FROM archive_photos WHERE id = ?').bind(id).first();
      return json({ url: up.url, item: saved }, 201, request);
    }

    const arcMatch = path.match(/^\/api\/v1\/admin\/archive-photos\/([^/]+)$/);
    if (arcMatch && method === 'PUT') {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const id = safeDecodeParam(arcMatch[1]);
      if (!id) return json({ error: 'INVALID_PARAM', message: 'Invalid URL parameter.' }, 400, request, env);
      const existing = await db.prepare('SELECT id, image_url FROM archive_photos WHERE id = ? AND deleted_at IS NULL').bind(id).first();
      if (!existing) return json({ error: 'NOT_FOUND', message: 'Archive photo not found.' }, 404, request);
      const parsed = await readJsonBody(request);
      if (!parsed.ok) return json({ error: 'INVALID_JSON', message: parsed.error }, 400, request);
      const v = validateArchivePhoto(parsed.data);
      if (!v.ok) return validateErrorResponse(v.issues, request);
      const d = v.data;
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db.prepare(`
          UPDATE archive_photos SET title_ar = ?, title_fr = ?, era_label = ?, year_label = ?, caption_ar = ?, caption_fr = ?,
            image_url = ?, credit_note = ?, sort_order = ?, version = ?, updated_at = ?
          WHERE id = ?
        `).bind(d.title_ar, d.title_fr, d.era_label, d.year_label, d.caption_ar, d.caption_fr, d.image_url, d.credit_note, d.sort_order, version, updatedAt, id),
        auditStmt(db, user, 'UPDATE_ARCHIVE_PHOTO', 'archive_photo', id, { version }),
      ]);
      if (existing.image_url && existing.image_url !== d.image_url) {
        await deleteR2IfUnused(db, env, [existing.image_url]);
      }
      const saved = await db.prepare('SELECT * FROM archive_photos WHERE id = ?').bind(id).first();
      return json({ item: saved }, 200, request);
    }

    if (arcMatch && method === 'DELETE') {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const id = safeDecodeParam(arcMatch[1]);
      if (!id) return json({ error: 'INVALID_PARAM', message: 'Invalid URL parameter.' }, 400, request, env);
      const existing = await db.prepare('SELECT id, image_url FROM archive_photos WHERE id = ? AND deleted_at IS NULL').bind(id).first();
      if (!existing) return json({ error: 'NOT_FOUND', message: 'Archive photo not found.' }, 404, request);
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db.prepare('UPDATE archive_photos SET deleted_at = ?, version = ?, updated_at = ? WHERE id = ?').bind(updatedAt, version, updatedAt, id),
        auditStmt(db, user, 'DELETE_ARCHIVE_PHOTO', 'archive_photo', id, { version }),
      ]);
      await deleteR2IfUnused(db, env, [existing.image_url]);
      return json({ ok: true, id }, 200, request);
    }

    // THEN & NOW ("بين الأمس واليوم") CRUD
    if (method === 'GET' && path === '/api/v1/admin/then-and-now') {
      const { results } = await db.prepare('SELECT * FROM then_and_now WHERE deleted_at IS NULL ORDER BY sort_order ASC, created_at DESC').all();
      return json({ items: results || [] }, 200, request);
    }

    if (method === 'POST' && path === '/api/v1/admin/then-and-now') {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const parsed = await readJsonBody(request);
      if (!parsed.ok) return json({ error: 'INVALID_JSON', message: parsed.error }, 400, request);
      const v = validateThenAndNow(parsed.data);
      if (!v.ok) return validateErrorResponse(v.issues, request);
      const d = v.data;
      const id = `tn-${crypto.randomUUID().slice(0, 8)}`;
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db.prepare(`
          INSERT INTO then_and_now (id, title_ar, title_fr, description_ar, description_fr, old_year_label, new_year_label, old_image_url, new_image_url, place_id, sort_order, version, created_at, updated_at)
          VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        `).bind(id, d.title_ar, d.title_fr, d.description_ar, d.description_fr, d.old_year_label, d.new_year_label, d.old_image_url, d.new_image_url, d.place_id, d.sort_order, version, updatedAt, updatedAt),
        auditStmt(db, user, 'CREATE_THEN_NOW', 'then_and_now', id, { title_ar: d.title_ar, version }),
      ]);
      const saved = await db.prepare('SELECT * FROM then_and_now WHERE id = ?').bind(id).first();
      return json({ item: saved }, 201, request);
    }

    const tnImgMatch = path.match(/^\/api\/v1\/admin\/then-and-now\/([^/]+)\/image\/(old|new)$/);
    if (method === 'POST' && tnImgMatch) {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const id = safeDecodeParam(tnImgMatch[1]);
      if (!id) return json({ error: 'INVALID_PARAM', message: 'Invalid URL parameter.' }, 400, request, env);
      const side = tnImgMatch[2];
      const existing = await db.prepare('SELECT id, old_image_url, new_image_url FROM then_and_now WHERE id = ? AND deleted_at IS NULL').bind(id).first();
      if (!existing) return json({ error: 'NOT_FOUND', message: 'Comparison not found.' }, 404, request);
      const up = await handleImageUpload(request, env);
      if (!up.ok) return json(up.body, up.status, request);
      const { version, updatedAt } = await bumpSyncVersion(db);
      const col = side === 'old' ? 'old_image_url' : 'new_image_url';
      const prevUrl = side === 'old' ? existing.old_image_url : existing.new_image_url;
      await db.batch([
        db.prepare(`UPDATE then_and_now SET ${col} = ?, version = ?, updated_at = ? WHERE id = ?`).bind(up.url, version, updatedAt, id),
        auditStmt(db, user, 'UPLOAD_THEN_NOW_IMAGE', 'then_and_now', id, { side, url: up.url, version }),
      ]);
      if (prevUrl && prevUrl !== up.url) {
        await deleteR2IfUnused(db, env, [prevUrl]);
      }
      const saved = await db.prepare('SELECT * FROM then_and_now WHERE id = ?').bind(id).first();
      return json({ url: up.url, item: saved }, 201, request);
    }

    const tnMatch = path.match(/^\/api\/v1\/admin\/then-and-now\/([^/]+)$/);
    if (tnMatch && method === 'PUT') {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const id = safeDecodeParam(tnMatch[1]);
      if (!id) return json({ error: 'INVALID_PARAM', message: 'Invalid URL parameter.' }, 400, request, env);
      const existing = await db.prepare('SELECT id, old_image_url, new_image_url FROM then_and_now WHERE id = ? AND deleted_at IS NULL').bind(id).first();
      if (!existing) return json({ error: 'NOT_FOUND', message: 'Comparison not found.' }, 404, request);
      const parsed = await readJsonBody(request);
      if (!parsed.ok) return json({ error: 'INVALID_JSON', message: parsed.error }, 400, request);
      const v = validateThenAndNow(parsed.data);
      if (!v.ok) return validateErrorResponse(v.issues, request);
      const d = v.data;
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db.prepare(`
          UPDATE then_and_now SET title_ar = ?, title_fr = ?, description_ar = ?, description_fr = ?,
            old_year_label = ?, new_year_label = ?, old_image_url = ?, new_image_url = ?,
            place_id = ?, sort_order = ?, version = ?, updated_at = ?
          WHERE id = ?
        `).bind(d.title_ar, d.title_fr, d.description_ar, d.description_fr, d.old_year_label, d.new_year_label, d.old_image_url, d.new_image_url, d.place_id, d.sort_order, version, updatedAt, id),
        auditStmt(db, user, 'UPDATE_THEN_NOW', 'then_and_now', id, { version }),
      ]);
      const dropped = [];
      if (existing.old_image_url && existing.old_image_url !== d.old_image_url && existing.old_image_url !== d.new_image_url) dropped.push(existing.old_image_url);
      if (existing.new_image_url && existing.new_image_url !== d.new_image_url && existing.new_image_url !== d.old_image_url) dropped.push(existing.new_image_url);
      if (dropped.length) await deleteR2IfUnused(db, env, dropped);
      const saved = await db.prepare('SELECT * FROM then_and_now WHERE id = ?').bind(id).first();
      return json({ item: saved }, 200, request);
    }

    if (tnMatch && method === 'DELETE') {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const id = safeDecodeParam(tnMatch[1]);
      if (!id) return json({ error: 'INVALID_PARAM', message: 'Invalid URL parameter.' }, 400, request, env);
      const existing = await db.prepare('SELECT id, old_image_url, new_image_url FROM then_and_now WHERE id = ? AND deleted_at IS NULL').bind(id).first();
      if (!existing) return json({ error: 'NOT_FOUND', message: 'Comparison not found.' }, 404, request);
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db.prepare('UPDATE then_and_now SET deleted_at = ?, version = ?, updated_at = ? WHERE id = ?').bind(updatedAt, version, updatedAt, id),
        auditStmt(db, user, 'DELETE_THEN_NOW', 'then_and_now', id, { version }),
      ]);
      await deleteR2IfUnused(db, env, [existing.old_image_url, existing.new_image_url]);
      return json({ ok: true, id }, 200, request);
    }

    // MUNICIPAL ANNOUNCEMENTS ("إعلانات البلدية" — Story rings + image-only fullscreen poster)
    if (method === 'GET' && path === '/api/v1/admin/announcements') {
      const { results } = await db
        .prepare('SELECT * FROM announcements WHERE deleted_at IS NULL ORDER BY sort_order DESC, created_at DESC')
        .all();
      return json({ items: (results || []).map(mapAnnouncement) }, 200, request);
    }

    if (method === 'POST' && path === '/api/v1/admin/announcements') {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const parsed = await readJsonBody(request);
      if (!parsed.ok) return json({ error: 'INVALID_JSON', message: parsed.error }, 400, request);
      const v = validateAnnouncement(parsed.data);
      if (!v.ok) return validateErrorResponse(v.issues, request);
      const d = v.data;
      const id = `ann-${crypto.randomUUID().slice(0, 8)}`;
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db.prepare(`
          INSERT INTO announcements (id, title_ar, title_fr, kind, image_url, images_json, starts_at, ends_at, sort_order, is_published, version, created_at, updated_at)
          VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        `).bind(id, d.title_ar, d.title_fr, d.kind, d.image_url, JSON.stringify(d.images || []), d.starts_at, d.ends_at, d.sort_order, d.is_published ? 1 : 0, version, updatedAt, updatedAt),
        auditStmt(db, user, 'CREATE_ANNOUNCEMENT', 'announcement', id, { title_ar: d.title_ar, kind: d.kind, images_count: (d.images || []).length, version }),
      ]);
      const saved = await db.prepare('SELECT * FROM announcements WHERE id = ?').bind(id).first();
      return json({ item: mapAnnouncement(saved) }, 201, request);
    }

    const annImgMatch = path.match(/^\/api\/v1\/admin\/announcements\/([^/]+)\/image$/);
    if (method === 'POST' && annImgMatch) {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const id = safeDecodeParam(annImgMatch[1]);
      if (!id) return json({ error: 'INVALID_PARAM', message: 'Invalid URL parameter.' }, 400, request, env);
      const existing = await db.prepare('SELECT id, image_url, images_json FROM announcements WHERE id = ? AND deleted_at IS NULL').bind(id).first();
      if (!existing) return json({ error: 'NOT_FOUND', message: 'Announcement not found.' }, 404, request);
      const up = await handleImageUpload(request, env);
      if (!up.ok) return json(up.body, up.status, request);
      const curImages = mapAnnouncement(existing).images;
      const nextImages = [up.url, ...curImages.filter((u) => u !== up.url)].slice(0, 15);
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db.prepare('UPDATE announcements SET image_url = ?, images_json = ?, version = ?, updated_at = ? WHERE id = ?').bind(up.url, JSON.stringify(nextImages), version, updatedAt, id),
        auditStmt(db, user, 'UPLOAD_ANNOUNCEMENT_IMAGE', 'announcement', id, { url: up.url, version }),
      ]);
      const saved = await db.prepare('SELECT * FROM announcements WHERE id = ?').bind(id).first();
      return json({ url: up.url, item: mapAnnouncement(saved) }, 201, request);
    }

    const annMatch = path.match(/^\/api\/v1\/admin\/announcements\/([^/]+)$/);
    if (annMatch && method === 'PUT') {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const id = safeDecodeParam(annMatch[1]);
      if (!id) return json({ error: 'INVALID_PARAM', message: 'Invalid URL parameter.' }, 400, request, env);
      const existing = await db.prepare('SELECT id, image_url, images_json FROM announcements WHERE id = ? AND deleted_at IS NULL').bind(id).first();
      if (!existing) return json({ error: 'NOT_FOUND', message: 'Announcement not found.' }, 404, request);
      const parsed = await readJsonBody(request);
      if (!parsed.ok) return json({ error: 'INVALID_JSON', message: parsed.error }, 400, request);
      const v = validateAnnouncement(parsed.data);
      if (!v.ok) return validateErrorResponse(v.issues, request);
      const d = v.data;
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db.prepare(`
          UPDATE announcements SET title_ar = ?, title_fr = ?, kind = ?, image_url = ?, images_json = ?,
            starts_at = ?, ends_at = ?, sort_order = ?, is_published = ?, version = ?, updated_at = ?
          WHERE id = ?
        `).bind(d.title_ar, d.title_fr, d.kind, d.image_url, JSON.stringify(d.images || []), d.starts_at, d.ends_at, d.sort_order, d.is_published ? 1 : 0, version, updatedAt, id),
        auditStmt(db, user, 'UPDATE_ANNOUNCEMENT', 'announcement', id, { kind: d.kind, images_count: (d.images || []).length, is_published: d.is_published, version }),
      ]);
      const prevImgs = mapAnnouncement(existing).images;
      const nextSet = new Set(d.images || []);
      const droppedImgs = prevImgs.filter((u) => !nextSet.has(u));
      if (droppedImgs.length) await deleteR2IfUnused(db, env, droppedImgs);
      const saved = await db.prepare('SELECT * FROM announcements WHERE id = ?').bind(id).first();
      return json({ item: mapAnnouncement(saved) }, 200, request);
    }

    if (annMatch && method === 'DELETE') {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const id = safeDecodeParam(annMatch[1]);
      if (!id) return json({ error: 'INVALID_PARAM', message: 'Invalid URL parameter.' }, 400, request, env);
      const existing = await db.prepare('SELECT id, image_url, images_json FROM announcements WHERE id = ? AND deleted_at IS NULL').bind(id).first();
      if (!existing) return json({ error: 'NOT_FOUND', message: 'Announcement not found.' }, 404, request);
      const oldImgs = mapAnnouncement(existing).images;
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db.prepare('UPDATE announcements SET deleted_at = ?, version = ?, updated_at = ? WHERE id = ?').bind(updatedAt, version, updatedAt, id),
        auditStmt(db, user, 'DELETE_ANNOUNCEMENT', 'announcement', id, { version }),
      ]);
      if (oldImgs.length) await deleteR2IfUnused(db, env, oldImgs);
      return json({ ok: true, id }, 200, request);
    }

    // CHETAIBI DIRECTORY ("دليل شطايبي" — Facilities, Institutions & Services)
    if (method === 'GET' && path === '/api/v1/admin/directory') {
      const { results } = await db
        .prepare('SELECT * FROM directory_items WHERE deleted_at IS NULL ORDER BY sort_order ASC, id ASC')
        .all();
      return json({ items: (results || []).map((d) => ({ ...d, is_published: Boolean(d.is_published) })) }, 200, request);
    }

    if (method === 'POST' && path === '/api/v1/admin/directory') {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const parsed = await readJsonBody(request);
      if (!parsed.ok) return json({ error: 'INVALID_JSON', message: parsed.error }, 400, request);
      const v = validateDirectoryItem(parsed.data);
      if (!v.ok) return validateErrorResponse(v.issues, request);
      const d = v.data;
      const id = `dir-${crypto.randomUUID().slice(0, 8)}`;
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db.prepare(`
          INSERT INTO directory_items (id, name_ar, name_fr, category, description_ar, description_fr, address_ar, phone, opening_hours_ar, latitude, longitude, sort_order, is_published, version, created_at, updated_at)
          VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        `).bind(id, d.name_ar, d.name_fr, d.category, d.description_ar, d.description_fr, d.address_ar, d.phone, d.opening_hours_ar, d.latitude ?? null, d.longitude ?? null, d.sort_order, d.is_published ? 1 : 0, version, updatedAt, updatedAt),
        auditStmt(db, user, 'CREATE_DIRECTORY_ITEM', 'directory_item', id, { name_ar: d.name_ar, category: d.category, version }),
      ]);
      const saved = await db.prepare('SELECT * FROM directory_items WHERE id = ?').bind(id).first();
      return json({ item: { ...saved, is_published: Boolean(saved.is_published) } }, 201, request);
    }

    const dirMatch = path.match(/^\/api\/v1\/admin\/directory\/([^/]+)$/);
    if (dirMatch && method === 'PUT') {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const id = safeDecodeParam(dirMatch[1]);
      if (!id) return json({ error: 'INVALID_PARAM', message: 'Invalid URL parameter.' }, 400, request, env);
      const existing = await db.prepare('SELECT id FROM directory_items WHERE id = ? AND deleted_at IS NULL').bind(id).first();
      if (!existing) return json({ error: 'NOT_FOUND', message: 'Directory item not found.' }, 404, request);
      const parsed = await readJsonBody(request);
      if (!parsed.ok) return json({ error: 'INVALID_JSON', message: parsed.error }, 400, request);
      const v = validateDirectoryItem(parsed.data);
      if (!v.ok) return validateErrorResponse(v.issues, request);
      const d = v.data;
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db.prepare(`
          UPDATE directory_items SET name_ar = ?, name_fr = ?, category = ?, description_ar = ?, description_fr = ?,
            address_ar = ?, phone = ?, opening_hours_ar = ?, latitude = ?, longitude = ?,
            sort_order = ?, is_published = ?, version = ?, updated_at = ?
          WHERE id = ?
        `).bind(d.name_ar, d.name_fr, d.category, d.description_ar, d.description_fr, d.address_ar, d.phone, d.opening_hours_ar, d.latitude ?? null, d.longitude ?? null, d.sort_order, d.is_published ? 1 : 0, version, updatedAt, id),
        auditStmt(db, user, 'UPDATE_DIRECTORY_ITEM', 'directory_item', id, { category: d.category, version }),
      ]);
      const saved = await db.prepare('SELECT * FROM directory_items WHERE id = ?').bind(id).first();
      return json({ item: { ...saved, is_published: Boolean(saved.is_published) } }, 200, request);
    }

    if (dirMatch && method === 'DELETE') {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const id = safeDecodeParam(dirMatch[1]);
      if (!id) return json({ error: 'INVALID_PARAM', message: 'Invalid URL parameter.' }, 400, request, env);
      const existing = await db.prepare('SELECT id FROM directory_items WHERE id = ? AND deleted_at IS NULL').bind(id).first();
      if (!existing) return json({ error: 'NOT_FOUND', message: 'Directory item not found.' }, 404, request);
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db.prepare('UPDATE directory_items SET deleted_at = ?, version = ?, updated_at = ? WHERE id = ?').bind(updatedAt, version, updatedAt, id),
        auditStmt(db, user, 'DELETE_DIRECTORY_ITEM', 'directory_item', id, { version }),
      ]);
      return json({ ok: true, id }, 200, request);
    }

    // ONBOARDING SLIDES (customizable first-launch welcome screen)
    if (method === 'GET' && path === '/api/v1/admin/onboarding') {
      const { results } = await db
        .prepare('SELECT * FROM onboarding_slides WHERE deleted_at IS NULL ORDER BY sort_order ASC, id ASC')
        .all();
      return json({ items: (results || []).map((s) => ({ ...s, is_published: Boolean(s.is_published) })) }, 200, request);
    }

    if (method === 'POST' && path === '/api/v1/admin/onboarding') {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const parsed = await readJsonBody(request);
      if (!parsed.ok) return json({ error: 'INVALID_JSON', message: parsed.error }, 400, request);
      const v = validateOnboardingSlide(parsed.data);
      if (!v.ok) return validateErrorResponse(v.issues, request);
      const d = v.data;
      const id = `onb-${crypto.randomUUID().slice(0, 8)}`;
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db
          .prepare(`
            INSERT INTO onboarding_slides (
              id, badge_ar, badge_fr, title_ar, title_fr, body_ar, body_fr,
              image_url, image_key, accent_color, sort_order, is_published, version, created_at, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
          `)
          .bind(id, d.badge_ar, d.badge_fr, d.title_ar, d.title_fr, d.body_ar, d.body_fr, d.image_url, d.image_key, d.accent_color, d.sort_order, d.is_published ? 1 : 0, version, updatedAt, updatedAt),
        auditStmt(db, user, 'CREATE_ONBOARDING_SLIDE', 'onboarding_slide', id, { version }),
      ]);
      const saved = await db.prepare('SELECT * FROM onboarding_slides WHERE id = ?').bind(id).first();
      return json({ item: { ...saved, is_published: Boolean(saved.is_published) } }, 201, request);
    }

    const onbMatch = path.match(/^\/api\/v1\/admin\/onboarding\/([^/]+)$/);
    if (onbMatch && method === 'PUT') {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const id = safeDecodeParam(onbMatch[1]);
      if (!id) return json({ error: 'INVALID_PARAM', message: 'Invalid URL parameter.' }, 400, request, env);
      const existing = await db.prepare('SELECT id, image_url FROM onboarding_slides WHERE id = ? AND deleted_at IS NULL').bind(id).first();
      if (!existing) return json({ error: 'NOT_FOUND', message: 'Onboarding slide not found.' }, 404, request);
      const parsed = await readJsonBody(request);
      if (!parsed.ok) return json({ error: 'INVALID_JSON', message: parsed.error }, 400, request);
      const v = validateOnboardingSlide(parsed.data);
      if (!v.ok) return validateErrorResponse(v.issues, request);
      const d = v.data;
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db
          .prepare(`
            UPDATE onboarding_slides SET
              badge_ar = ?, badge_fr = ?, title_ar = ?, title_fr = ?, body_ar = ?, body_fr = ?,
              image_url = ?, image_key = ?, accent_color = ?, sort_order = ?, is_published = ?,
              version = ?, updated_at = ?
            WHERE id = ?
          `)
          .bind(d.badge_ar, d.badge_fr, d.title_ar, d.title_fr, d.body_ar, d.body_fr, d.image_url, d.image_key, d.accent_color, d.sort_order, d.is_published ? 1 : 0, version, updatedAt, id),
        auditStmt(db, user, 'UPDATE_ONBOARDING_SLIDE', 'onboarding_slide', id, { version }),
      ]);
      if (existing.image_url && existing.image_url !== d.image_url) {
        await deleteR2IfUnused(db, env, [existing.image_url]);
      }
      const saved = await db.prepare('SELECT * FROM onboarding_slides WHERE id = ?').bind(id).first();
      return json({ item: { ...saved, is_published: Boolean(saved.is_published) } }, 200, request);
    }

    if (onbMatch && method === 'DELETE') {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const id = safeDecodeParam(onbMatch[1]);
      if (!id) return json({ error: 'INVALID_PARAM', message: 'Invalid URL parameter.' }, 400, request, env);
      const existing = await db.prepare('SELECT id, image_url FROM onboarding_slides WHERE id = ? AND deleted_at IS NULL').bind(id).first();
      if (!existing) return json({ error: 'NOT_FOUND', message: 'Onboarding slide not found.' }, 404, request);
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db.prepare('UPDATE onboarding_slides SET deleted_at = ?, is_published = 0, version = ?, updated_at = ? WHERE id = ?').bind(updatedAt, version, updatedAt, id),
        auditStmt(db, user, 'DELETE_ONBOARDING_SLIDE', 'onboarding_slide', id, { version }),
      ]);
      await deleteR2IfUnused(db, env, [existing.image_url]);
      return json({ ok: true, id }, 200, request);
    }
    // HERO MOOD IMAGES (weather-adaptive daily smart cover)
    if (method === 'GET' && path === '/api/v1/admin/hero-moods') {
      await ensureHeroMoodTable(db);
      const { results } = await db
        .prepare('SELECT * FROM hero_mood_images WHERE deleted_at IS NULL ORDER BY sort_order ASC, created_at DESC')
        .all();
const { custom_subtitle_ar, custom_subtitle_fr } = await getHeroCustomSubtitles(db);
      return json(
        { items: (results || []).map((m) => ({ ...m, is_published: Boolean(m.is_published) })), custom_subtitle_ar, custom_subtitle_fr },
        200,
        request
      );
    }

    if (method === 'POST' && path === '/api/v1/admin/hero-moods') {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      await ensureHeroMoodTable(db);
      const parsedBody = await readJsonBody(request);
      if (!parsedBody.ok) return json({ error: 'VALIDATION_ERROR', message: parsedBody.error }, 400, request);
      const body = parsedBody.data || {};
      const rawMood = String(body?.mood || 'sunny').trim().toLowerCase(); const mood = ['sunny', 'cloudy', 'rainy', 'windy'].includes(rawMood) ? rawMood : 'sunny';
      const imageUrl = String(body?.image_url || '').trim();
      const captionAr = String(body?.caption_ar || '').trim().slice(0, 120);
      const captionFr = String(body?.caption_fr || '').trim().slice(0, 120); const subtitleAr = String(body?.subtitle_ar || '').trim().slice(0, 140); const subtitleFr = String(body?.subtitle_fr || '').trim().slice(0, 140); const ctaLabelAr = String(body?.cta_label_ar || '').trim().slice(0, 40); const ctaLabelFr = String(body?.cta_label_fr || '').trim().slice(0, 40); const ctaTarget = String(body?.cta_target || '').trim().slice(0, 240);
      const allowedMoods = new Set(['sunny', 'cloudy', 'rainy', 'windy']);
      if (!allowedMoods.has(mood)) {
        return json({ error: 'VALIDATION_ERROR', message: 'Invalid mood. Use sunny, cloudy, rainy, or windy.' }, 400, request);
      }
      if (!imageUrl) {
        return json({ error: 'VALIDATION_ERROR', message: 'image_url is required.' }, 400, request);
      }
      const id = `hm-${crypto.randomUUID().slice(0, 12)}`;
      const { version, updatedAt } = await bumpSyncVersion(db);
      const maxRow = await db
        .prepare('SELECT COALESCE(MAX(sort_order), 0) AS mx FROM hero_mood_images WHERE deleted_at IS NULL AND mood = ?')
        .bind(mood)
        .first();
      const sortOrder = Number(body?.sort_order ?? ((maxRow?.mx || 0) + 1));
      await db.batch([
        db.prepare(`
          INSERT INTO hero_mood_images (id, mood, image_url, caption_ar, caption_fr, subtitle_ar, subtitle_fr, cta_label_ar, cta_label_fr, cta_target, sort_order, is_published, version, created_at, updated_at)
          VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1, ?, ?, ?)
        `).bind(id, mood, imageUrl, captionAr, captionFr, subtitleAr, subtitleFr, ctaLabelAr, ctaLabelFr, ctaTarget, sortOrder, version, updatedAt, updatedAt),
        auditStmt(db, user, 'CREATE_HERO_MOOD', 'hero_mood_image', id, { mood, version }),
      ]);
      const saved = await db.prepare('SELECT * FROM hero_mood_images WHERE id = ?').bind(id).first();
      return json({ item: { ...saved, is_published: Boolean(saved?.is_published) } }, 201, request);
    }

    const moodMatch = path.match(/^\/api\/v1\/admin\/hero-moods\/([^/]+)$/);
    if (moodMatch && method === 'PUT') { const denied = requireRole(user, ['super_admin', 'editor'], request); if (denied) return denied; await ensureHeroMoodTable(db); const id = safeDecodeParam(moodMatch[1]); if (!id) return json({ error: 'INVALID_PARAM', message: 'Invalid URL parameter.' }, 400, request, env); const existing = await db.prepare('SELECT * FROM hero_mood_images WHERE id = ? AND deleted_at IS NULL').bind(id).first(); if (!existing) return json({ error: 'NOT_FOUND', message: 'Hero slide not found.' }, 404, request); const parsedBody = await readJsonBody(request); if (!parsedBody.ok) return json({ error: 'VALIDATION_ERROR', message: parsedBody.error }, 400, request); const b = parsedBody.data || {}; const nextImg = b.image_url !== undefined ? String(b.image_url || '').trim() : existing.image_url; if (!nextImg) return json({ error: 'VALIDATION_ERROR', message: 'image_url is required.' }, 400, request); const nextCapAr = b.caption_ar !== undefined ? String(b.caption_ar || '').trim().slice(0, 120) : (existing.caption_ar || ''); const nextCapFr = b.caption_fr !== undefined ? String(b.caption_fr || '').trim().slice(0, 120) : (existing.caption_fr || ''); const nextSubAr = b.subtitle_ar !== undefined ? String(b.subtitle_ar || '').trim().slice(0, 140) : (existing.subtitle_ar || ''); const nextSubFr = b.subtitle_fr !== undefined ? String(b.subtitle_fr || '').trim().slice(0, 140) : (existing.subtitle_fr || ''); const nextCtaAr = b.cta_label_ar !== undefined ? String(b.cta_label_ar || '').trim().slice(0, 40) : (existing.cta_label_ar || ''); const nextCtaFr = b.cta_label_fr !== undefined ? String(b.cta_label_fr || '').trim().slice(0, 40) : (existing.cta_label_fr || ''); const nextCtaTarget = b.cta_target !== undefined ? String(b.cta_target || '').trim().slice(0, 240) : (existing.cta_target || ''); const nextOrder = b.sort_order !== undefined ? Number(b.sort_order) : Number(existing.sort_order || 0); const nextPub = b.is_published !== undefined ? (b.is_published ? 1 : 0) : Number(existing.is_published ? 1 : 0); const { version, updatedAt } = await bumpSyncVersion(db); await db.batch([ db.prepare('UPDATE hero_mood_images SET image_url = ?, caption_ar = ?, caption_fr = ?, subtitle_ar = ?, subtitle_fr = ?, cta_label_ar = ?, cta_label_fr = ?, cta_target = ?, sort_order = ?, is_published = ?, version = ?, updated_at = ? WHERE id = ?').bind(nextImg, nextCapAr, nextCapFr, nextSubAr, nextSubFr, nextCtaAr, nextCtaFr, nextCtaTarget, nextOrder, nextPub, version, updatedAt, id), auditStmt(db, user, 'UPDATE_HERO_SLIDE', 'hero_mood_image', id, { version }), ]); if (existing.image_url && existing.image_url !== nextImg) { await deleteR2IfUnused(db, env, [existing.image_url]); } const saved = await db.prepare('SELECT * FROM hero_mood_images WHERE id = ?').bind(id).first(); return json({ item: { ...saved, is_published: Boolean(saved?.is_published) } }, 200, request); } if (moodMatch && method === 'DELETE') {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      await ensureHeroMoodTable(db);
      const id = safeDecodeParam(moodMatch[1]);
      if (!id) return json({ error: 'INVALID_PARAM', message: 'Invalid URL parameter.' }, 400, request, env);
      const existing = await db.prepare('SELECT id, image_url FROM hero_mood_images WHERE id = ? AND deleted_at IS NULL').bind(id).first();
      if (!existing) return json({ error: 'NOT_FOUND', message: 'Hero mood image not found.' }, 404, request);
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db.prepare('UPDATE hero_mood_images SET deleted_at = ?, is_published = 0, version = ?, updated_at = ? WHERE id = ?').bind(updatedAt, version, updatedAt, id),
        auditStmt(db, user, 'DELETE_HERO_MOOD', 'hero_mood_image', id, { version }),
      ]);
      await deleteR2IfUnused(db, env, [existing.image_url]);
      return json({ ok: true, id }, 200, request);
    }
    if (method === 'PUT' && path === '/api/v1/admin/hero-subtitle') {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      await ensureAppSettingsTable(db);
      const parsedBody = await readJsonBody(request);
      if (!parsedBody.ok) return json({ error: 'VALIDATION_ERROR', message: parsedBody.error }, 400, request);
      const body = parsedBody.data || {};
      const customAr = String(body?.custom_subtitle_ar ?? '').trim().slice(0, 120);
      const customFr = String(body?.custom_subtitle_fr ?? '').trim().slice(0, 120);
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db.prepare(`
          INSERT INTO app_settings (key, value, updated_at) VALUES ('hero_custom_subtitle_ar', ?, ?)
          ON CONFLICT(key) DO UPDATE SET value = excluded.value, updated_at = excluded.updated_at
        `).bind(customAr, updatedAt),
        db.prepare(`
          INSERT INTO app_settings (key, value, updated_at) VALUES ('hero_custom_subtitle_fr', ?, ?)
          ON CONFLICT(key) DO UPDATE SET value = excluded.value, updated_at = excluded.updated_at
        `).bind(customFr, updatedAt),
        auditStmt(db, user, 'UPDATE_HERO_SUBTITLE', 'app_settings', 'hero_custom_subtitle', { hasText: Boolean(customAr), version }),
      ]);
      return json({ ok: true, custom_subtitle_ar: customAr, custom_subtitle_fr: customFr }, 200, request);
    }

    // AUDIT LOGS (super_admin ONLY)
    if (method === 'GET' && path === '/api/v1/admin/audit-logs') {
      const denied = requireRole(user, ['super_admin'], request);
      if (denied) return denied;
      const { results } = await db.prepare('SELECT * FROM audit_logs ORDER BY created_at DESC LIMIT 200').all();
      return json({ items: results || [] }, 200, request);
    }
  }

  return json({ error: 'NOT_FOUND', message: 'API route not found.' }, 404, request);
}

async function handleUploads(request, env, url) {
  const key = safeDecodeParam(url.pathname.slice('/uploads/'.length));
  if (!key || key.includes('/') || key.includes('\\') || key.includes('..') || !/^[a-zA-Z0-9._-]+$/.test(key)) {
    return new Response('Not found', { status: 404, headers: BASE_SECURITY_HEADERS });
  }
  const obj = await env.MEDIA.get(key);
  if (!obj) {
    return new Response('Not found', { status: 404, headers: BASE_SECURITY_HEADERS });
  }
  const headers = new Headers();
  obj.writeHttpMetadata(headers);
  Object.entries(BASE_SECURITY_HEADERS).forEach(([k, v]) => headers.set(k, v));
  headers.set('Content-Security-Policy', "default-src 'none'; sandbox");
  headers.set('Content-Disposition', 'inline');
  headers.set('ETag', obj.httpEtag);
  headers.set('Cache-Control', 'public, max-age=31536000, immutable');
  headers.set('Access-Control-Allow-Origin', '*');
  return new Response(obj.body, { status: 200, headers });
}

export default {
  async fetch(request, env) {
    const start = Date.now();
    const url = new URL(request.url);
    let response;
    try {
      if (url.pathname.startsWith('/api/')) {
        response = await handleApi(request, env, url);
      } else if (url.pathname.startsWith('/uploads/')) {
        response = await handleUploads(request, env, url);
      } else if (url.pathname === '/admin' || url.pathname === '/admin/') {
        if (env.ASSETS) {
          response = Response.redirect(new URL('/', url.origin).toString(), 302);
        } else {
          response = json(
            {
              service: 'chetaibi-guide-api',
              status: 'api_live_dashboard_pending_static_upload',
              health: '/api/v1/health',
              message: 'API, D1 database, and R2 media storage are live on Cloudflare. Connect GitHub Workers Builds or run wrangler deploy to attach admin-web static assets.',
            },
            200,
            request
          );
        }
      } else if (env.ASSETS) {
        const assetRes = await env.ASSETS.fetch(request);
        const assetHeaders = new Headers(assetRes.headers);
        Object.entries(BASE_SECURITY_HEADERS).forEach(([k, v]) => assetHeaders.set(k, v));
        if ((assetHeaders.get('Content-Type') || '').toLowerCase().includes('text/html')) {
          assetHeaders.set('Content-Security-Policy', ADMIN_HTML_CSP);
        }
        response = new Response(assetRes.body, {
          status: assetRes.status,
          statusText: assetRes.statusText,
          headers: assetHeaders,
        });
      } else {
        response = json(
          {
            service: 'chetaibi-guide-api',
            status: 'ok',
            runtime: 'cloudflare-workers',
            health: '/api/v1/health',
            endpoints: ['/api/v1/health', '/api/v1/places', '/api/v1/categories', '/api/v1/itineraries', '/api/v1/events', '/api/v1/emergency', '/api/v1/history', '/api/v1/sync'],
            note: 'Static Admin Dashboard assets are ready in cloudflare-worker/public/. Attach them via Workers Builds (GitHub) or wrangler deploy.',
          },
          200,
          request
        );
      }
    } catch (err) {
      const msg = err instanceof Error ? err.message : String(err);
      console.log(JSON.stringify({ level: 'error', method: request.method, path: url.pathname, error: msg }));
      if (msg.includes('UNIQUE constraint failed')) {
        response = json({ error: 'CONFLICT', message: 'Record with this unique value already exists.' }, 409, request);
      } else {
        response = json({ error: 'INTERNAL_ERROR', message: 'An unexpected server error occurred.' }, 500, request);
      }
    }
    if (url.pathname.startsWith('/api/') && request.headers.get('Origin')) {
      const apiHeaders = new Headers(response.headers);
      const origin = request.headers.get('Origin') || '';
      if (isAllowedOrigin(origin, request, env)) {
        apiHeaders.set('Access-Control-Allow-Origin', origin);
      } else {
        apiHeaders.delete('Access-Control-Allow-Origin');
      }
      apiHeaders.set('Vary', 'Origin');
      response = new Response(response.body, {
        status: response.status,
        statusText: response.statusText,
        headers: apiHeaders,
      });
    }
    console.log(
      JSON.stringify({
        level: 'info',
        method: request.method,
        path: url.pathname,
        status: response.status,
        ms: Date.now() - start,
      })
    );
    return response;
  },
};
