// Zero-dependency request validators matching backend/src/utils/validation.js

const SLUG_RE = /^[a-z0-9-]+$/;
const IMAGE_KEY_RE = /^[a-z0-9_]+$/;
const PHONE_RE = /^[0-9+\s-]+$/;
const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const UUID_RE = /^[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i;
const ISO_DATE_RE = /^\d{4}-\d{2}-\d{2}(T\d{2}:\d{2}(:\d{2}(\.\d{1,3})?)?(Z|[+-]\d{2}:\d{2})?)?$/;

const DIFFICULTIES = new Set(['easy', 'moderate', 'rugged']);
const SWIM_STATUSES = new Set(['allowed', 'caution', 'prohibited', 'not_applicable']);
const VERIFY_STATUSES = new Set(['verified', 'pending_field_check', 'seasonal_update']);
const EVENT_TYPES = new Set(['urgent', 'alert', 'notice', 'note', 'event', 'season', 'heritage', 'festival', 'info']);
const DIRECTORY_CATEGORIES = new Set(['admin', 'health', 'education', 'religion', 'transport', 'commerce', 'tourism', 'other']);
const EMERGENCY_CATS = new Set([
  'civil_protection',
  'police',
  'gendarmerie',
  'medical',
  'maritime',
  'municipality',
  'child_protection',
]);
const REPORT_TYPES = new Set(['suggestion', 'issue', 'correction', 'safety']);
const ROLES = new Set(['super_admin', 'editor', 'moderator']);
const REVIEW_STATUSES = new Set(['pending', 'approved', 'rejected']);
const REPORT_STATUSES = new Set(['open', 'in_review', 'resolved', 'rejected']);
const ANNOUNCEMENT_KINDS = new Set(['announcement', 'auction', 'tender', 'invitation']);
const ONBOARDING_ACCENTS = new Set(['azure', 'coral', 'emerald', 'gold']);

function isSafeUrl(val) {
  if (!val) return true;
  if (val.startsWith('/uploads/') || val.startsWith('/assets/')) return !val.includes('..') && !val.includes('\\');
  try {
    const parsed = new URL(val);
    return parsed.protocol === 'https:';
  } catch {
    return false;
  }
}

function isPlainObject(val) {
  return Boolean(val) && typeof val === 'object' && !Array.isArray(val);
}

function checkStr(issues, data, key, { min = 0, max = 4000, trim = false, required = true, defaultVal = '', regex = null, msg = null } = {}) {
  const raw = data[key];
  if (raw === undefined || raw === null) {
    if (required) {
      issues.push({ path: key, message: `${key} is required` });
      return undefined;
    }
    return defaultVal;
  }
  if (typeof raw !== 'string') {
    issues.push({ path: key, message: `${key} must be a string` });
    return undefined;
  }
  const v = trim ? raw.trim() : raw;
  if (v.length < min || v.length > max) {
    issues.push({ path: key, message: msg || `${key} must be ${min}-${max} chars` });
    return undefined;
  }
  if (regex && v.length > 0 && !regex.test(v)) {
    issues.push({ path: key, message: msg || `${key} has invalid format` });
    return undefined;
  }
  return v;
}

function checkOptionalDate(issues, data, key) {
  const raw = data[key];
  if (raw === undefined || raw === null || raw === '') return null;
  if (typeof raw !== 'string') {
    issues.push({ path: key, message: `${key} must be an ISO date string` });
    return null;
  }
  const v = raw.trim();
  if (!v) return null;
  if (v.length > 40 || !ISO_DATE_RE.test(v)) {
    issues.push({ path: key, message: `${key} must be a valid YYYY-MM-DD or ISO date` });
    return null;
  }
  return v;
}

function checkEnum(issues, data, key, allowedSet, required = true) {
  const v = data[key];
  if (v === undefined && !required) return undefined;
  if (typeof v !== 'string' || !allowedSet.has(v)) {
    issues.push({ path: key, message: `${key} must be one of: ${[...allowedSet].join(', ')}` });
    return undefined;
  }
  return v;
}

function checkNum(issues, data, key, { min, max, int = false, nullable = false, required = true, defaultVal = undefined } = {}) {
  const v = data[key];
  if (v === undefined) {
    if (defaultVal !== undefined) return defaultVal;
    if (nullable || !required) return null;
    issues.push({ path: key, message: `${key} is required` });
    return undefined;
  }
  if (v === null) {
    if (nullable) return null;
    issues.push({ path: key, message: `${key} cannot be null` });
    return undefined;
  }
  if (typeof v !== 'number' || !Number.isFinite(v) || (int && !Number.isInteger(v)) || v < min || v > max) {
    issues.push({ path: key, message: `${key} must be a ${int ? 'whole ' : ''}number between ${min} and ${max}` });
    return undefined;
  }
  return v;
}

function checkBool(issues, data, key, defaultVal = false) {
  const v = data[key];
  if (v === undefined) return defaultVal;
  if (typeof v !== 'boolean') {
    issues.push({ path: key, message: `${key} must be a boolean` });
    return defaultVal;
  }
  return v;
}

function result(issues, value) {
  return issues.length > 0 ? { ok: false, issues } : { ok: true, data: value };
}

export function validatePlace(body) {
  if (!isPlainObject(body)) return { ok: false, issues: [{ path: 'body', message: 'Invalid JSON object' }] };
  const issues = [];
  const amenitiesRaw = body.amenities ?? [];
  let amenities = [];
  if (!Array.isArray(amenitiesRaw) || amenitiesRaw.length > 20 || amenitiesRaw.some((a) => typeof a !== 'string' || a.length > 60)) {
    issues.push({ path: 'amenities', message: 'amenities must be an array of up to 20 short strings' });
  } else {
    amenities = amenitiesRaw;
  }
  const imageUrl = checkStr(issues, body, 'image_url', { min: 0, max: 500, trim: true, required: false, defaultVal: '' }) ?? '';
  if (!isSafeUrl(imageUrl)) {
    issues.push({ path: 'image_url', message: 'Invalid URL protocol (only https:// or /uploads/ allowed)' });
  }
  const rawImgKey = checkStr(issues, body, 'image_key', { max: 80, trim: true, required: false, defaultVal: '', regex: IMAGE_KEY_RE });
  let mediaUrls = [];
  if (body.media_urls !== undefined) {
    if (!Array.isArray(body.media_urls) || body.media_urls.length > 20) {
      issues.push({ path: 'media_urls', message: 'media_urls must be an array of up to 20 URLs' });
    } else {
      const seenUrls = new Set();
      for (const u of body.media_urls) {
        if (typeof u !== 'string' || u.length > 500 || !isSafeUrl(u.trim())) {
          issues.push({ path: 'media_urls', message: 'Invalid URL in media_urls' });
          break;
        }
        const trimmed = u.trim();
        if (trimmed && trimmed !== imageUrl && !seenUrls.has(trimmed)) {
          seenUrls.add(trimmed);
          mediaUrls.push(trimmed);
        }
      }
    }
  }

  const out = {
    category_id: checkStr(issues, body, 'category_id', { min: 2, max: 64 }),
    slug: checkStr(issues, body, 'slug', { min: 2, max: 100, trim: true, regex: SLUG_RE }),
    name_ar: checkStr(issues, body, 'name_ar', { min: 2, max: 150, trim: true }),
    name_fr: checkStr(issues, body, 'name_fr', { min: 2, max: 150, trim: true }),
    summary_ar: checkStr(issues, body, 'summary_ar', { min: 4, max: 300, trim: true }),
    summary_fr: checkStr(issues, body, 'summary_fr', { min: 4, max: 300, trim: true }),
    description_ar: checkStr(issues, body, 'description_ar', { min: 10, max: 4000, trim: true }),
    description_fr: checkStr(issues, body, 'description_fr', { min: 10, max: 4000, trim: true }),
    tips_ar: checkStr(issues, body, 'tips_ar', { max: 1000, required: false, defaultVal: '' }),
    tips_fr: checkStr(issues, body, 'tips_fr', { max: 1000, required: false, defaultVal: '' }),
    latitude: checkNum(issues, body, 'latitude', { min: 36.0, max: 38.0, nullable: true, required: false }),
    longitude: checkNum(issues, body, 'longitude', { min: 6.0, max: 9.0, nullable: true, required: false }),
    coordinates_verified: checkBool(issues, body, 'coordinates_verified', false),
    access_difficulty: checkEnum(issues, body, 'access_difficulty', DIFFICULTIES),
    swimming_status: checkEnum(issues, body, 'swimming_status', SWIM_STATUSES),
    verification_status: checkEnum(issues, body, 'verification_status', VERIFY_STATUSES),
    source_note: checkStr(issues, body, 'source_note', { max: 500, required: false, defaultVal: '' }),
    phone: checkStr(issues, body, 'phone', { max: 40, trim: true, required: false, defaultVal: '', regex: PHONE_RE, msg: 'Invalid phone number' }),
    opening_hours: checkStr(issues, body, 'opening_hours', { max: 200, required: false, defaultVal: '' }),
    amenities,
    image_key: rawImgKey || '',
    image_url: imageUrl,
    media_urls: mediaUrls,
    is_featured: checkBool(issues, body, 'is_featured', false),
    is_published: checkBool(issues, body, 'is_published', true),
  };
  return result(issues, out);
}

export function validateLocationPatch(body) {
  if (!isPlainObject(body)) return { ok: false, issues: [{ path: 'body', message: 'Invalid JSON object' }] };
  const issues = [];
  return result(issues, {
    latitude: checkNum(issues, body, 'latitude', { min: 36.0, max: 38.0 }),
    longitude: checkNum(issues, body, 'longitude', { min: 6.0, max: 9.0 }),
    coordinates_verified: checkBool(issues, body, 'coordinates_verified', true),
  });
}

export function validateItinerary(body) {
  if (!isPlainObject(body)) return { ok: false, issues: [{ path: 'body', message: 'Invalid JSON object' }] };
  const issues = [];
  const stopsRaw = body.stops;
  const stops = [];
  if (!Array.isArray(stopsRaw) || stopsRaw.length < 1 || stopsRaw.length > 20) {
    issues.push({ path: 'stops', message: 'stops must contain 1-20 items' });
  } else {
    stopsRaw.forEach((s, idx) => {
      if (!isPlainObject(s)) {
        issues.push({ path: `stops.${idx}`, message: 'invalid stop' });
        return;
      }
      stops.push({
        place_id: checkStr(issues, s, 'place_id', { min: 2, max: 64, trim: true }),
        stop_order: checkNum(issues, s, 'stop_order', { min: 1, max: 50, int: true }),
        note_ar: checkStr(issues, s, 'note_ar', { max: 300, required: false, defaultVal: '' }),
        note_fr: checkStr(issues, s, 'note_fr', { max: 300, required: false, defaultVal: '' }),
      });
    });
  }
  const titleAr = checkStr(issues, body, 'title_ar', { min: 3, max: 160, trim: true });
  const titleFr = checkStr(issues, body, 'title_fr', { max: 160, trim: true, required: false, defaultVal: '' });
  const summaryAr = checkStr(issues, body, 'summary_ar', { min: 5, max: 500, trim: true });
  const summaryFr = checkStr(issues, body, 'summary_fr', { max: 500, trim: true, required: false, defaultVal: '' });
  const imageUrl = checkStr(issues, body, 'image_url', { max: 600, trim: true, required: false, defaultVal: '' }) ?? '';
  if (!isSafeUrl(imageUrl)) {
    issues.push({ path: 'image_url', message: 'Invalid URL protocol (only https:// or /uploads/ allowed)' });
  }
  const rawImgKey = checkStr(issues, body, 'image_key', { max: 80, trim: true, required: false, defaultVal: '', regex: IMAGE_KEY_RE });
  return result(issues, {
    title_ar: titleAr,
    title_fr: titleFr || titleAr,
    summary_ar: summaryAr,
    summary_fr: summaryFr || summaryAr,
    distance_km: checkNum(issues, body, 'distance_km', { min: 0.1, max: 300 }),
    duration_minutes: checkNum(issues, body, 'duration_minutes', { min: 10, max: 2880, int: true }),
    difficulty: checkEnum(issues, body, 'difficulty', DIFFICULTIES),
    image_key: rawImgKey || '',
    image_url: imageUrl,
    is_published: checkBool(issues, body, 'is_published', true),
    stops,
  });
}

export function validateEvent(body) {
  if (!isPlainObject(body)) return { ok: false, issues: [{ path: 'body', message: 'Invalid JSON object' }] };
  const issues = [];
  const startsAt = checkOptionalDate(issues, body, 'starts_at');
  const endsAt = checkOptionalDate(issues, body, 'ends_at');
  if (startsAt && endsAt && endsAt.slice(0, 10) < startsAt.slice(0, 10)) {
    issues.push({ path: 'ends_at', message: 'ends_at must be on or after starts_at' });
  }
  const titleAr = checkStr(issues, body, 'title_ar', { min: 0, max: 160, trim: true });
const titleFr = checkStr(issues, body, 'title_fr', { min: 0, max: 160, trim: true });
const bodyAr = checkStr(issues, body, 'body_ar', { min: 0, max: 2000, trim: true });
const bodyFr = checkStr(issues, body, 'body_fr', { min: 0, max: 2000, trim: true });
if (!titleAr && !bodyAr) {
  issues.push({ path: 'title_ar', message: 'Either title_ar or body_ar is required' });
}
  return result(issues, {
    title_ar: titleAr || '',
title_fr: titleFr || titleAr || '',
body_ar: bodyAr || '',
body_fr: bodyFr || bodyAr || '',
    event_type: checkEnum(issues, body, 'event_type', EVENT_TYPES),
    starts_at: startsAt,
    ends_at: endsAt,
    is_published: checkBool(issues, body, 'is_published', true),
  });
}

export function validateEmergency(body) {
  if (!isPlainObject(body)) return { ok: false, issues: [{ path: 'body', message: 'Invalid JSON object' }] };
  const issues = [];
  return result(issues, {
    label_ar: checkStr(issues, body, 'label_ar', { min: 2, max: 140, trim: true }),
    label_fr: checkStr(issues, body, 'label_fr', { min: 2, max: 140, trim: true }),
    number: checkStr(issues, body, 'number', { min: 2, max: 30, trim: true, regex: PHONE_RE }),
    category: checkEnum(issues, body, 'category', EMERGENCY_CATS),
    description_ar: checkStr(issues, body, 'description_ar', { max: 400, required: false, defaultVal: '' }),
    description_fr: checkStr(issues, body, 'description_fr', { max: 400, required: false, defaultVal: '' }),
    priority: checkNum(issues, body, 'priority', { min: 1, max: 100, int: true, required: false, defaultVal: 10 }),
  });
}

export function validateReviewCreate(body) {
  if (!isPlainObject(body)) return { ok: false, issues: [{ path: 'body', message: 'Invalid JSON object' }] };
  const issues = [];
  let clientUuid = undefined;
  if (body.client_uuid !== undefined && body.client_uuid !== null && body.client_uuid !== '') {
    if (typeof body.client_uuid !== 'string' || !UUID_RE.test(body.client_uuid)) {
      issues.push({ path: 'client_uuid', message: 'Invalid UUID' });
    } else {
      clientUuid = body.client_uuid;
    }
  }
  return result(issues, {
    place_id: checkStr(issues, body, 'place_id', { min: 2, max: 64, trim: true }),
    author_name: checkStr(issues, body, 'author_name', { min: 2, max: 80, trim: true }),
    rating: checkNum(issues, body, 'rating', { min: 1, max: 5, int: true }),
    comment: checkStr(issues, body, 'comment', { min: 4, max: 1000, trim: true }),
    client_uuid: clientUuid,
  });
}

export function validateReportCreate(body) {
  if (!isPlainObject(body)) return { ok: false, issues: [{ path: 'body', message: 'Invalid JSON object' }] };
  const issues = [];
  let clientUuid = undefined;
  if (body.client_uuid !== undefined && body.client_uuid !== null && body.client_uuid !== '') {
    if (typeof body.client_uuid !== 'string' || !UUID_RE.test(body.client_uuid)) {
      issues.push({ path: 'client_uuid', message: 'Invalid UUID' });
    } else {
      clientUuid = body.client_uuid;
    }
  }
  const placeId = body.place_id == null || body.place_id === '' ? null : checkStr(issues, body, 'place_id', { min: 2, max: 64, trim: true });
  return result(issues, {
    report_type: checkEnum(issues, body, 'report_type', REPORT_TYPES),
    place_id: placeId,
    title: checkStr(issues, body, 'title', { min: 3, max: 140, trim: true }),
    details: checkStr(issues, body, 'details', { min: 6, max: 2000, trim: true }),
    reporter_contact: checkStr(issues, body, 'reporter_contact', { max: 120, trim: true, required: false, defaultVal: '' }),
    latitude: checkNum(issues, body, 'latitude', { min: 36.0, max: 38.0, nullable: true, required: false }),
    longitude: checkNum(issues, body, 'longitude', { min: 6.0, max: 9.0, nullable: true, required: false }),
    client_uuid: clientUuid,
  });
}

export function validateLogin(body) {
  if (!isPlainObject(body)) return { ok: false, issues: [{ path: 'body', message: 'Invalid JSON object' }] };
  const issues = [];
  const email = checkStr(issues, body, 'email', { min: 5, max: 160, trim: true, regex: EMAIL_RE, msg: 'Valid email is required' });
  const password = checkStr(issues, body, 'password', { min: 6, max: 128 });
  return result(issues, { email, password });
}

export function validateUserCreate(body) {
  if (!isPlainObject(body)) return { ok: false, issues: [{ path: 'body', message: 'Invalid JSON object' }] };
  const issues = [];
  return result(issues, {
    email: checkStr(issues, body, 'email', { min: 5, max: 160, trim: true, regex: EMAIL_RE }),
    full_name: checkStr(issues, body, 'full_name', { min: 2, max: 100, trim: true }),
    password: checkStr(issues, body, 'password', { min: 10, max: 128 }),
    role: checkEnum(issues, body, 'role', ROLES),
  });
}

export function validateUserUpdate(body) {
  if (!isPlainObject(body)) return { ok: false, issues: [{ path: 'body', message: 'Invalid JSON object' }] };
  const issues = [];
  const out = {};
  if (body.full_name !== undefined) out.full_name = checkStr(issues, body, 'full_name', { min: 2, max: 100, trim: true });
  if (body.role !== undefined) out.role = checkEnum(issues, body, 'role', ROLES);
  if (body.is_active !== undefined) {
    if (typeof body.is_active !== 'boolean') issues.push({ path: 'is_active', message: 'is_active must be boolean' });
    else out.is_active = body.is_active;
  }
  if (body.password !== undefined) out.password = checkStr(issues, body, 'password', { min: 10, max: 128 });
  return result(issues, out);
}

export function validateModeration(body) {
  if (!isPlainObject(body)) return { ok: false, issues: [{ path: 'body', message: 'Invalid JSON object' }] };
  const issues = [];
  return result(issues, { status: checkEnum(issues, body, 'status', REVIEW_STATUSES) });
}

export function validateReportStatus(body) {
  if (!isPlainObject(body)) return { ok: false, issues: [{ path: 'body', message: 'Invalid JSON object' }] };
  const issues = [];
  return result(issues, {
    status: checkEnum(issues, body, 'status', REPORT_STATUSES),
    admin_note: checkStr(issues, body, 'admin_note', { max: 1000, required: false, defaultVal: '' }),
  });
}

function checkSafeUrl(issues, body, key, required = false) {
  const v = checkStr(issues, body, key, { min: required ? 1 : 0, max: 600, trim: true, required, defaultVal: '' }) ?? '';
  if (!isSafeUrl(v)) {
    issues.push({ path: key, message: 'Invalid URL protocol (only https:// or /uploads/ allowed)' });
  }
  return v;
}

export function validateMunicipality(body) {
  if (!isPlainObject(body)) return { ok: false, issues: [{ path: 'body', message: 'Invalid JSON object' }] };
  const issues = [];
  const servicesRaw = body.services ?? [];
  let services = [];
  if (!Array.isArray(servicesRaw) || servicesRaw.length > 30 || servicesRaw.some((s) => typeof s !== 'string' || s.length > 120)) {
    issues.push({ path: 'services', message: 'services must be an array of up to 30 strings' });
  } else {
    services = servicesRaw.map((s) => s.trim()).filter(Boolean);
  }
  return result(issues, {
    name_ar: checkStr(issues, body, 'name_ar', { min: 2, max: 160, trim: true }),
    name_fr: checkStr(issues, body, 'name_fr', { min: 2, max: 160, trim: true }),
    founded_note_ar: checkStr(issues, body, 'founded_note_ar', { max: 200, required: false, defaultVal: '' }),
    founded_note_fr: checkStr(issues, body, 'founded_note_fr', { max: 200, required: false, defaultVal: '' }),
    description_ar: checkStr(issues, body, 'description_ar', { min: 10, max: 4000 }),
    description_fr: checkStr(issues, body, 'description_fr', { min: 10, max: 4000 }),
    address_ar: checkStr(issues, body, 'address_ar', { max: 250, required: false, defaultVal: '' }),
    address_fr: checkStr(issues, body, 'address_fr', { max: 250, required: false, defaultVal: '' }),
    postal_code: checkStr(issues, body, 'postal_code', { max: 20, trim: true, required: false, defaultVal: '23014' }),
    daira_ar: checkStr(issues, body, 'daira_ar', { max: 120, required: false, defaultVal: '' }),
    daira_fr: checkStr(issues, body, 'daira_fr', { max: 120, required: false, defaultVal: '' }),
    wilaya_ar: checkStr(issues, body, 'wilaya_ar', { max: 120, required: false, defaultVal: '' }),
    wilaya_fr: checkStr(issues, body, 'wilaya_fr', { max: 120, required: false, defaultVal: '' }),
    phone: checkStr(issues, body, 'phone', { max: 40, trim: true, required: false, defaultVal: '', regex: PHONE_RE, msg: 'Invalid phone number' }),
    email: checkStr(issues, body, 'email', { max: 160, trim: true, required: false, defaultVal: '', regex: EMAIL_RE, msg: 'Invalid email format' }),
    opening_hours_ar: checkStr(issues, body, 'opening_hours_ar', { max: 250, required: false, defaultVal: '' }),
    opening_hours_fr: checkStr(issues, body, 'opening_hours_fr', { max: 250, required: false, defaultVal: '' }),
    services,
    hero_image_url: checkSafeUrl(issues, body, 'hero_image_url', false),
    latitude: checkNum(issues, body, 'latitude', { min: 36.0, max: 38.0, nullable: true, required: false }),
    longitude: checkNum(issues, body, 'longitude', { min: 6.0, max: 9.0, nullable: true, required: false }),
  });
}

export function validateMayor(body) {
  if (!isPlainObject(body)) return { ok: false, issues: [{ path: 'body', message: 'Invalid JSON object' }] };
  const issues = [];
  return result(issues, {
    name_ar: checkStr(issues, body, 'name_ar', { min: 2, max: 140, trim: true }),
    name_fr: checkStr(issues, body, 'name_fr', { min: 2, max: 140, trim: true }),
    period_ar: checkStr(issues, body, 'period_ar', { min: 2, max: 60, trim: true }),
    period_fr: checkStr(issues, body, 'period_fr', { min: 2, max: 60, trim: true }),
    is_dec: checkBool(issues, body, 'is_dec', false),
    is_current: checkBool(issues, body, 'is_current', false),
    photo_url: checkSafeUrl(issues, body, 'photo_url', false),
    bio_ar: checkStr(issues, body, 'bio_ar', { max: 1500, required: false, defaultVal: '' }),
    bio_fr: checkStr(issues, body, 'bio_fr', { max: 1500, required: false, defaultVal: '' }),
    sort_order: checkNum(issues, body, 'sort_order', { min: 0, max: 500, int: true, required: false, defaultVal: 0 }),
  });
}

export function validateHistoryEntry(body) {
  if (!isPlainObject(body)) return { ok: false, issues: [{ path: 'body', message: 'Invalid JSON object' }] };
  const issues = [];
  return result(issues, {
    era_label_ar: checkStr(issues, body, 'era_label_ar', { min: 2, max: 100, trim: true }),
    era_label_fr: checkStr(issues, body, 'era_label_fr', { min: 2, max: 100, trim: true }),
    year_range: checkStr(issues, body, 'year_range', { min: 2, max: 60, trim: true }),
    title_ar: checkStr(issues, body, 'title_ar', { min: 2, max: 160, trim: true }),
    title_fr: checkStr(issues, body, 'title_fr', { min: 2, max: 160, trim: true }),
    body_ar: checkStr(issues, body, 'body_ar', { min: 5, max: 3000 }),
    body_fr: checkStr(issues, body, 'body_fr', { min: 5, max: 3000 }),
    sort_order: checkNum(issues, body, 'sort_order', { min: 0, max: 500, int: true, required: false, defaultVal: 0 }),
    source_note: checkStr(issues, body, 'source_note', { max: 300, required: false, defaultVal: '' }),
    image_url: checkSafeUrl(issues, body, 'image_url', false),
  });
}

export function validateArchivePhoto(body) {
  if (!isPlainObject(body)) return { ok: false, issues: [{ path: 'body', message: 'Invalid JSON object' }] };
  const issues = [];
  return result(issues, {
    title_ar: checkStr(issues, body, 'title_ar', { min: 2, max: 160, trim: true }),
    title_fr: checkStr(issues, body, 'title_fr', { min: 2, max: 160, trim: true }),
    era_label: checkStr(issues, body, 'era_label', { max: 80, required: false, defaultVal: '' }),
    year_label: checkStr(issues, body, 'year_label', { max: 40, required: false, defaultVal: '' }),
    caption_ar: checkStr(issues, body, 'caption_ar', { max: 1200, required: false, defaultVal: '' }),
    caption_fr: checkStr(issues, body, 'caption_fr', { max: 1200, required: false, defaultVal: '' }),
    image_url: checkSafeUrl(issues, body, 'image_url', true),
    credit_note: checkStr(issues, body, 'credit_note', { max: 200, required: false, defaultVal: '' }),
    sort_order: checkNum(issues, body, 'sort_order', { min: 0, max: 500, int: true, required: false, defaultVal: 0 }),
  });
}

export function validateThenAndNow(body) {
  if (!isPlainObject(body)) return { ok: false, issues: [{ path: 'body', message: 'Invalid JSON object' }] };
  const issues = [];
  const placeId = body.place_id == null || body.place_id === '' ? null : checkStr(issues, body, 'place_id', { min: 2, max: 64, trim: true });
  return result(issues, {
    title_ar: checkStr(issues, body, 'title_ar', { min: 2, max: 160, trim: true }),
    title_fr: checkStr(issues, body, 'title_fr', { min: 2, max: 160, trim: true }),
    description_ar: checkStr(issues, body, 'description_ar', { max: 1500, required: false, defaultVal: '' }),
    description_fr: checkStr(issues, body, 'description_fr', { max: 1500, required: false, defaultVal: '' }),
    old_year_label: checkStr(issues, body, 'old_year_label', { max: 40, required: false, defaultVal: 'أمس' }),
    new_year_label: checkStr(issues, body, 'new_year_label', { max: 40, required: false, defaultVal: 'اليوم' }),
    old_image_url: checkSafeUrl(issues, body, 'old_image_url', true),
    new_image_url: checkSafeUrl(issues, body, 'new_image_url', true),
    place_id: placeId,
    sort_order: checkNum(issues, body, 'sort_order', { min: 0, max: 500, int: true, required: false, defaultVal: 0 }),
  });
}

export function validateAnnouncement(body) {
  if (!isPlainObject(body)) return { ok: false, issues: [{ path: 'body', message: 'Invalid JSON object' }] };
  const issues = [];
  const kind = checkEnum(issues, body, 'kind', ANNOUNCEMENT_KINDS);
  const DEFAULT_KIND_AR = { announcement: 'إعلان', auction: 'مزايدة', tender: 'استشارة', invitation: 'دعوة' };
  const DEFAULT_KIND_FR = { announcement: 'Avis', auction: 'Enchère', tender: 'Consultation', invitation: 'Invitation' };
  const rawTitleAr = checkStr(issues, body, 'title_ar', { max: 80, trim: true, required: false, defaultVal: '' }) ?? '';
  const rawTitleFr = checkStr(issues, body, 'title_fr', { max: 80, trim: true, required: false, defaultVal: '' }) ?? '';
  const isDefaultAr = !rawTitleAr || rawTitleAr === DEFAULT_KIND_AR[kind];
  const titleAr = rawTitleAr || DEFAULT_KIND_AR[kind] || 'إعلان';
  const titleFr = rawTitleFr || (isDefaultAr ? (DEFAULT_KIND_FR[kind] || titleAr) : rawTitleAr);
  const startsRaw = checkOptionalDate(issues, body, 'starts_at');
  const endsRaw = checkOptionalDate(issues, body, 'ends_at');
  if (startsRaw && endsRaw && endsRaw.slice(0, 10) < startsRaw.slice(0, 10)) {
    issues.push({ path: 'ends_at', message: 'ends_at must be on or after starts_at' });
  }
  const rawCover = checkSafeUrl(issues, body, 'image_url', false) || '';
  const images = [];
  const seenImg = new Set();
  if (rawCover) {
    images.push(rawCover);
    seenImg.add(rawCover);
  }
  if (body.images !== undefined) {
    if (!Array.isArray(body.images) || body.images.length > 15) {
      issues.push({ path: 'images', message: 'images must be an array of up to 15 image URLs' });
    } else {
      for (const u of body.images) {
        if (typeof u !== 'string' || u.length > 600 || !isSafeUrl(u.trim())) {
          issues.push({ path: 'images', message: 'Invalid URL in images (only https:// or /uploads/ allowed)' });
          break;
        }
        const trimmed = u.trim();
        if (trimmed && !seenImg.has(trimmed)) {
          seenImg.add(trimmed);
          images.push(trimmed);
        }
      }
    }
  }
  return result(issues, {
    title_ar: titleAr,
    title_fr: titleFr,
    kind,
    image_url: images[0] || '',
    images,
    starts_at: startsRaw,
    ends_at: endsRaw,
    sort_order: checkNum(issues, body, 'sort_order', { min: 0, max: 500, int: true, required: false, defaultVal: 0 }),
    is_published: checkBool(issues, body, 'is_published', true),
  });
}

export function validateDirectoryItem(body) {
  if (!isPlainObject(body)) return { ok: false, issues: [{ path: 'body', message: 'Invalid JSON object' }] };
  const issues = [];
  const nameAr = checkStr(issues, body, 'name_ar', { min: 2, max: 140, trim: true });
  const nameFr = checkStr(issues, body, 'name_fr', { max: 140, trim: true, required: false, defaultVal: '' });
  const descAr = checkStr(issues, body, 'description_ar', { max: 800, trim: true, required: false, defaultVal: '' });
  const descFr = checkStr(issues, body, 'description_fr', { max: 800, trim: true, required: false, defaultVal: '' });
  const phone = checkStr(issues, body, 'phone', { max: 30, trim: true, required: false, defaultVal: '', regex: PHONE_RE, msg: 'Invalid phone number' }) ?? '';
  return result(issues, {
    name_ar: nameAr,
    name_fr: nameFr || nameAr,
    category: checkEnum(issues, body, 'category', DIRECTORY_CATEGORIES),
    description_ar: descAr,
    description_fr: descFr || descAr,
    address_ar: checkStr(issues, body, 'address_ar', { max: 200, trim: true, required: false, defaultVal: '' }),
    phone,
    opening_hours_ar: checkStr(issues, body, 'opening_hours_ar', { max: 140, trim: true, required: false, defaultVal: '' }),
    latitude: checkNum(issues, body, 'latitude', { min: 36.0, max: 38.0, nullable: true, required: false }),
    longitude: checkNum(issues, body, 'longitude', { min: 6.0, max: 9.0, nullable: true, required: false }),
    sort_order: checkNum(issues, body, 'sort_order', { min: 0, max: 500, int: true, required: false, defaultVal: 10 }),
    is_published: checkBool(issues, body, 'is_published', true),
  });
}

export function validateOnboardingSlide(body) {
  if (!isPlainObject(body)) return { ok: false, issues: [{ path: 'body', message: 'Invalid JSON object' }] };
  const issues = [];
  const badgeAr = checkStr(issues, body, 'badge_ar', { max: 60, trim: true, required: false, defaultVal: '' });
  const badgeFr = checkStr(issues, body, 'badge_fr', { max: 60, trim: true, required: false, defaultVal: '' });
  const titleAr = checkStr(issues, body, 'title_ar', { min: 2, max: 120, trim: true });
  const titleFr = checkStr(issues, body, 'title_fr', { max: 120, trim: true, required: false, defaultVal: '' });
  const bodyAr = checkStr(issues, body, 'body_ar', { max: 400, trim: true, required: false, defaultVal: '' });
  const bodyFr = checkStr(issues, body, 'body_fr', { max: 400, trim: true, required: false, defaultVal: '' });
  const rawImgKey = checkStr(issues, body, 'image_key', { max: 80, trim: true, required: false, defaultVal: '', regex: IMAGE_KEY_RE });
  const accentColor = body.accent_color === undefined ? 'azure' : checkEnum(issues, body, 'accent_color', ONBOARDING_ACCENTS);
  return result(issues, {
    badge_ar: badgeAr,
    badge_fr: badgeFr || badgeAr,
    title_ar: titleAr,
    title_fr: titleFr || titleAr,
    body_ar: bodyAr,
    body_fr: bodyFr || bodyAr,
    image_url: checkSafeUrl(issues, body, 'image_url', false),
    image_key: rawImgKey || '',
    accent_color: accentColor,
    sort_order: checkNum(issues, body, 'sort_order', { min: 0, max: 100, int: true, required: false, defaultVal: 1 }),
    is_published: checkBool(issues, body, 'is_published', true),
  });
}
