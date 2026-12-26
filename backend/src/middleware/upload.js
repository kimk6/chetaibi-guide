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

function detectImageMagicBytes(filePath) {
  let fd;
  try {
    fd = fs.openSync(filePath, 'r');
    const buf = Buffer.alloc(12);
    const read = fs.readSync(fd, buf, 0, 12, 0);
    if (read >= 3 && buf[0] === 0xff && buf[1] === 0xd8 && buf[2] === 0xff) return 'image/jpeg';
    if (read >= 8 && buf[0] === 0x89 && buf[1] === 0x50 && buf[2] === 0x4e && buf[3] === 0x47 && buf[4] === 0x0d && buf[5] === 0x0a && buf[6] === 0x1a && buf[7] === 0x0a) return 'image/png';
    if (read >= 6) {
      const sig6 = buf.subarray(0, 6).toString('ascii');
      if (sig6 === 'GIF87a' || sig6 === 'GIF89a') return 'image/gif';
    }
    if (read >= 12 && buf.subarray(0, 4).toString('ascii') === 'RIFF' && buf.subarray(8, 12).toString('ascii') === 'WEBP') return 'image/webp';
    return null;
  } catch {
    return null;
  } finally {
    if (fd !== undefined) {
      try { fs.closeSync(fd); } catch { /* ignore */ }
    }
  }
}

function resolveSafeUploadPath(uploadDir, filename) {
  if (typeof filename !== 'string' || !filename) return null;
  const resolvedRoot = path.resolve(uploadDir);
  const safeBase = path.basename(filename);
  const fullPath = path.resolve(resolvedRoot, safeBase);
  if (!fullPath.startsWith(resolvedRoot + path.sep)) {
    return null;
  }
  return fullPath;
}

module.exports = { createUploader, resolveSafeUploadPath, detectImageMagicBytes };
