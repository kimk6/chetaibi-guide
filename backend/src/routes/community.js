const crypto = require('node:crypto');
const express = require('express');
const { reviewCreateSchema, reportCreateSchema } = require('../utils/validation');
const { communitySubmitLimiter, validateBody } = require('../middleware/security');

function createCommunityRouter(db) {
  const router = express.Router();

  router.post('/reviews', communitySubmitLimiter, validateBody(reviewCreateSchema), (req, res) => {
    const data = req.validatedBody;
    const place = db.prepare('SELECT id FROM places WHERE id = ? AND is_published = 1 AND deleted_at IS NULL').get(data.place_id);
    if (!place) {
      return res.status(404).json({ error: 'PLACE_NOT_FOUND', message: 'Place does not exist.' });
    }

    if (data.client_uuid) {
      const existing = db.prepare('SELECT id, status FROM reviews WHERE client_uuid = ?').get(data.client_uuid);
      if (existing) {
        return res.status(200).json({ id: existing.id, status: existing.status, deduplicated: true });
      }
    }

    const id = crypto.randomUUID();
    const now = new Date().toISOString();
    db.prepare(`
      INSERT INTO reviews (id, place_id, author_name, rating, comment, status, client_uuid, created_at)
      VALUES (?, ?, ?, ?, ?, 'pending', ?, ?)
    `).run(id, data.place_id, data.author_name, data.rating, data.comment, data.client_uuid || null, now);

    return res.status(201).json({
      id,
      status: 'pending',
      message: 'Review submitted and awaiting moderation.',
    });
  });

  router.post('/reports', communitySubmitLimiter, validateBody(reportCreateSchema), (req, res) => {
    const data = req.validatedBody;
    if (data.place_id) {
      const place = db.prepare('SELECT id FROM places WHERE id = ? AND deleted_at IS NULL').get(data.place_id);
      if (!place) {
        return res.status(404).json({ error: 'PLACE_NOT_FOUND', message: 'Referenced place does not exist.' });
      }
    }

    if (data.client_uuid) {
      const existing = db.prepare('SELECT id, status FROM community_reports WHERE client_uuid = ?').get(data.client_uuid);
      if (existing) {
        return res.status(200).json({ id: existing.id, status: existing.status, deduplicated: true });
      }
    }

    const id = crypto.randomUUID();
    const now = new Date().toISOString();
    db.prepare(`
      INSERT INTO community_reports (
        id, report_type, place_id, title, details, reporter_contact,
        latitude, longitude, status, admin_note, client_uuid, created_at, updated_at
      ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'open', '', ?, ?, ?)
    `).run(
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
    );

    return res.status(201).json({
      id,
      status: 'open',
      message: 'Report received and queued for review.',
    });
  });

  return router;
}

module.exports = { createCommunityRouter };
