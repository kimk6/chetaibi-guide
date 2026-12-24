const fs = require('node:fs');
const path = require('node:path');
const { DatabaseSync } = require('node:sqlite');

function openDatabase(dbPath) {
  if (dbPath !== ':memory:') {
    const dir = path.dirname(dbPath);
    fs.mkdirSync(dir, { recursive: true });
  }
  const db = new DatabaseSync(dbPath);
  const schemaPath = path.join(__dirname, 'schema.sql');
  const schemaSql = fs.readFileSync(schemaPath, 'utf8');
  db.exec(schemaSql);
  db.exec('PRAGMA foreign_keys = ON;');

  const now = new Date().toISOString();
  const meta = db.prepare('SELECT id FROM sync_meta WHERE id = 1').get();
  if (!meta) {
    db.prepare('INSERT INTO sync_meta (id, global_version, last_changed_at) VALUES (1, 1, ?)').run(now);
  }
  return db;
}

function bumpSyncVersion(db) {
  const now = new Date().toISOString();
  db.prepare('UPDATE sync_meta SET global_version = global_version + 1, last_changed_at = ? WHERE id = 1').run(now);
  const row = db.prepare('SELECT global_version FROM sync_meta WHERE id = 1').get();
  return { version: row.global_version, updatedAt: now };
}

function getCurrentVersion(db) {
  return db.prepare('SELECT global_version, last_changed_at FROM sync_meta WHERE id = 1').get();
}

function runInTransaction(db, fn) {
  db.exec('BEGIN IMMEDIATE');
  try {
    const result = fn();
    db.exec('COMMIT');
    return result;
  } catch (err) {
    db.exec('ROLLBACK');
    throw err;
  }
}

module.exports = {
  openDatabase,
  bumpSyncVersion,
  getCurrentVersion,
  runInTransaction,
};
