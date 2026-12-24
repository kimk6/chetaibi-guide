const jwt = require('jsonwebtoken');

function createAuthMiddleware(db, jwtSecret) {
  function requireAuth(req, res, next) {
    const header = req.headers.authorization || '';
    if (!header.startsWith('Bearer ')) {
      return res.status(401).json({ error: 'UNAUTHORIZED', message: 'Authentication token required.' });
    }
    const token = header.slice(7).trim();
    try {
      const payload = jwt.verify(token, jwtSecret, { algorithms: ['HS256'] });
      const user = db.prepare('SELECT id, email, full_name, role, is_active FROM users WHERE id = ?').get(payload.sub);
      if (!user || !user.is_active) {
        return res.status(401).json({ error: 'UNAUTHORIZED', message: 'Account inactive or not found.' });
      }
      req.user = user;
      return next();
    } catch {
      return res.status(401).json({ error: 'INVALID_TOKEN', message: 'Invalid or expired token.' });
    }
  }

  function requireRole(...allowedRoles) {
    return (req, res, next) => {
      if (!req.user) {
        return res.status(401).json({ error: 'UNAUTHORIZED', message: 'Authentication required.' });
      }
      if (!allowedRoles.includes(req.user.role)) {
        return res.status(403).json({
          error: 'FORBIDDEN',
          message: `Role '${req.user.role}' lacks permission for this action.`,
        });
      }
      return next();
    };
  }

  return { requireAuth, requireRole };
}

module.exports = { createAuthMiddleware };
