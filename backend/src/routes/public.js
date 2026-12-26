const express = require('express');
const { getCurrentVersion } = require('../db/database');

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

function getMediaMap(db) {
  const rows = db.prepare(`
    SELECT id, place_id, url, caption_ar, caption_fr, license_note, sort_order
    FROM place_media ORDER BY sort_order ASC, created_at ASC
  `).all();
  const map = new Map();
  for (const r of rows) {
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

function createPublicRouter(db) {
  const router = express.Router();

  router.get('/health', (_req, res) => {
    const meta = getCurrentVersion(db);
    res.json({
      status: 'ok',
      service: 'chetaibi-guide-api',
      global_version: meta.global_version,
      last_changed_at: meta.last_changed_at,
      timestamp: new Date().toISOString(),
    });
  });

  router.get('/categories', (_req, res) => {
    const rows = db.prepare('SELECT * FROM categories ORDER BY sort_order ASC').all();
    res.json({ items: rows });
  });

  router.get('/places', (req, res) => {
    const { category, q, featured } = req.query;
    const clauses = ['p.is_published = 1', 'p.deleted_at IS NULL'];
    const params = [];

    if (category && typeof category === 'string' && category !== 'all') {
      clauses.push('(c.slug = ? OR p.category_id = ?)');
      params.push(category, category);
    }
    if (featured === '1' || featured === 'true') {
      clauses.push('p.is_featured = 1');
    }
    if (q && typeof q === 'string' && q.trim().length > 0) {
      const escaped = q.trim().slice(0, 100).replace(/[\\%_]/g, '\\$&');
      const like = `%${escaped}%`;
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
    const rows = db.prepare(sql).all(...params);
    const mediaMap = getMediaMap(db);
    res.json({ items: rows.map((r) => mapPlace(r, mediaMap.get(r.id) || [])) });
  });

  router.get('/places/:id', (req, res) => {
    const row = db.prepare(`
      SELECT p.*,
        COALESCE(AVG(CASE WHEN r.status = 'approved' THEN r.rating END), 0) AS avg_rating,
        COUNT(CASE WHEN r.status = 'approved' THEN 1 END) AS review_count
      FROM places p
      LEFT JOIN reviews r ON r.place_id = p.id
      WHERE (p.id = ? OR p.slug = ?) AND p.is_published = 1 AND p.deleted_at IS NULL
      GROUP BY p.id
    `).get(req.params.id, req.params.id);

    if (!row) {
      return res.status(404).json({ error: 'NOT_FOUND', message: 'Place not found.' });
    }
    const reviews = db.prepare(`
      SELECT id, author_name, rating, comment, created_at
      FROM reviews
      WHERE place_id = ? AND status = 'approved'
      ORDER BY created_at DESC
      LIMIT 50
    `).all(row.id);

    const media = db.prepare(`
      SELECT id, url, caption_ar, caption_fr, license_note
      FROM place_media WHERE place_id = ? ORDER BY sort_order ASC, created_at ASC
    `).all(row.id);

    return res.json({ item: mapPlace(row, media), reviews, media });
  });

  router.get('/itineraries', (_req, res) => {
    const items = db.prepare(`
      SELECT * FROM itineraries WHERE is_published = 1 AND deleted_at IS NULL ORDER BY updated_at DESC
    `).all();
    const stopsStmt = db.prepare(`
      SELECT s.id, s.place_id, s.stop_order, s.note_ar, s.note_fr,
             p.name_ar AS place_name_ar, p.name_fr AS place_name_fr,
             p.latitude, p.longitude, p.image_key, p.image_url
      FROM itinerary_stops s
      JOIN places p ON p.id = s.place_id
      WHERE s.itinerary_id = ? AND p.deleted_at IS NULL
      ORDER BY s.stop_order ASC
    `);
    res.json({
      items: items.map((it) => ({
        ...it,
        is_published: Boolean(it.is_published),
        stops: stopsStmt.all(it.id),
      })),
    });
  });

  router.get('/events', (_req, res) => {
    const items = db.prepare(`
      SELECT * FROM events WHERE is_published = 1 AND deleted_at IS NULL ORDER BY COALESCE(starts_at, updated_at) DESC
    `).all();
    res.json({ items: items.map((e) => ({ ...e, is_published: Boolean(e.is_published) })) });
  });

  router.get('/emergency', (_req, res) => {
    const items = db.prepare(`
      SELECT * FROM emergency_contacts WHERE deleted_at IS NULL ORDER BY priority ASC
    `).all();
    res.json({ items });
  });

  router.get('/history', (_req, res) => {
    const items = db.prepare('SELECT * FROM history_entries ORDER BY sort_order ASC').all();
    res.json({ items });
  });

  // Differential offline-first sync endpoint
  router.get('/sync', (req, res) => {
    const sinceVersion = Math.max(0, Number.parseInt(String(req.query.sinceVersion || '0'), 10) || 0);
    const meta = getCurrentVersion(db);
    const mediaMap = getMediaMap(db);

    const categories = db.prepare('SELECT * FROM categories WHERE version > ? ORDER BY sort_order ASC').all(sinceVersion);
    const placesRows = db.prepare(`
      SELECT p.*,
        COALESCE(AVG(CASE WHEN r.status = 'approved' THEN r.rating END), 0) AS avg_rating,
        COUNT(CASE WHEN r.status = 'approved' THEN 1 END) AS review_count
      FROM places p
      LEFT JOIN reviews r ON r.place_id = p.id
      WHERE p.version > ? AND (p.is_published = 1 OR p.deleted_at IS NOT NULL)
      GROUP BY p.id
      ORDER BY p.version ASC
    `).all(sinceVersion);

    const itineraries = db.prepare('SELECT * FROM itineraries WHERE version > ? AND (is_published = 1 OR deleted_at IS NOT NULL)').all(sinceVersion);
    const stopsStmt = db.prepare('SELECT * FROM itinerary_stops WHERE itinerary_id = ? ORDER BY stop_order ASC');

    const events = db.prepare('SELECT * FROM events WHERE version > ? AND (is_published = 1 OR deleted_at IS NOT NULL)').all(sinceVersion);
    const emergency = db.prepare('SELECT * FROM emergency_contacts WHERE version > ?').all(sinceVersion);
    const history = db.prepare('SELECT * FROM history_entries WHERE version > ? ORDER BY sort_order ASC').all(sinceVersion);

    res.json({
      latest_version: meta.global_version,
      since_version: sinceVersion,
      server_time: new Date().toISOString(),
      categories,
      places: placesRows.map((r) => mapPlace(r, mediaMap.get(r.id) || [])),
      itineraries: itineraries.map((it) => ({
        ...it,
        is_published: Boolean(it.is_published),
        stops: stopsStmt.all(it.id),
      })),
      events: events.map((e) => ({ ...e, is_published: Boolean(e.is_published) })),
      emergency_contacts: emergency,
      history_entries: history,
    });
  });

  return router;
}

module.exports = { createPublicRouter, mapPlace, getMediaMap };
