const config = require('../config');
const { openDatabase } = require('./database');
const { seedDatabase } = require('./seed');

const db = openDatabase(config.dbPath);
seedDatabase(db, config.bootstrapAdmin);
const placeCount = db.prepare('SELECT COUNT(*) AS c FROM places').get().c;
console.log(`Seed complete at ${config.dbPath} (${placeCount} places).`);
console.log(`Bootstrap admin email: ${config.bootstrapAdmin.email}`);
