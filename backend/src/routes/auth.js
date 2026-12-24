const express = require('express');
const bcrypt = require('bcryptjs');
const jwt = require('jsonwebtoken');
const { loginSchema } = require('../utils/validation');
const { loginLimiter, validateBody, writeAuditLog } = require('../middleware/security');

function createAuthRouter(db, config, authMiddleware) {
  const router = express.Router();

  router.post('/login', loginLimiter, validateBody(loginSchema), (req, res) => {
    const email = req.validatedBody.email.toLowerCase();
    const { password } = req.validatedBody;
    const user = db.prepare('SELECT * FROM users WHERE email = ?').get(email);
    if (!user || !user.is_active || !bcrypt.compareSync(password, user.password_hash)) {
      writeAuditLog(db, { id: null, email }, 'LOGIN_FAILED', 'auth', '', {});
      return res.status(401).json({ error: 'INVALID_CREDENTIALS', message: 'Invalid email or password.' });
    }

    const token = jwt.sign(
      { sub: user.id, role: user.role, email: user.email },
      config.jwtSecret,
      { algorithm: 'HS256', expiresIn: config.jwtExpiresIn }
    );

    writeAuditLog(db, user, 'LOGIN_SUCCESS', 'auth', user.id, { role: user.role });

    return res.json({
      token,
      expires_in: config.jwtExpiresIn,
      user: {
        id: user.id,
        email: user.email,
        full_name: user.full_name,
        role: user.role,
      },
    });
  });

  router.get('/me', authMiddleware.requireAuth, (req, res) => {
    res.json({ user: req.user });
  });

  return router;
}

module.exports = { createAuthRouter };
