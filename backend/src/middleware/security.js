const crypto = require('node:crypto');
const rateLimit = require('express-rate-limit');

function writeAuditLog(db, actor, action, entityType, entityId = '', details = {}) {
  db.prepare(`
    INSERT INTO audit_logs (id, actor_id, actor_email, action, entity_type, entity_id, details_json, created_at)
    VALUES (?, ?, ?, ?, ?, ?, ?, ?)
  `).run(
    crypto.randomUUID(),
    actor?.id || null,
    actor?.email || 'system',
    action,
    entityType,
    entityId,
    JSON.stringify(details),
    new Date().toISOString()
  );
}

const loginLimiter = rateLimit({
  windowMs: 15 * 60 * 1000,
  max: 20,
  standardHeaders: true,
  legacyHeaders: false,
  message: { error: 'RATE_LIMITED', message: 'Too many login attempts. Try again later.' },
});

const communitySubmitLimiter = rateLimit({
  windowMs: 10 * 60 * 1000,
  max: 30,
  standardHeaders: true,
  legacyHeaders: false,
  message: { error: 'RATE_LIMITED', message: 'Too many submissions. Please wait before sending again.' },
});

const apiLimiter = rateLimit({
  windowMs: 1 * 60 * 1000,
  max: 240,
  standardHeaders: true,
  legacyHeaders: false,
  message: { error: 'RATE_LIMITED', message: 'Rate limit exceeded.' },
});

function validateBody(schema) {
  return (req, res, next) => {
    const parsed = schema.safeParse(req.body);
    if (!parsed.success) {
      return res.status(400).json({
        error: 'VALIDATION_ERROR',
        issues: parsed.error.issues.map((i) => ({ path: i.path.join('.'), message: i.message })),
      });
    }
    req.validatedBody = parsed.data;
    return next();
  };
}

function errorHandler(err, _req, res, _next) {
  if (err && err.code === 'LIMIT_FILE_SIZE') {
    return res.status(413).json({ error: 'FILE_TOO_LARGE', message: 'Image must be 10 MB or smaller.' });
  }
  if (err && err.message === 'INVALID_FILE_TYPE') {
    return res.status(400).json({ error: 'INVALID_FILE_TYPE', message: 'Only JPEG, PNG, WebP, and GIF images are accepted.' });
  }
  if (err && err.message && err.message.includes('UNIQUE constraint failed')) {
    return res.status(409).json({ error: 'CONFLICT', message: 'A record with this unique value already exists.' });
  }
  console.error('[server error]', err);
  return res.status(500).json({ error: 'INTERNAL_ERROR', message: 'Unexpected server error.' });
}

module.exports = {
  writeAuditLog,
  loginLimiter,
  communitySubmitLimiter,
  apiLimiter,
  validateBody,
  errorHandler,
};
