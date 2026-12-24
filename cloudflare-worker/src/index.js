import { getJwtExpiresLabel, hashPassword, signJwt, verifyJwt, verifyPassword } from './crypto.js';
import {
  validateEmergency,
  validateEvent,
  validateItinerary,
  validateLocationPatch,
  validateLogin,
  validateModeration,
  validatePlace,
  validateReportCreate,
  validateReportStatus,
  validateReviewCreate,
  validateUserCreate,
  validateUserUpdate,
} from './validation.js';

const MAX_UPLOAD_BYTES = 10 * 1024 * 1024;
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
};

function corsHeaders(request) {
  const origin = request.headers.get('Origin') || '*';
  return {
    'Access-Control-Allow-Origin': origin,
    'Access-Control-Allow-Methods': 'GET, POST, PUT, PATCH, DELETE, OPTIONS',
    'Access-Control-Allow-Headers': 'Content-Type, Authorization',
    'Access-Control-Max-Age': '86400',
    Vary: 'Origin',
  };
}

function json(data, status = 200, request = null) {
  const headers = {
    'Content-Type': 'application/json; charset=utf-8',
    ...BASE_SECURITY_HEADERS,
    ...(request ? corsHeaders(request) : {}),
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
  const text = await request.text();
  if (!text) return { ok: true, data: {} };
  if (text.length > 256 * 1024) return { ok: false, error: 'Payload too large' };
  try {
    return { ok: true, data: JSON.parse(text) };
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
    bytes[3] === 0x38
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

async function handleImageUpload(request, env) {
  const form = await request.formData();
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
    return { ok: false, response: json({ error: 'UNAUTHORIZED', message: 'Authentication token required.' }, 401, request) };
  }
  const token = header.slice(7).trim();
  const payload = await verifyJwt(token, env.JWT_SECRET);
  if (!payload) {
    return { ok: false, response: json({ error: 'INVALID_TOKEN', message: 'Invalid or expired token.' }, 401, request) };
  }
  const user = await env.DB
    .prepare('SELECT id, email, full_name, role, is_active FROM users WHERE id = ?')
    .bind(payload.sub)
    .first();
  if (!user || !user.is_active) {
    return { ok: false, response: json({ error: 'UNAUTHORIZED', message: 'Account inactive or not found.' }, 401, request) };
  }
  return { ok: true, user };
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
    return new Response(null, { status: 204, headers: corsHeaders(request) });
  }

  // --- PUBLIC ---
  if (method === 'GET' && path === '/api/v1/health') {
    const meta = await getCurrentVersion(db);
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
      request
    );
  }

  if (method === 'GET' && path === '/api/v1/categories') {
    const { results } = await db.prepare('SELECT * FROM categories ORDER BY sort_order ASC').all();
    return json({ items: results || [] }, 200, request);
  }

  if (method === 'GET' && path === '/api/v1/places') {
    const category = url.searchParams.get('category');
    const q = url.searchParams.get('q');
    const featured = url.searchParams.get('featured');
    const clauses = ['p.is_published = 1', 'p.deleted_at IS NULL'];
    const params = [];

    if (category && category !== 'all') {
      clauses.push('(c.slug = ? OR p.category_id = ?)');
      params.push(category, category);
    }
    if (featured === '1' || featured === 'true') {
      clauses.push('p.is_featured = 1');
    }
    if (q && q.trim().length > 0) {
      const like = `%${q.trim()}%`;
      clauses.push('(p.name_ar LIKE ? OR p.name_fr LIKE ? OR p.summary_ar LIKE ? OR p.summary_fr LIKE ?)');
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
    return json({ items: (rows || []).map((r) => mapPlace(r, mediaMap.get(r.id) || [])) }, 200, request);
  }

  const placeDetailMatch = path.match(/^\/api\/v1\/places\/([^/]+)$/);
  if (method === 'GET' && placeDetailMatch) {
    const key = decodeURIComponent(placeDetailMatch[1]);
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
    const { results } = await db.prepare('SELECT * FROM history_entries ORDER BY sort_order ASC').all();
    return json({ items: results || [] }, 200, request);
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
          WHERE p.version > ? AND (p.is_published = 1 OR p.deleted_at IS NOT NULL)
          GROUP BY p.id
          ORDER BY p.version ASC
        `)
        .bind(sinceVersion)
        .all(),
      db.prepare('SELECT * FROM itineraries WHERE version > ? AND (is_published = 1 OR deleted_at IS NOT NULL)').bind(sinceVersion).all(),
      db.prepare('SELECT * FROM itinerary_stops ORDER BY stop_order ASC').all(),
      db.prepare('SELECT * FROM events WHERE version > ? AND (is_published = 1 OR deleted_at IS NOT NULL)').bind(sinceVersion).all(),
      db.prepare('SELECT * FROM emergency_contacts WHERE version > ?').bind(sinceVersion).all(),
      db.prepare('SELECT * FROM history_entries WHERE version > ? ORDER BY sort_order ASC').bind(sinceVersion).all(),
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
      },
      200,
      request
    );
  }

  // --- AUTH ---
  if (method === 'POST' && path === '/api/v1/auth/login') {
    const parsed = await readJsonBody(request);
    if (!parsed.ok) return json({ error: 'INVALID_JSON', message: parsed.error }, 400, request);
    const v = validateLogin(parsed.data);
    if (!v.ok) return validateErrorResponse(v.issues, request);
    const email = v.data.email.toLowerCase();

    // Basic D1-backed lockout against credential stuffing (>10 failed attempts in 15 min)
    const since = new Date(Date.now() - 15 * 60 * 1000).toISOString();
    const failedRow = await db
      .prepare("SELECT COUNT(*) AS c FROM audit_logs WHERE action = 'LOGIN_FAILED' AND actor_email = ? AND created_at > ?")
      .bind(email, since)
      .first();
    if ((failedRow?.c || 0) >= 10) {
      return json({ error: 'RATE_LIMITED', message: 'Too many failed login attempts. Try again in 15 minutes.' }, 429, request);
    }

    const user = await db.prepare('SELECT * FROM users WHERE email = ?').bind(email).first();
    const passOk = user && user.is_active ? await verifyPassword(v.data.password, user.password_hash) : false;
    if (!user || !user.is_active || !passOk) {
      await writeAuditLog(db, { id: null, email }, 'LOGIN_FAILED', 'auth', '', {});
      return json({ error: 'INVALID_CREDENTIALS', message: 'Invalid email or password.' }, 401, request);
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
      request
    );
  }

  if (method === 'GET' && path === '/api/v1/auth/me') {
    const auth = await authenticate(request, env);
    if (!auth.ok) return auth.response;
    return json({ user: auth.user }, 200, request);
  }

  // --- COMMUNITY ---
  if (method === 'POST' && path === '/api/v1/community/reviews') {
    const parsed = await readJsonBody(request);
    if (!parsed.ok) return json({ error: 'INVALID_JSON', message: parsed.error }, 400, request);
    const v = validateReviewCreate(parsed.data);
    if (!v.ok) return validateErrorResponse(v.issues, request);
    const data = v.data;

    const place = await db
      .prepare('SELECT id FROM places WHERE id = ? AND is_published = 1 AND deleted_at IS NULL')
      .bind(data.place_id)
      .first();
    if (!place) return json({ error: 'PLACE_NOT_FOUND', message: 'Place does not exist.' }, 404, request);

    if (data.client_uuid) {
      const existing = await db.prepare('SELECT id, status FROM reviews WHERE client_uuid = ?').bind(data.client_uuid).first();
      if (existing) return json({ id: existing.id, status: existing.status, deduplicated: true }, 200, request);
    }

    const id = crypto.randomUUID();
    const now = new Date().toISOString();
    await db
      .prepare("INSERT INTO reviews (id, place_id, author_name, rating, comment, status, client_uuid, created_at) VALUES (?, ?, ?, ?, ?, 'pending', ?, ?)")
      .bind(id, data.place_id, data.author_name, data.rating, data.comment, data.client_uuid || null, now)
      .run();
    return json({ id, status: 'pending', message: 'Review submitted and awaiting moderation.' }, 201, request);
  }

  if (method === 'POST' && path === '/api/v1/community/reports') {
    const parsed = await readJsonBody(request);
    if (!parsed.ok) return json({ error: 'INVALID_JSON', message: parsed.error }, 400, request);
    const v = validateReportCreate(parsed.data);
    if (!v.ok) return validateErrorResponse(v.issues, request);
    const data = v.data;

    if (data.place_id) {
      const place = await db.prepare('SELECT id FROM places WHERE id = ? AND deleted_at IS NULL').bind(data.place_id).first();
      if (!place) return json({ error: 'PLACE_NOT_FOUND', message: 'Referenced place does not exist.' }, 404, request);
    }

    if (data.client_uuid) {
      const existing = await db.prepare('SELECT id, status FROM community_reports WHERE client_uuid = ?').bind(data.client_uuid).first();
      if (existing) return json({ id: existing.id, status: existing.status, deduplicated: true }, 200, request);
    }

    const id = crypto.randomUUID();
    const now = new Date().toISOString();
    await db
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
      )
      .run();
    return json({ id, status: 'open', message: 'Report received and queued for review.' }, 201, request);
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
      const placeId = decodeURIComponent(coverMatch[1]);
      const existing = await db.prepare('SELECT id, slug FROM places WHERE id = ? AND deleted_at IS NULL').bind(placeId).first();
      if (!existing) return json({ error: 'NOT_FOUND', message: 'Place not found.' }, 404, request);
      const up = await handleImageUpload(request, env);
      if (!up.ok) return json(up.body, up.status, request);
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db.prepare('UPDATE places SET image_url = ?, version = ?, updated_at = ? WHERE id = ?').bind(up.url, version, updatedAt, placeId),
        auditStmt(db, user, 'UPLOAD_PLACE_COVER', 'place', placeId, { url: up.url, size: up.size, version }),
      ]);
      const item = await getPlaceWithMedia(db, placeId);
      return json({ url: up.url, item }, 201, request);
    }

    const mediaAddMatch = path.match(/^\/api\/v1\/admin\/places\/([^/]+)\/media$/);
    if (method === 'POST' && mediaAddMatch) {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const placeId = decodeURIComponent(mediaAddMatch[1]);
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
      const mediaId = decodeURIComponent(mediaDelMatch[1]);
      const row = await db.prepare('SELECT id, place_id, url FROM place_media WHERE id = ?').bind(mediaId).first();
      if (!row) return json({ error: 'NOT_FOUND', message: 'Media not found.' }, 404, request);
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db.prepare('DELETE FROM place_media WHERE id = ?').bind(mediaId),
        db.prepare('UPDATE places SET version = ?, updated_at = ? WHERE id = ?').bind(version, updatedAt, row.place_id),
        auditStmt(db, user, 'DELETE_PLACE_MEDIA', 'place_media', mediaId, { place_id: row.place_id, url: row.url, version }),
      ]);
      if (typeof row.url === 'string' && row.url.startsWith('/uploads/')) {
        const key = row.url.slice('/uploads/'.length);
        if (key && !key.includes('/') && !key.includes('..')) {
          await env.MEDIA.delete(key);
        }
      }
      return json({ ok: true, id: mediaId }, 200, request);
    }

    const locMatch = path.match(/^\/api\/v1\/admin\/places\/([^/]+)\/location$/);
    if (method === 'PATCH' && locMatch) {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const placeId = decodeURIComponent(locMatch[1]);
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
        auditStmt(db, user, 'CREATE_PLACE', 'place', id, { slug: d.slug, version }),
      ]);
      const item = await getPlaceWithMedia(db, id);
      return json({ item }, 201, request);
    }

    const adminPlaceMatch = path.match(/^\/api\/v1\/admin\/places\/([^/]+)$/);
    if (adminPlaceMatch && method === 'PUT') {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const placeId = decodeURIComponent(adminPlaceMatch[1]);
      const existing = await db.prepare('SELECT id FROM places WHERE id = ? AND deleted_at IS NULL').bind(placeId).first();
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
      const item = await getPlaceWithMedia(db, placeId);
      return json({ item }, 200, request);
    }

    if (adminPlaceMatch && method === 'DELETE') {
      const denied = requireRole(user, ['super_admin'], request);
      if (denied) return denied;
      const placeId = decodeURIComponent(adminPlaceMatch[1]);
      const existing = await db.prepare('SELECT id, slug FROM places WHERE id = ? AND deleted_at IS NULL').bind(placeId).first();
      if (!existing) return json({ error: 'NOT_FOUND', message: 'Place not found.' }, 404, request);
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db.prepare('UPDATE places SET deleted_at = ?, is_published = 0, version = ?, updated_at = ? WHERE id = ?').bind(updatedAt, version, updatedAt, placeId),
        auditStmt(db, user, 'DELETE_PLACE', 'place', placeId, { slug: existing.slug, version }),
      ]);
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
      const id = `itn-${crypto.randomUUID().slice(0, 8)}`;
      const { version, updatedAt } = await bumpSyncVersion(db);
      const stmts = [
        db
          .prepare(`
            INSERT INTO itineraries (
              id, title_ar, title_fr, summary_ar, summary_fr, distance_km,
              duration_minutes, difficulty, image_key, is_published, version, created_at, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
          `)
          .bind(id, d.title_ar, d.title_fr, d.summary_ar, d.summary_fr, d.distance_km, d.duration_minutes, d.difficulty, d.image_key, d.is_published ? 1 : 0, version, updatedAt, updatedAt),
        ...d.stops.map((s) =>
          db
            .prepare('INSERT INTO itinerary_stops (id, itinerary_id, place_id, stop_order, note_ar, note_fr) VALUES (?, ?, ?, ?, ?, ?)')
            .bind(`stp-${crypto.randomUUID().slice(0, 8)}`, id, s.place_id, s.stop_order, s.note_ar, s.note_fr)
        ),
        auditStmt(db, user, 'CREATE_ITINERARY', 'itinerary', id, { version }),
      ];
      await db.batch(stmts);
      const saved = await db.prepare('SELECT * FROM itineraries WHERE id = ?').bind(id).first();
      return json({ item: saved }, 201, request);
    }

    const itnMatch = path.match(/^\/api\/v1\/admin\/itineraries\/([^/]+)$/);
    if (method === 'DELETE' && itnMatch) {
      const denied = requireRole(user, ['super_admin'], request);
      if (denied) return denied;
      const id = decodeURIComponent(itnMatch[1]);
      const existing = await db.prepare('SELECT id FROM itineraries WHERE id = ? AND deleted_at IS NULL').bind(id).first();
      if (!existing) return json({ error: 'NOT_FOUND', message: 'Itinerary not found.' }, 404, request);
      const { version, updatedAt } = await bumpSyncVersion(db);
      await db.batch([
        db.prepare('UPDATE itineraries SET deleted_at = ?, is_published = 0, version = ?, updated_at = ? WHERE id = ?').bind(updatedAt, version, updatedAt, id),
        auditStmt(db, user, 'DELETE_ITINERARY', 'itinerary', id, { version }),
      ]);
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
    if (method === 'DELETE' && evtMatch) {
      const denied = requireRole(user, ['super_admin', 'editor'], request);
      if (denied) return denied;
      const id = decodeURIComponent(evtMatch[1]);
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
      const id = decodeURIComponent(emgMatch[1]);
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
          .prepare('SELECT r.*, p.name_ar AS place_name_ar, p.name_fr AS place_name_fr FROM reviews r JOIN places p ON p.id = r.place_id WHERE r.status = ? ORDER BY r.created_at DESC')
          .bind(status);
      } else {
        stmt = db.prepare('SELECT r.*, p.name_ar AS place_name_ar, p.name_fr AS place_name_fr FROM reviews r JOIN places p ON p.id = r.place_id ORDER BY r.created_at DESC');
      }
      const { results } = await stmt.all();
      return json({ items: results || [] }, 200, request);
    }

    const revMatch = path.match(/^\/api\/v1\/admin\/reviews\/([^/]+)$/);
    if (method === 'PATCH' && revMatch) {
      const denied = requireRole(user, ['super_admin', 'editor', 'moderator'], request);
      if (denied) return denied;
      const id = decodeURIComponent(revMatch[1]);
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
      const id = decodeURIComponent(repMatch[1]);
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
      const targetId = decodeURIComponent(usrMatch[1]);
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
      const hash = d.password ? await hashPassword(d.password) : target.password_hash;
      await db.batch([
        db.prepare('UPDATE users SET full_name = ?, role = ?, is_active = ?, password_hash = ?, updated_at = ? WHERE id = ?').bind(fullName, role, isActive, hash, now, targetId),
        auditStmt(db, user, 'UPDATE_USER', 'user', targetId, { role, is_active: Boolean(isActive) }),
      ]);
      return json({ ok: true }, 200, request);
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
  const key = decodeURIComponent(url.pathname.slice('/uploads/'.length));
  if (!key || key.includes('/') || key.includes('\\') || key.includes('..') || !/^[a-zA-Z0-9._-]+$/.test(key)) {
    return new Response('Not found', { status: 404, headers: BASE_SECURITY_HEADERS });
  }
  const obj = await env.MEDIA.get(key);
  if (!obj) {
    return new Response('Not found', { status: 404, headers: BASE_SECURITY_HEADERS });
  }
  const headers = new Headers(BASE_SECURITY_HEADERS);
  obj.writeHttpMetadata(headers);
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
        response = await env.ASSETS.fetch(request);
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
