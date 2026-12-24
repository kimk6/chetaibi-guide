const crypto = require('node:crypto');
const fs = require('node:fs');
const path = require('node:path');
const multer = require('multer');

const ALLOWED_MIME_TO_EXT = {
  'image/jpeg': '.jpg',
  'image/jpg': '.jpg',
  'image/pjpeg': '.jpg',
  'image/png': '.png',
  'image/webp': '.webp',
  'image/gif': '.gif',
};

const ALLOWED_EXTS = new Set(['.jpg', '.jpeg', '.png', '.webp', '.gif']);

function resolveImageExt(file) {
  const byMime = ALLOWED_MIME_TO_EXT[(file.mimetype || '').toLowerCase()];
  if (byMime) return byMime;
  const origExt = path.extname(file.originalname || '').toLowerCase();
  if (ALLOWED_EXTS.has(origExt) && (!file.mimetype || file.mimetype === 'application/octet-stream')) {
    return origExt === '.jpeg' ? '.jpg' : origExt;
  }
  return null;
}

function createUploader(uploadDir) {
  fs.mkdirSync(uploadDir, { recursive: true });
  const storage = multer.diskStorage({
    destination: (_req, _file, cb) => cb(null, uploadDir),
    filename: (_req, file, cb) => {
      const ext = resolveImageExt(file);
      if (!ext) {
        return cb(new Error('INVALID_FILE_TYPE'));
      }
      cb(null, `${crypto.randomUUID()}${ext}`);
    },
  });

  return multer({
    storage,
    limits: { fileSize: 10 * 1024 * 1024, files: 1 },
    fileFilter: (_req, file, cb) => {
      if (!resolveImageExt(file)) {
        return cb(new Error('INVALID_FILE_TYPE'), false);
      }
      cb(null, true);
    },
  });
}

function resolveSafeUploadPath(uploadDir, filename) {
  const safeBase = path.basename(filename);
  const fullPath = path.resolve(uploadDir, safeBase);
  if (!fullPath.startsWith(path.resolve(uploadDir))) {
    return null;
  }
  return fullPath;
}

module.exports = { createUploader, resolveSafeUploadPath };
