const fs = require('node:fs');
const path = require('node:path');
const express = require('express');
const helmet = require('helmet');
const cors = require('cors');
const config = require('./config');
const { openDatabase } = require('./db/database');
const { seedDatabase } = require('./db/seed');
const { createAuthMiddleware } = require('./middleware/auth');
const { apiLimiter, errorHandler } = require('./middleware/security');
const { createUploader, resolveSafeUploadPath } = require('./middleware/upload');
const { createPublicRouter } = require('./routes/public');
const { createAuthRouter } = require('./routes/auth');
const { createCommunityRouter } = require('./routes/community');
const { createAdminRouter } = require('./routes/admin');

function createApp(customConfig = config) {
  const db = openDatabase(customConfig.dbPath);
  seedDatabase(db, customConfig.bootstrapAdmin);

  const app = express();
  app.disable('x-powered-by');
  app.use(helmet({
    crossOriginResourcePolicy: { policy: 'cross-origin' },
    contentSecurityPolicy: {
      directives: {
        defaultSrc: ["'self'"],
        baseUri: ["'self'"],
        fontSrc: ["'self'", 'data:', 'https:'],
        formAction: ["'self'"],
        frameAncestors: ["'self'"],
        // Allow OpenStreetMap / Esri satellite tiles, blob previews, and uploaded images
        imgSrc: ["'self'", 'data:', 'blob:', 'https:'],
        connectSrc: ["'self'", 'https:'],
        objectSrc: ["'none'"],
        scriptSrc: ["'self'"],
        scriptSrcAttr: ["'none'"],
        styleSrc: ["'self'", 'https:', "'unsafe-inline'"],
        upgradeInsecureRequests: customConfig.nodeEnv === 'production' ? [] : null,
      },
    },
  }));
  app.use(cors({
    origin(origin, cb) {
      if (!origin || customConfig.allowedOrigins.includes(origin)) {
        return cb(null, true);
      }
      return cb(new Error('CORS_NOT_ALLOWED'));
    },
    credentials: false,
  }));
  app.use(express.json({ limit: '1mb' }));
  app.use('/api/', apiLimiter);

  const uploader = createUploader(customConfig.uploadDir);
  const authMiddleware = createAuthMiddleware(db, customConfig.jwtSecret);

  // Safe static assets & uploaded images
  const publicAssetsDir = path.join(__dirname, '..', 'public', 'assets');
  app.use('/assets', express.static(publicAssetsDir, { maxAge: '7d' }));
  app.get('/uploads/:filename', (req, res) => {
    const filePath = resolveSafeUploadPath(customConfig.uploadDir, req.params.filename);
    if (!filePath || !fs.existsSync(filePath)) {
      return res.status(404).json({ error: 'NOT_FOUND', message: 'Image not found.' });
    }
    res.setHeader('X-Content-Type-Options', 'nosniff');
    res.setHeader('Content-Security-Policy', "default-src 'none'; sandbox");
    res.setHeader('Content-Disposition', 'inline');
    return res.sendFile(filePath);
  });

  app.use('/api/v1', createPublicRouter(db));
  app.use('/api/v1/auth', createAuthRouter(db, customConfig, authMiddleware));
  app.use('/api/v1', createCommunityRouter(db));
  app.use('/api/v1/admin', createAdminRouter(db, authMiddleware, uploader));

  // Optionally serve built Admin Dashboard if present (single-server preview/production convenience)
  const adminDist = path.join(__dirname, '..', '..', 'admin-web', 'dist');
  if (fs.existsSync(adminDist)) {
    app.get('/', (_req, res) => res.redirect('/admin/'));
    app.use('/admin', express.static(adminDist));
    app.get('/admin/*', (_req, res) => res.sendFile(path.join(adminDist, 'index.html')));
  }

  app.use((_req, res) => {
    res.status(404).json({ error: 'NOT_FOUND', message: 'Endpoint not found.' });
  });

  app.use(errorHandler);
  return { app, db };
}

if (require.main === module) {
  const { app } = createApp(config);
  app.listen(config.port, '0.0.0.0', () => {
    console.log(`Chétaïbi Guide API running on http://0.0.0.0:${config.port}`);
    console.log(`Admin dashboard: http://localhost:${config.port}/admin/`);
  });
}

module.exports = { createApp };
