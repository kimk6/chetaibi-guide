const test = require('node:test');
const assert = require('node:assert/strict');
const os = require('node:os');
const path = require('node:path');
const fs = require('node:fs');
const { createApp } = require('../src/server');

function startTestServer() {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), 'chetaibi-test-'));
  const cfg = {
    port: 0,
    nodeEnv: 'test',
    dbPath: path.join(tmpDir, 'test.db'),
    uploadDir: path.join(tmpDir, 'uploads'),
    jwtSecret: 'test-only-secret-key-at-least-32-characters-long',
    jwtExpiresIn: '1h',
    allowedOrigins: ['http://localhost:5173'],
    bootstrapAdmin: {
      email: 'admin@chetaibi-guide.dz',
      password: 'TestStrongPassword!2026',
      fullName: 'Super Admin Test',
    },
  };
  const { app, db } = createApp(cfg);
  return new Promise((resolve) => {
    const server = app.listen(0, '127.0.0.1', () => {
      const addr = server.address();
      resolve({
        baseUrl: `http://127.0.0.1:${addr.port}`,
        server,
        db,
        cleanup: () => {
          server.close();
          db.close();
          fs.rmSync(tmpDir, { recursive: true, force: true });
        },
      });
    });
  });
}

test('full API lifecycle: public read, auth, RBAC, sync delta, moderation, idempotency, security', async () => {
  const ctx = await startTestServer();
  try {
    // 1. Health & seed verification
    const health = await fetch(`${ctx.baseUrl}/api/v1/health`).then((r) => r.json());
    assert.equal(health.status, 'ok');
    assert.ok(health.global_version >= 1);

    const placesRes = await fetch(`${ctx.baseUrl}/api/v1/places`).then((r) => r.json());
    assert.ok(placesRes.items.length >= 10, 'Expected verified Chétaïbi seed places');
    const sables = placesRes.items.find((p) => p.slug === 'plage-sables-dor');
    assert.ok(sables, 'Expected Plage des Sables d’Or');
    assert.equal(sables.coordinates_verified, true);

    // 2. Protected admin route rejects unauthenticated access
    const unauthRes = await fetch(`${ctx.baseUrl}/api/v1/admin/places`);
    assert.equal(unauthRes.status, 401);

    // 3. Invalid login rejected
    const badLogin = await fetch(`${ctx.baseUrl}/api/v1/auth/login`, {
      method: 'POST',
      headers: { 'content-type': 'application/json' },
      body: JSON.stringify({ email: 'admin@chetaibi-guide.dz', password: 'wrongpassword' }),
    });
    assert.equal(badLogin.status, 401);

    // 4. Valid super_admin login
    const loginData = await fetch(`${ctx.baseUrl}/api/v1/auth/login`, {
      method: 'POST',
      headers: { 'content-type': 'application/json' },
      body: JSON.stringify({ email: 'admin@chetaibi-guide.dz', password: 'TestStrongPassword!2026' }),
    }).then((r) => r.json());
    assert.ok(loginData.token);
    const adminHeaders = {
      'content-type': 'application/json',
      authorization: `Bearer ${loginData.token}`,
    };

    // 5. Initial sync cursor
    const sync0 = await fetch(`${ctx.baseUrl}/api/v1/sync?sinceVersion=0`).then((r) => r.json());
    assert.ok(sync0.places.length >= 10);
    assert.ok(sync0.emergency_contacts.length >= 5);
    assert.ok(sync0.history_entries.length >= 5);
    const baselineVersion = sync0.latest_version;

    // 6. Create place via Admin API & verify delta sync only returns new record
    const newPlaceRes = await fetch(`${ctx.baseUrl}/api/v1/admin/places`, {
      method: 'POST',
      headers: adminHeaders,
      body: JSON.stringify({
        category_id: 'cat-beaches',
        slug: 'ain-romane-test-beach',
        name_ar: 'شاطئ عين الرمان',
        name_fr: 'Plage Aïn Romane',
        summary_ar: 'شاطئ طبيعي هادئ شمال غرب واد الغنم.',
        summary_fr: 'Crique calme au nord-ouest d’Oued El Ghenem.',
        description_ar: 'وصف تفصيلي موثق مبدئياً لشاطئ عين الرمان ببلدية شطايبي.',
        description_fr: 'Description détaillée provisoire de la plage d’Aïn Romane.',
        latitude: 37.055,
        longitude: 7.392,
        coordinates_verified: false,
        access_difficulty: 'rugged',
        swimming_status: 'caution',
        verification_status: 'pending_field_check',
      }),
    });
    assert.equal(newPlaceRes.status, 201);
    const createdPlace = (await newPlaceRes.json()).item;

    const delta = await fetch(`${ctx.baseUrl}/api/v1/sync?sinceVersion=${baselineVersion}`).then((r) => r.json());
    assert.equal(delta.places.length, 1);
    assert.equal(delta.places[0].id, createdPlace.id);
    assert.ok(delta.latest_version > baselineVersion);

    // 7. Create moderator account and verify RBAC blocks moderator from creating/deleting places
    const modRes = await fetch(`${ctx.baseUrl}/api/v1/admin/users`, {
      method: 'POST',
      headers: adminHeaders,
      body: JSON.stringify({
        email: 'mod@chetaibi-guide.dz',
        full_name: 'مشرف المراجعات',
        password: 'ModPassword!2026',
        role: 'moderator',
      }),
    });
    assert.equal(modRes.status, 201);

    const modLogin = await fetch(`${ctx.baseUrl}/api/v1/auth/login`, {
      method: 'POST',
      headers: { 'content-type': 'application/json' },
      body: JSON.stringify({ email: 'mod@chetaibi-guide.dz', password: 'ModPassword!2026' }),
    }).then((r) => r.json());
    const modHeaders = { 'content-type': 'application/json', authorization: `Bearer ${modLogin.token}` };

    const forbiddenDelete = await fetch(`${ctx.baseUrl}/api/v1/admin/places/${createdPlace.id}`, {
      method: 'DELETE',
      headers: modHeaders,
    });
    assert.equal(forbiddenDelete.status, 403);

    const forbiddenUsers = await fetch(`${ctx.baseUrl}/api/v1/admin/users`, { headers: modHeaders });
    assert.equal(forbiddenUsers.status, 403);

    // 8. Community review idempotency + moderation workflow
    const clientUuid = '11111111-2222-4333-8444-555555555555';
    const rev1 = await fetch(`${ctx.baseUrl}/api/v1/reviews`, {
      method: 'POST',
      headers: { 'content-type': 'application/json' },
      body: JSON.stringify({
        place_id: sables.id,
        author_name: 'أمين',
        rating: 5,
        comment: 'شاطئ نظيف وجميل جداً للعائلات.',
        client_uuid: clientUuid,
      }),
    });
    assert.equal(rev1.status, 201);
    const revData1 = await rev1.json();

    const rev2 = await fetch(`${ctx.baseUrl}/api/v1/reviews`, {
      method: 'POST',
      headers: { 'content-type': 'application/json' },
      body: JSON.stringify({
        place_id: sables.id,
        author_name: 'أمين',
        rating: 5,
        comment: 'شاطئ نظيف وجميل جداً للعائلات.',
        client_uuid: clientUuid,
      }),
    }).then((r) => r.json());
    assert.equal(rev2.deduplicated, true);
    assert.equal(rev2.id, revData1.id);

    // Moderator approves review
    const approveRes = await fetch(`${ctx.baseUrl}/api/v1/admin/reviews/${revData1.id}`, {
      method: 'PATCH',
      headers: modHeaders,
      body: JSON.stringify({ status: 'approved' }),
    });
    assert.equal(approveRes.status, 200);

    const placeDetail = await fetch(`${ctx.baseUrl}/api/v1/places/${sables.id}`).then((r) => r.json());
    assert.equal(placeDetail.reviews.length, 1);
    assert.equal(placeDetail.item.avg_rating, 5);

    // 9. Community report & validation rejects malformed URL/script payload
    const badPlace = await fetch(`${ctx.baseUrl}/api/v1/admin/places`, {
      method: 'POST',
      headers: adminHeaders,
      body: JSON.stringify({
        category_id: 'cat-beaches',
        slug: 'bad-url-test',
        name_ar: 'معلم اختبار',
        name_fr: 'Lieu test',
        summary_ar: 'ملخص اختباري قصير',
        summary_fr: 'Résumé de test',
        description_ar: 'وصف تفصيلي طويل لاختبار التحقق.',
        description_fr: 'Description détaillée pour validation.',
        access_difficulty: 'easy',
        swimming_status: 'allowed',
        verification_status: 'verified',
        image_url: 'javascript:alert(1)',
      }),
    });
    assert.equal(badPlace.status, 400);

    const reportRes = await fetch(`${ctx.baseUrl}/api/v1/reports`, {
      method: 'POST',
      headers: { 'content-type': 'application/json' },
      body: JSON.stringify({
        report_type: 'correction',
        place_id: sables.id,
        title: 'تحديث لافتة الشاطئ',
        details: 'لافتة موقف السيارات عند مدخل شاطئ الرمال الذهبية واضحة ومجددة.',
      }),
    });
    assert.equal(reportRes.status, 201);

    // 10. Soft delete propagates via delta sync
    const preDeleteVer = (await fetch(`${ctx.baseUrl}/api/v1/health`).then((r) => r.json())).global_version;
    const delRes = await fetch(`${ctx.baseUrl}/api/v1/admin/places/${createdPlace.id}`, {
      method: 'DELETE',
      headers: adminHeaders,
    });
    assert.equal(delRes.status, 200);
    const deleteDelta = await fetch(`${ctx.baseUrl}/api/v1/sync?sinceVersion=${preDeleteVer}`).then((r) => r.json());
    assert.equal(deleteDelta.places.length, 1);
    assert.ok(deleteDelta.places[0].deleted_at);

    // 11. Audit log captured actions
    const audit = await fetch(`${ctx.baseUrl}/api/v1/admin/audit-logs`, { headers: adminHeaders }).then((r) => r.json());
    assert.ok(audit.items.some((a) => a.action === 'CREATE_PLACE'));
    assert.ok(audit.items.some((a) => a.action === 'MODERATE_REVIEW'));
    assert.ok(audit.items.some((a) => a.action === 'DELETE_PLACE'));
    assert.ok(audit.items.some((a) => a.action === 'LOGIN_FAILED'));

    // 12. Path traversal check on uploads endpoint
    const trav = await fetch(`${ctx.baseUrl}/uploads/..%2Fpackage.json`);
    assert.equal(trav.status, 404);

    // 13. Real image upload (cover + gallery) + serving + quick map pin location patch
    const tinyPng = Buffer.from(
      'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==',
      'base64'
    );
    const fdCover = new FormData();
    fdCover.append('image', new Blob([tinyPng], { type: 'image/png' }), 'beach.png');
    const coverRes = await fetch(`${ctx.baseUrl}/api/v1/admin/places/${sables.id}/cover`, {
      method: 'POST',
      headers: { authorization: `Bearer ${loginData.token}` },
      body: fdCover,
    });
    assert.equal(coverRes.status, 201);
    const coverJson = await coverRes.json();
    assert.ok(coverJson.url.startsWith('/uploads/'));
    assert.equal(coverJson.item.image_url, coverJson.url);

    const servedImg = await fetch(`${ctx.baseUrl}${coverJson.url}`);
    assert.equal(servedImg.status, 200);
    assert.ok((servedImg.headers.get('content-type') || '').includes('image/png'));

    const fdGallery = new FormData();
    fdGallery.append('image', new Blob([tinyPng], { type: 'image/png' }), 'gallery.png');
    fdGallery.append('caption_ar', 'صورة تجريبية للشاطئ');
    const galRes = await fetch(`${ctx.baseUrl}/api/v1/admin/places/${sables.id}/media`, {
      method: 'POST',
      headers: { authorization: `Bearer ${loginData.token}` },
      body: fdGallery,
    });
    assert.equal(galRes.status, 201);
    const galItem = (await galRes.json()).item;

    const afterUpload = await fetch(`${ctx.baseUrl}/api/v1/places/${sables.id}`).then((r) => r.json());
    assert.equal(afterUpload.item.media.length, 1);
    assert.equal(afterUpload.item.media[0].id, galItem.id);

    const delMediaRes = await fetch(`${ctx.baseUrl}/api/v1/admin/media/${galItem.id}`, {
      method: 'DELETE',
      headers: { authorization: `Bearer ${loginData.token}` },
    });
    assert.equal(delMediaRes.status, 200);

    const locRes = await fetch(`${ctx.baseUrl}/api/v1/admin/places/${sables.id}/location`, {
      method: 'PATCH',
      headers: adminHeaders,
      body: JSON.stringify({ latitude: 37.06712, longitude: 7.34988, coordinates_verified: true }),
    });
    assert.equal(locRes.status, 200);
    const locItem = (await locRes.json()).item;
    assert.equal(locItem.latitude, 37.06712);
    assert.equal(locItem.coordinates_verified, true);
  } finally {
    ctx.cleanup();
  }
});
