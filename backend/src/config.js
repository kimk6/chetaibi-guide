const crypto = require('node:crypto');
const fs = require('node:fs');
const path = require('node:path');

const nodeEnv = process.env.NODE_ENV || 'development';
const dbPath = process.env.DB_PATH || path.join(__dirname, '..', 'data', 'chetaibi.db');

let jwtSecret = process.env.JWT_SECRET;
if (!jwtSecret || jwtSecret.length < 32) {
  if (nodeEnv === 'production') {
    throw new Error('JWT_SECRET must be set to at least 32 characters in production.');
  }
  const secretFile = path.join(path.dirname(dbPath), '.dev_jwt_secret');
  try {
    if (fs.existsSync(secretFile)) {
      jwtSecret = fs.readFileSync(secretFile, 'utf8').trim();
    } else {
      fs.mkdirSync(path.dirname(secretFile), { recursive: true });
      jwtSecret = crypto.randomBytes(48).toString('hex');
      fs.writeFileSync(secretFile, jwtSecret, { mode: 0o600 });
    }
  } catch {
    jwtSecret = crypto.randomBytes(48).toString('hex');
  }
}

const allowedOrigins = (process.env.ALLOWED_ORIGINS || 'http://localhost:5173,http://127.0.0.1:5173,http://localhost:4000,http://127.0.0.1:4000')
  .split(',')
  .map((s) => s.trim())
  .filter(Boolean);

const bootstrapAdminPassword = process.env.BOOTSTRAP_ADMIN_PASSWORD || (nodeEnv === 'production' ? '' : 'ChangeMe@Chetaibi2026!');

module.exports = {
  port: Number(process.env.PORT || 4000),
  nodeEnv,
  dbPath,
  uploadDir: process.env.UPLOAD_DIR || path.join(__dirname, '..', 'uploads'),
  jwtSecret,
  jwtExpiresIn: process.env.JWT_EXPIRES_IN || '8h',
  allowedOrigins,
  bootstrapAdmin: {
    email: process.env.BOOTSTRAP_ADMIN_EMAIL || 'admin@chetaibi-guide.dz',
    password: bootstrapAdminPassword,
    fullName: process.env.BOOTSTRAP_ADMIN_NAME || 'مدير اكتشف شطايبي',
  },
};
