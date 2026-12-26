const crypto = require('node:crypto');
const fs = require('node:fs');
const express = require('express');
const bcrypt = require('bcryptjs');
const { z } = require('zod');
const { bumpSyncVersion, getCurrentVersion, runInTransaction } = require('../db/database');
const { validateBody, writeAuditLog } = require('../middleware/security');
const { detectImageMagicBytes } = require('../middleware/upload');
const {
  placeSchema,
  itinerarySchema,
  eventSchema,
  emergencySchema,
  userCreateSchema,
  userUpdateSchema,
  moderationSchema,
  reportStatusSchema,
} = require('../utils/validation');
const { mapPlace, getMediaMap } = require('./public');

function cleanupUploadedFile(file) {
  if (file?.path) {
    try { fs.unlinkSync(file.path); } catch { /* ignore */ }
  }
}

const locationPatchSchema = z.object({
  latitude: z.number().min(36.0).max(38.0),
  longitude: z.number().min(6.0).max(9.0),
  coordinates_verified: z.boolean().optional().default(true),
});

function createAdminRouter(db, authMiddleware, uploader) {
  const router = express.Router();
  const { requireAuth, requireRole } = authMiddleware;

  router.use(requireAuth);

  // Dashboard metrics
  router.get('/stats', (_req, res) => {
    const meta = getCurrentVersion(db);
    const totalPlaces = db.prepare('SELECT COUNT(*) AS c FROM places WHERE deleted_at IS NULL').get().c;
    const publishedPlaces = db.prepare('SELECT COUNT(*) AS c FROM places WHERE is_published = 1 AND deleted_at IS NULL').get().c;
    const pendingCheckPlaces = db.prepare("SELECT COUNT(*) AS c FROM places WHERE verification_status != 'verified' AND deleted_at IS NULL").get().c;
    const totalItineraries = db.prepare('SELECT COUNT(*) AS c FROM itineraries WHERE deleted_at IS NULL').get().c;
    const totalEvents = db.prepare('SELECT COUNT(*) AS c FROM events WHERE deleted_at IS NULL').get().c;
    const pendingReviews = db.prepare("SELECT COUNT(*) AS c FROM reviews WHERE status = 'pending'").get().c;
    const openReports = db.prepare("SELECT COUNT(*) AS c FROM community_reports WHERE status IN ('open', 'in_review')").get().c;
    const activeUsers = db.prepare('SELECT COUNT(*) AS c FROM users WHERE is_active = 1').get().c;
    const totalMedia = db.prepare('SELECT COUNT(*) AS c FROM place_media').get().c;

    const byCategory = db.prepare(`
      SELECT c.id, c.slug, c.name_ar, c.name_fr, COUNT(p.id) AS count
      FROM categories c
      LEFT JOIN places p ON p.category_id = c.id AND p.deleted_at IS NULL
      GROUP BY c.id
      ORDER BY c.sort_order ASC
    `).all();

    const byVerification = db.prepare(`
      SELECT verification_status AS status, COUNT(*) AS count
      FROM places WHERE deleted_at IS NULL
      GROUP BY verification_status
    `).all();

    res.json({
      sync: meta,
      counts: {
        totalPlaces,
        publishedPlaces,
        pendingCheckPlaces,
        totalItineraries,
        totalEvents,
        pendingReviews,
        openReports,
        activeUsers,
        totalMedia,
      },
      byCategory,
      byVerification,
    });
  });

  // Upload standalone image (used by Place form cover picker)
  router.post('/upload', requireRole('super_admin', 'editor'), uploader.single('image'), (req, res) => {
    if (!req.file) {
      return res.status(400).json({ error: 'NO_FILE', message: 'Image file field "image" is required.' });
    }
    const detectedMime = detectImageMagicBytes(req.file.path);
    if (!detectedMime) {
      cleanupUploadedFile(req.file);
      return res.status(400).json({ error: 'INVALID_FILE_TYPE', message: 'File content is not a valid image (JPEG, PNG, WebP, GIF).' });
    }
    const url = `/uploads/${req.file.filename}`;
    writeAuditLog(db, req.user, 'UPLOAD_IMAGE', 'media', req.file.filename, { size: req.file.size, mimetype: detectedMime });
    return res.status(201).json({ url, filename: req.file.filename, size: req.file.size });
  });

  // Direct quick upload cover image for an existing place (bumps sync version immediately!)
  router.post('/places/:id/cover', requireRole('super_admin', 'editor'), uploader.single('image'), (req, res) => {
    if (!req.file) return res.status(400).json({ error: 'NO_FILE', message: 'Image file field "image" is required.' });
    const existing = db.prepare('SELECT id, slug FROM places WHERE id = ? AND deleted_at IS NULL').get(req.params.id);
    if (!existing) {
      cleanupUploadedFile(req.file);
      return res.status(404).json({ error: 'NOT_FOUND', message: 'Place not found.' });
    }
    if (!detectImageMagicBytes(req.file.path)) {
      cleanupUploadedFile(req.file);
      return res.status(400).json({ error: 'INVALID_FILE_TYPE', message: 'File content is not a valid image.' });
    }

    const url = `/uploads/${req.file.filename}`;
    const updated = runInTransaction(db, () => {
      const { version, updatedAt } = bumpSyncVersion(db);
      db.prepare('UPDATE places SET image_url = ?, version = ?, updated_at = ? WHERE id = ?')
        .run(url, version, updatedAt, req.params.id);
      writeAuditLog(db, req.user, 'UPLOAD_PLACE_COVER', 'place', req.params.id, { url, size: req.file.size, version });
      return db.prepare('SELECT * FROM places WHERE id = ?').get(req.params.id);
    });
    const media = db.prepare('SELECT id, url, caption_ar, caption_fr, license_note FROM place_media WHERE place_id = ? ORDER BY sort_order ASC').all(req.params.id);
    return res.status(201).json({ url, item: mapPlace(updated, media) });
  });

  // Add gallery image to a place
  router.post('/places/:id/media', requireRole('super_admin', 'editor'), uploader.single('image'), (req, res) => {
    if (!req.file) return res.status(400).json({ error: 'NO_FILE', message: 'Image file field "image" is required.' });
    const existing = db.prepare('SELECT id FROM places WHERE id = ? AND deleted_at IS NULL').get(req.params.id);
    if (!existing) {
      cleanupUploadedFile(req.file);
      return res.status(404).json({ error: 'NOT_FOUND', message: 'Place not found.' });
    }
    if (!detectImageMagicBytes(req.file.path)) {
      cleanupUploadedFile(req.file);
      return res.status(400).json({ error: 'INVALID_FILE_TYPE', message: 'File content is not a valid image.' });
    }

    const url = `/uploads/${req.file.filename}`;
    const captionAr = String(req.body?.caption_ar || '').slice(0, 200);
    const captionFr = String(req.body?.caption_fr || '').slice(0, 200);
    const licenseNote = String(req.body?.license_note || '').slice(0, 200);
    const mediaId = `med-${crypto.randomUUID().slice(0, 8)}`;

    runInTransaction(db, () => {
      const { version, updatedAt } = bumpSyncVersion(db);
      const countRow = db.prepare('SELECT COUNT(*) AS c FROM place_media WHERE place_id = ?').get(req.params.id);
      db.prepare(`
        INSERT INTO place_media (id, place_id, url, caption_ar, caption_fr, license_note, sort_order, created_at)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?)
      `).run(mediaId, req.params.id, url, captionAr, captionFr, licenseNote, countRow.c + 1, updatedAt);
      // Bump parent place version so Android sync picks up new gallery photo
      db.prepare('UPDATE places SET version = ?, updated_at = ? WHERE id = ?').run(version, updatedAt, req.params.id);
      writeAuditLog(db, req.user, 'ADD_PLACE_MEDIA', 'place_media', mediaId, { place_id: req.params.id, url, version });
    });

    return res.status(201).json({
      item: { id: mediaId, place_id: req.params.id, url, caption_ar: captionAr, caption_fr: captionFr, license_note: licenseNote },
    });
  });

  // Delete gallery image
  router.delete('/media/:mediaId', requireRole('super_admin', 'editor'), (req, res) => {
    const row = db.prepare('SELECT id, place_id, url FROM place_media WHERE id = ?').get(req.params.mediaId);
    if (!row) return res.status(404).json({ error: 'NOT_FOUND', message: 'Media not found.' });
    runInTransaction(db, () => {
      const { version, updatedAt } = bumpSyncVersion(db);
      db.prepare('DELETE FROM place_media WHERE id = ?').run(req.params.mediaId);
      db.prepare('UPDATE places SET version = ?, updated_at = ? WHERE id = ?').run(version, updatedAt, row.place_id);
      writeAuditLog(db, req.user, 'DELETE_PLACE_MEDIA', 'place_media', req.params.mediaId, { place_id: row.place_id, url: row.url, version });
    });
    return res.json({ ok: true, id: req.params.mediaId });
  });

  // Quick update place coordinates directly from Admin Interactive Map
  router.patch('/places/:id/location', requireRole('super_admin', 'editor'), validateBody(locationPatchSchema), (req, res) => {
    const existing = db.prepare('SELECT id FROM places WHERE id = ? AND deleted_at IS NULL').get(req.params.id);
    if (!existing) return res.status(404).json({ error: 'NOT_FOUND', message: 'Place not found.' });
    const { latitude, longitude, coordinates_verified } = req.validatedBody;
    const updated = runInTransaction(db, () => {
      const { version, updatedAt } = bumpSyncVersion(db);
      const nextVerification = coordinates_verified ? 'verified' : 'pending_field_check';
      db.prepare(`
        UPDATE places
        SET latitude = ?, longitude = ?, coordinates_verified = ?,
            verification_status = CASE WHEN verification_status = 'pending_field_check' AND ? = 1 THEN 'verified' ELSE verification_status END,
            version = ?, updated_at = ?
        WHERE id = ?
      `).run(latitude, longitude, coordinates_verified ? 1 : 0, coordinates_verified ? 1 : 0, version, updatedAt, req.params.id);
      writeAuditLog(db, req.user, 'UPDATE_PLACE_LOCATION', 'place', req.params.id, { latitude, longitude, nextVerification, version });
      return db.prepare('SELECT * FROM places WHERE id = ?').get(req.params.id);
    });
    const media = db.prepare('SELECT id, url, caption_ar, caption_fr, license_note FROM place_media WHERE place_id = ? ORDER BY sort_order ASC').all(req.params.id);
    return res.json({ item: mapPlace(updated, media) });
  });

  // PLACES CRUD
  router.get('/places', (_req, res) => {
    const rows = db.prepare(`
      SELECT p.*,
        COALESCE(AVG(CASE WHEN r.status = 'approved' THEN r.rating END), 0) AS avg_rating,
        COUNT(CASE WHEN r.status = 'approved' THEN 1 END) AS review_count
      FROM places p
      LEFT JOIN reviews r ON r.place_id = p.id
      WHERE p.deleted_at IS NULL
      GROUP BY p.id
      ORDER BY p.updated_at DESC
    `).all();
    const mediaMap = getMediaMap(db);
    res.json({ items: rows.map((r) => mapPlace(r, mediaMap.get(r.id) || [])) });
  });

  router.post('/places', requireRole('super_admin', 'editor'), validateBody(placeSchema), (req, res) => {
    const d = req.validatedBody;
    const cat = db.prepare('SELECT id FROM categories WHERE id = ?').get(d.category_id);
    if (!cat) {
      return res.status(400).json({ error: 'INVALID_CATEGORY', message: 'Category does not exist.' });
    }
    const id = `plc-${crypto.randomUUID().slice(0, 8)}`;
    const result = runInTransaction(db, () => {
      const { version, updatedAt } = bumpSyncVersion(db);
      db.prepare(`
        INSERT INTO places (
          id, category_id, slug, name_ar, name_fr, summary_ar, summary_fr,
          description_ar, description_fr, tips_ar, tips_fr, latitude, longitude,
          coordinates_verified, access_difficulty, swimming_status, verification_status,
          source_note, phone, opening_hours, amenities_json, image_key, image_url,
          is_featured, is_published, version, created_by, created_at, updated_at
        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
      `).run(
        id, d.category_id, d.slug, d.name_ar, d.name_fr, d.summary_ar, d.summary_fr,
        d.description_ar, d.description_fr, d.tips_ar, d.tips_fr,
        d.latitude ?? null, d.longitude ?? null, d.coordinates_verified ? 1 : 0,
        d.access_difficulty, d.swimming_status, d.verification_status,
        d.source_note, d.phone, d.opening_hours, JSON.stringify(d.amenities || []),
        d.image_key, d.image_url, d.is_featured ? 1 : 0, d.is_published ? 1 : 0,
        version, req.user.id, updatedAt, updatedAt
      );
      writeAuditLog(db, req.user, 'CREATE_PLACE', 'place', id, { slug: d.slug, version });
      return db.prepare('SELECT * FROM places WHERE id = ?').get(id);
    });
    res.status(201).json({ item: mapPlace(result, []) });
  });

  router.put('/places/:id', requireRole('super_admin', 'editor'), validateBody(placeSchema), (req, res) => {
    const existing = db.prepare('SELECT id FROM places WHERE id = ? AND deleted_at IS NULL').get(req.params.id);
    if (!existing) {
      return res.status(404).json({ error: 'NOT_FOUND', message: 'Place not found.' });
    }
    const d = req.validatedBody;
    const cat = db.prepare('SELECT id FROM categories WHERE id = ?').get(d.category_id);
    if (!cat) {
      return res.status(400).json({ error: 'INVALID_CATEGORY', message: 'Category does not exist.' });
    }
    const updated = runInTransaction(db, () => {
      const { version, updatedAt } = bumpSyncVersion(db);
      db.prepare(`
        UPDATE places SET
          category_id = ?, slug = ?, name_ar = ?, name_fr = ?, summary_ar = ?, summary_fr = ?,
          description_ar = ?, description_fr = ?, tips_ar = ?, tips_fr = ?, latitude = ?, longitude = ?,
          coordinates_verified = ?, access_difficulty = ?, swimming_status = ?, verification_status = ?,
          source_note = ?, phone = ?, opening_hours = ?, amenities_json = ?, image_key = ?, image_url = ?,
          is_featured = ?, is_published = ?, version = ?, updated_at = ?
        WHERE id = ?
      `).run(
        d.category_id, d.slug, d.name_ar, d.name_fr, d.summary_ar, d.summary_fr,
        d.description_ar, d.description_fr, d.tips_ar, d.tips_fr,
        d.latitude ?? null, d.longitude ?? null, d.coordinates_verified ? 1 : 0,
        d.access_difficulty, d.swimming_status, d.verification_status,
        d.source_note, d.phone, d.opening_hours, JSON.stringify(d.amenities || []),
        d.image_key, d.image_url, d.is_featured ? 1 : 0, d.is_published ? 1 : 0,
        version, updatedAt, req.params.id
      );
      writeAuditLog(db, req.user, 'UPDATE_PLACE', 'place', req.params.id, { slug: d.slug, version });
      return db.prepare('SELECT * FROM places WHERE id = ?').get(req.params.id);
    });
    const media = db.prepare('SELECT id, url, caption_ar, caption_fr, license_note FROM place_media WHERE place_id = ? ORDER BY sort_order ASC').all(req.params.id);
    res.json({ item: mapPlace(updated, media) });
  });

  router.delete('/places/:id', requireRole('super_admin'), (req, res) => {
    const existing = db.prepare('SELECT id, slug FROM places WHERE id = ? AND deleted_at IS NULL').get(req.params.id);
    if (!existing) {
      return res.status(404).json({ error: 'NOT_FOUND', message: 'Place not found.' });
    }
    runInTransaction(db, () => {
      const { version, updatedAt } = bumpSyncVersion(db);
      db.prepare('UPDATE places SET deleted_at = ?, is_published = 0, version = ?, updated_at = ? WHERE id = ?')
        .run(updatedAt, version, updatedAt, req.params.id);
      writeAuditLog(db, req.user, 'DELETE_PLACE', 'place', req.params.id, { slug: existing.slug, version });
    });
    res.json({ ok: true, id: req.params.id });
  });

  // ITINERARIES CRUD
  router.get('/itineraries', (_req, res) => {
    const items = db.prepare('SELECT * FROM itineraries WHERE deleted_at IS NULL ORDER BY updated_at DESC').all();
    const stopsStmt = db.prepare('SELECT * FROM itinerary_stops WHERE itinerary_id = ? ORDER BY stop_order ASC');
    res.json({
      items: items.map((it) => ({
        ...it,
        is_published: Boolean(it.is_published),
        stops: stopsStmt.all(it.id),
      })),
    });
  });

  router.post('/itineraries', requireRole('super_admin', 'editor'), validateBody(itinerarySchema), (req, res) => {
    const d = req.validatedBody;
    const id = `itn-${crypto.randomUUID().slice(0, 8)}`;
    const saved = runInTransaction(db, () => {
      const { version, updatedAt } = bumpSyncVersion(db);
      db.prepare(`
        INSERT INTO itineraries (
          id, title_ar, title_fr, summary_ar, summary_fr, distance_km,
          duration_minutes, difficulty, image_key, is_published, version, created_at, updated_at
        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
      `).run(
        id, d.title_ar, d.title_fr, d.summary_ar, d.summary_fr,
        d.distance_km, d.duration_minutes, d.difficulty, d.image_key,
        d.is_published ? 1 : 0, version, updatedAt, updatedAt
      );
      const insertStop = db.prepare(`
        INSERT INTO itinerary_stops (id, itinerary_id, place_id, stop_order, note_ar, note_fr)
        VALUES (?, ?, ?, ?, ?, ?)
      `);
      for (const s of d.stops) {
        insertStop.run(`stp-${crypto.randomUUID().slice(0, 8)}`, id, s.place_id, s.stop_order, s.note_ar, s.note_fr);
      }
      writeAuditLog(db, req.user, 'CREATE_ITINERARY', 'itinerary', id, { version });
      return db.prepare('SELECT * FROM itineraries WHERE id = ?').get(id);
    });
    res.status(201).json({ item: saved });
  });

  router.delete('/itineraries/:id', requireRole('super_admin'), (req, res) => {
    const existing = db.prepare('SELECT id FROM itineraries WHERE id = ? AND deleted_at IS NULL').get(req.params.id);
    if (!existing) return res.status(404).json({ error: 'NOT_FOUND', message: 'Itinerary not found.' });
    runInTransaction(db, () => {
      const { version, updatedAt } = bumpSyncVersion(db);
      db.prepare('UPDATE itineraries SET deleted_at = ?, is_published = 0, version = ?, updated_at = ? WHERE id = ?')
        .run(updatedAt, version, updatedAt, req.params.id);
      writeAuditLog(db, req.user, 'DELETE_ITINERARY', 'itinerary', req.params.id, { version });
    });
    res.json({ ok: true });
  });

  // EVENTS CRUD
  router.get('/events', (_req, res) => {
    const items = db.prepare('SELECT * FROM events WHERE deleted_at IS NULL ORDER BY updated_at DESC').all();
    res.json({ items: items.map((e) => ({ ...e, is_published: Boolean(e.is_published) })) });
  });

  router.post('/events', requireRole('super_admin', 'editor'), validateBody(eventSchema), (req, res) => {
    const d = req.validatedBody;
    const id = `evt-${crypto.randomUUID().slice(0, 8)}`;
    const saved = runInTransaction(db, () => {
      const { version, updatedAt } = bumpSyncVersion(db);
      db.prepare(`
        INSERT INTO events (
          id, title_ar, title_fr, body_ar, body_fr, event_type,
          starts_at, ends_at, is_published, version, created_at, updated_at
        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
      `).run(id, d.title_ar, d.title_fr, d.body_ar, d.body_fr, d.event_type, d.starts_at || null, d.ends_at || null, d.is_published ? 1 : 0, version, updatedAt, updatedAt);
      writeAuditLog(db, req.user, 'CREATE_EVENT', 'event', id, { version });
      return db.prepare('SELECT * FROM events WHERE id = ?').get(id);
    });
    res.status(201).json({ item: saved });
  });

  router.delete('/events/:id', requireRole('super_admin', 'editor'), (req, res) => {
    const existing = db.prepare('SELECT id FROM events WHERE id = ? AND deleted_at IS NULL').get(req.params.id);
    if (!existing) return res.status(404).json({ error: 'NOT_FOUND', message: 'Event not found.' });
    runInTransaction(db, () => {
      const { version, updatedAt } = bumpSyncVersion(db);
      db.prepare('UPDATE events SET deleted_at = ?, is_published = 0, version = ?, updated_at = ? WHERE id = ?')
        .run(updatedAt, version, updatedAt, req.params.id);
      writeAuditLog(db, req.user, 'DELETE_EVENT', 'event', req.params.id, { version });
    });
    res.json({ ok: true });
  });

  // EMERGENCY CONTACTS CRUD
  router.get('/emergency', (_req, res) => {
    res.json({ items: db.prepare('SELECT * FROM emergency_contacts WHERE deleted_at IS NULL ORDER BY priority ASC').all() });
  });

  router.post('/emergency', requireRole('super_admin', 'editor'), validateBody(emergencySchema), (req, res) => {
    const d = req.validatedBody;
    const id = `emg-${crypto.randomUUID().slice(0, 8)}`;
    const saved = runInTransaction(db, () => {
      const { version, updatedAt } = bumpSyncVersion(db);
      db.prepare(`
        INSERT INTO emergency_contacts (
          id, label_ar, label_fr, number, category, description_ar, description_fr, priority, version, updated_at
        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
      `).run(id, d.label_ar, d.label_fr, d.number, d.category, d.description_ar, d.description_fr, d.priority, version, updatedAt);
      writeAuditLog(db, req.user, 'CREATE_EMERGENCY', 'emergency_contact', id, { number: d.number, version });
      return db.prepare('SELECT * FROM emergency_contacts WHERE id = ?').get(id);
    });
    res.status(201).json({ item: saved });
  });

  router.delete('/emergency/:id', requireRole('super_admin'), (req, res) => {
    const existing = db.prepare('SELECT id FROM emergency_contacts WHERE id = ? AND deleted_at IS NULL').get(req.params.id);
    if (!existing) return res.status(404).json({ error: 'NOT_FOUND', message: 'Contact not found.' });
    runInTransaction(db, () => {
      const { version, updatedAt } = bumpSyncVersion(db);
      db.prepare('UPDATE emergency_contacts SET deleted_at = ?, version = ?, updated_at = ? WHERE id = ?')
        .run(updatedAt, version, updatedAt, req.params.id);
      writeAuditLog(db, req.user, 'DELETE_EMERGENCY', 'emergency_contact', req.params.id, { version });
    });
    res.json({ ok: true });
  });

  // REVIEWS MODERATION
  router.get('/reviews', (req, res) => {
    const status = req.query.status;
    let rows;
    if (status && ['pending', 'approved', 'rejected'].includes(String(status))) {
      rows = db.prepare(`
        SELECT r.*, p.name_ar AS place_name_ar, p.name_fr AS place_name_fr
        FROM reviews r JOIN places p ON p.id = r.place_id
        WHERE r.status = ? ORDER BY r.created_at DESC
      `).all(String(status));
    } else {
      rows = db.prepare(`
        SELECT r.*, p.name_ar AS place_name_ar, p.name_fr AS place_name_fr
        FROM reviews r JOIN places p ON p.id = r.place_id
        ORDER BY r.created_at DESC
      `).all();
    }
    res.json({ items: rows });
  });

  router.patch('/reviews/:id', requireRole('super_admin', 'editor', 'moderator'), validateBody(moderationSchema), (req, res) => {
    const existing = db.prepare('SELECT id, place_id FROM reviews WHERE id = ?').get(req.params.id);
    if (!existing) return res.status(404).json({ error: 'NOT_FOUND', message: 'Review not found.' });
    runInTransaction(db, () => {
      const { version, updatedAt } = bumpSyncVersion(db);
      db.prepare('UPDATE reviews SET status = ?, moderated_at = ?, moderated_by = ? WHERE id = ?')
        .run(req.validatedBody.status, updatedAt, req.user.id, req.params.id);
      db.prepare('UPDATE places SET version = ?, updated_at = ? WHERE id = ?').run(version, updatedAt, existing.place_id);
      writeAuditLog(db, req.user, 'MODERATE_REVIEW', 'review', req.params.id, { status: req.validatedBody.status });
    });
    res.json({ ok: true, id: req.params.id, status: req.validatedBody.status });
  });

  // COMMUNITY REPORTS MODERATION
  router.get('/reports', (_req, res) => {
    const rows = db.prepare(`
      SELECT cr.*, p.name_ar AS place_name_ar, p.name_fr AS place_name_fr
      FROM community_reports cr
      LEFT JOIN places p ON p.id = cr.place_id
      ORDER BY cr.created_at DESC
    `).all();
    res.json({ items: rows });
  });

  router.patch('/reports/:id', requireRole('super_admin', 'editor', 'moderator'), validateBody(reportStatusSchema), (req, res) => {
    const existing = db.prepare('SELECT id FROM community_reports WHERE id = ?').get(req.params.id);
    if (!existing) return res.status(404).json({ error: 'NOT_FOUND', message: 'Report not found.' });
    const now = new Date().toISOString();
    db.prepare(`
      UPDATE community_reports SET status = ?, admin_note = ?, handled_by = ?, updated_at = ? WHERE id = ?
    `).run(req.validatedBody.status, req.validatedBody.admin_note, req.user.id, now, req.params.id);
    writeAuditLog(db, req.user, 'UPDATE_REPORT', 'community_report', req.params.id, { status: req.validatedBody.status });
    res.json({ ok: true, id: req.params.id, status: req.validatedBody.status });
  });

  // USERS MANAGEMENT (super_admin ONLY)
  router.get('/users', requireRole('super_admin'), (_req, res) => {
    const rows = db.prepare('SELECT id, email, full_name, role, is_active, created_at, updated_at FROM users ORDER BY created_at ASC').all();
    res.json({ items: rows.map((u) => ({ ...u, is_active: Boolean(u.is_active) })) });
  });

  router.post('/users', requireRole('super_admin'), validateBody(userCreateSchema), (req, res) => {
    const d = req.validatedBody;
    const id = crypto.randomUUID();
    const now = new Date().toISOString();
    const hash = bcrypt.hashSync(d.password, 10);
    db.prepare(`
      INSERT INTO users (id, email, full_name, password_hash, role, is_active, created_at, updated_at)
      VALUES (?, ?, ?, ?, ?, 1, ?, ?)
    `).run(id, d.email.toLowerCase(), d.full_name, hash, d.role, now, now);
    writeAuditLog(db, req.user, 'CREATE_USER', 'user', id, { email: d.email.toLowerCase(), role: d.role });
    res.status(201).json({
      item: { id, email: d.email.toLowerCase(), full_name: d.full_name, role: d.role, is_active: true, created_at: now },
    });
  });

  router.patch('/users/:id', requireRole('super_admin'), validateBody(userUpdateSchema), (req, res) => {
    const target = db.prepare('SELECT * FROM users WHERE id = ?').get(req.params.id);
    if (!target) return res.status(404).json({ error: 'NOT_FOUND', message: 'User not found.' });
    const d = req.validatedBody;
    const now = new Date().toISOString();
    const fullName = d.full_name ?? target.full_name;
    const role = d.role ?? target.role;
    const isActive = d.is_active === undefined ? target.is_active : (d.is_active ? 1 : 0);
    if (target.role === 'super_admin' && target.is_active === 1 && (role !== 'super_admin' || isActive !== 1)) {
      const others = db.prepare("SELECT COUNT(*) AS c FROM users WHERE role = 'super_admin' AND is_active = 1 AND id != ?").get(req.params.id);
      if ((others?.c || 0) === 0) {
        return res.status(400).json({ error: 'CANNOT_LOCKOUT_LAST_ADMIN', message: 'Cannot deactivate or demote the last active super_admin.' });
      }
    }
    const hash = d.password ? bcrypt.hashSync(d.password, 10) : target.password_hash;

    db.prepare('UPDATE users SET full_name = ?, role = ?, is_active = ?, password_hash = ?, updated_at = ? WHERE id = ?')
      .run(fullName, role, isActive, hash, now, req.params.id);
    writeAuditLog(db, req.user, 'UPDATE_USER', 'user', req.params.id, { role, is_active: Boolean(isActive) });
    res.json({ ok: true });
  });

  // AUDIT LOGS (super_admin ONLY)
  router.get('/audit-logs', requireRole('super_admin'), (_req, res) => {
    const rows = db.prepare('SELECT * FROM audit_logs ORDER BY created_at DESC LIMIT 200').all();
    res.json({ items: rows });
  });

  return router;
}

module.exports = { createAdminRouter };
