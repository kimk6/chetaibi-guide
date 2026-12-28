CREATE TABLE IF NOT EXISTS sync_meta (
  id INTEGER PRIMARY KEY CHECK (id = 1),
  global_version INTEGER NOT NULL DEFAULT 1,
  last_changed_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS users (
  id TEXT PRIMARY KEY,
  email TEXT NOT NULL UNIQUE,
  full_name TEXT NOT NULL,
  password_hash TEXT NOT NULL,
  role TEXT NOT NULL CHECK (role IN ('super_admin', 'editor', 'moderator')),
  is_active INTEGER NOT NULL DEFAULT 1,
  created_at TEXT NOT NULL,
  updated_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS categories (
  id TEXT PRIMARY KEY,
  slug TEXT NOT NULL UNIQUE,
  name_ar TEXT NOT NULL,
  name_fr TEXT NOT NULL,
  icon_key TEXT NOT NULL,
  sort_order INTEGER NOT NULL DEFAULT 0,
  version INTEGER NOT NULL DEFAULT 1,
  updated_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS places (
  id TEXT PRIMARY KEY,
  category_id TEXT NOT NULL,
  slug TEXT NOT NULL UNIQUE,
  name_ar TEXT NOT NULL,
  name_fr TEXT NOT NULL,
  summary_ar TEXT NOT NULL,
  summary_fr TEXT NOT NULL,
  description_ar TEXT NOT NULL,
  description_fr TEXT NOT NULL,
  tips_ar TEXT NOT NULL DEFAULT '',
  tips_fr TEXT NOT NULL DEFAULT '',
  latitude REAL,
  longitude REAL,
  coordinates_verified INTEGER NOT NULL DEFAULT 0,
  access_difficulty TEXT NOT NULL CHECK (access_difficulty IN ('easy', 'moderate', 'rugged')),
  swimming_status TEXT NOT NULL CHECK (swimming_status IN ('allowed', 'caution', 'prohibited', 'not_applicable')),
  verification_status TEXT NOT NULL CHECK (verification_status IN ('verified', 'pending_field_check', 'seasonal_update')),
  source_note TEXT NOT NULL DEFAULT '',
  phone TEXT NOT NULL DEFAULT '',
  opening_hours TEXT NOT NULL DEFAULT '',
  amenities_json TEXT NOT NULL DEFAULT '[]',
  image_key TEXT NOT NULL DEFAULT 'chetaibi_hero_baie',
  image_url TEXT NOT NULL DEFAULT '',
  is_featured INTEGER NOT NULL DEFAULT 0,
  is_published INTEGER NOT NULL DEFAULT 1,
  version INTEGER NOT NULL DEFAULT 1,
  created_by TEXT,
  created_at TEXT NOT NULL,
  updated_at TEXT NOT NULL,
  deleted_at TEXT,
  FOREIGN KEY (category_id) REFERENCES categories(id),
  FOREIGN KEY (created_by) REFERENCES users(id)
);

CREATE TABLE IF NOT EXISTS place_media (
  id TEXT PRIMARY KEY,
  place_id TEXT NOT NULL,
  url TEXT NOT NULL,
  caption_ar TEXT NOT NULL DEFAULT '',
  caption_fr TEXT NOT NULL DEFAULT '',
  license_note TEXT NOT NULL DEFAULT '',
  sort_order INTEGER NOT NULL DEFAULT 0,
  created_at TEXT NOT NULL,
  FOREIGN KEY (place_id) REFERENCES places(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS itineraries (
  id TEXT PRIMARY KEY,
  title_ar TEXT NOT NULL,
  title_fr TEXT NOT NULL,
  summary_ar TEXT NOT NULL,
  summary_fr TEXT NOT NULL,
  distance_km REAL NOT NULL DEFAULT 0,
  duration_minutes INTEGER NOT NULL DEFAULT 0,
  difficulty TEXT NOT NULL CHECK (difficulty IN ('easy', 'moderate', 'rugged')),
  image_key TEXT NOT NULL DEFAULT 'chetaibi_hero_baie',
  image_url TEXT NOT NULL DEFAULT '',
  is_published INTEGER NOT NULL DEFAULT 1,
  version INTEGER NOT NULL DEFAULT 1,
  created_at TEXT NOT NULL,
  updated_at TEXT NOT NULL,
  deleted_at TEXT
);

CREATE TABLE IF NOT EXISTS itinerary_stops (
  id TEXT PRIMARY KEY,
  itinerary_id TEXT NOT NULL,
  place_id TEXT NOT NULL,
  stop_order INTEGER NOT NULL,
  note_ar TEXT NOT NULL DEFAULT '',
  note_fr TEXT NOT NULL DEFAULT '',
  FOREIGN KEY (itinerary_id) REFERENCES itineraries(id) ON DELETE CASCADE,
  FOREIGN KEY (place_id) REFERENCES places(id)
);

CREATE TABLE IF NOT EXISTS events (
  id TEXT PRIMARY KEY,
  title_ar TEXT NOT NULL,
  title_fr TEXT NOT NULL,
  body_ar TEXT NOT NULL,
  body_fr TEXT NOT NULL,
  event_type TEXT NOT NULL CHECK (event_type IN ('season', 'heritage', 'alert', 'festival', 'info')),
  starts_at TEXT,
  ends_at TEXT,
  is_published INTEGER NOT NULL DEFAULT 1,
  version INTEGER NOT NULL DEFAULT 1,
  created_at TEXT NOT NULL,
  updated_at TEXT NOT NULL,
  deleted_at TEXT
);

CREATE TABLE IF NOT EXISTS emergency_contacts (
  id TEXT PRIMARY KEY,
  label_ar TEXT NOT NULL,
  label_fr TEXT NOT NULL,
  number TEXT NOT NULL,
  category TEXT NOT NULL CHECK (category IN ('civil_protection', 'police', 'gendarmerie', 'medical', 'maritime', 'municipality', 'child_protection')),
  description_ar TEXT NOT NULL DEFAULT '',
  description_fr TEXT NOT NULL DEFAULT '',
  priority INTEGER NOT NULL DEFAULT 10,
  version INTEGER NOT NULL DEFAULT 1,
  updated_at TEXT NOT NULL,
  deleted_at TEXT
);

CREATE TABLE IF NOT EXISTS history_entries (
  id TEXT PRIMARY KEY,
  era_label_ar TEXT NOT NULL,
  era_label_fr TEXT NOT NULL,
  year_range TEXT NOT NULL,
  title_ar TEXT NOT NULL,
  title_fr TEXT NOT NULL,
  body_ar TEXT NOT NULL,
  body_fr TEXT NOT NULL,
  sort_order INTEGER NOT NULL DEFAULT 0,
  source_note TEXT NOT NULL DEFAULT '',
  image_url TEXT NOT NULL DEFAULT '',
  version INTEGER NOT NULL DEFAULT 1,
  updated_at TEXT NOT NULL,
  deleted_at TEXT
);

CREATE TABLE IF NOT EXISTS reviews (
  id TEXT PRIMARY KEY,
  place_id TEXT NOT NULL,
  author_name TEXT NOT NULL,
  rating INTEGER NOT NULL CHECK (rating BETWEEN 1 AND 5),
  comment TEXT NOT NULL,
  status TEXT NOT NULL DEFAULT 'pending' CHECK (status IN ('pending', 'approved', 'rejected')),
  client_uuid TEXT UNIQUE,
  created_at TEXT NOT NULL,
  moderated_at TEXT,
  moderated_by TEXT,
  FOREIGN KEY (place_id) REFERENCES places(id),
  FOREIGN KEY (moderated_by) REFERENCES users(id)
);

CREATE TABLE IF NOT EXISTS community_reports (
  id TEXT PRIMARY KEY,
  report_type TEXT NOT NULL CHECK (report_type IN ('suggestion', 'issue', 'correction', 'safety')),
  place_id TEXT,
  title TEXT NOT NULL,
  details TEXT NOT NULL,
  reporter_contact TEXT NOT NULL DEFAULT '',
  latitude REAL,
  longitude REAL,
  status TEXT NOT NULL DEFAULT 'open' CHECK (status IN ('open', 'in_review', 'resolved', 'rejected')),
  admin_note TEXT NOT NULL DEFAULT '',
  client_uuid TEXT UNIQUE,
  created_at TEXT NOT NULL,
  updated_at TEXT NOT NULL,
  handled_by TEXT,
  FOREIGN KEY (place_id) REFERENCES places(id),
  FOREIGN KEY (handled_by) REFERENCES users(id)
);

CREATE TABLE IF NOT EXISTS audit_logs (
  id TEXT PRIMARY KEY,
  actor_id TEXT,
  actor_email TEXT NOT NULL DEFAULT 'system',
  action TEXT NOT NULL,
  entity_type TEXT NOT NULL,
  entity_id TEXT NOT NULL DEFAULT '',
  details_json TEXT NOT NULL DEFAULT '{}',
  created_at TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_places_category ON places(category_id);
CREATE INDEX IF NOT EXISTS idx_places_version ON places(version);
CREATE INDEX IF NOT EXISTS idx_places_published ON places(is_published, deleted_at);
CREATE INDEX IF NOT EXISTS idx_itineraries_version ON itineraries(version);
CREATE INDEX IF NOT EXISTS idx_events_version ON events(version);
CREATE INDEX IF NOT EXISTS idx_emergency_version ON emergency_contacts(version);
CREATE INDEX IF NOT EXISTS idx_reviews_place_status ON reviews(place_id, status);
CREATE INDEX IF NOT EXISTS idx_reports_status ON community_reports(status);
CREATE INDEX IF NOT EXISTS idx_audit_created ON audit_logs(created_at DESC);

CREATE TABLE IF NOT EXISTS municipality_profile (
  id TEXT PRIMARY KEY,
  name_ar TEXT NOT NULL,
  name_fr TEXT NOT NULL,
  founded_note_ar TEXT NOT NULL DEFAULT '',
  founded_note_fr TEXT NOT NULL DEFAULT '',
  description_ar TEXT NOT NULL,
  description_fr TEXT NOT NULL,
  address_ar TEXT NOT NULL DEFAULT '',
  address_fr TEXT NOT NULL DEFAULT '',
  postal_code TEXT NOT NULL DEFAULT '23014',
  daira_ar TEXT NOT NULL DEFAULT '',
  daira_fr TEXT NOT NULL DEFAULT '',
  wilaya_ar TEXT NOT NULL DEFAULT '',
  wilaya_fr TEXT NOT NULL DEFAULT '',
  phone TEXT NOT NULL DEFAULT '',
  email TEXT NOT NULL DEFAULT '',
  opening_hours_ar TEXT NOT NULL DEFAULT '',
  opening_hours_fr TEXT NOT NULL DEFAULT '',
  services_json TEXT NOT NULL DEFAULT '[]',
  hero_image_url TEXT NOT NULL DEFAULT '',
  latitude REAL,
  longitude REAL,
  version INTEGER NOT NULL DEFAULT 1,
  updated_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS mayors (
  id TEXT PRIMARY KEY,
  name_ar TEXT NOT NULL,
  name_fr TEXT NOT NULL,
  period_ar TEXT NOT NULL,
  period_fr TEXT NOT NULL,
  is_dec INTEGER NOT NULL DEFAULT 0,
  is_current INTEGER NOT NULL DEFAULT 0,
  photo_url TEXT NOT NULL DEFAULT '',
  bio_ar TEXT NOT NULL DEFAULT '',
  bio_fr TEXT NOT NULL DEFAULT '',
  sort_order INTEGER NOT NULL DEFAULT 0,
  version INTEGER NOT NULL DEFAULT 1,
  updated_at TEXT NOT NULL,
  deleted_at TEXT
);

CREATE TABLE IF NOT EXISTS archive_photos (
  id TEXT PRIMARY KEY,
  title_ar TEXT NOT NULL,
  title_fr TEXT NOT NULL,
  era_label TEXT NOT NULL DEFAULT '',
  year_label TEXT NOT NULL DEFAULT '',
  caption_ar TEXT NOT NULL DEFAULT '',
  caption_fr TEXT NOT NULL DEFAULT '',
  image_url TEXT NOT NULL,
  credit_note TEXT NOT NULL DEFAULT '',
  sort_order INTEGER NOT NULL DEFAULT 0,
  version INTEGER NOT NULL DEFAULT 1,
  created_at TEXT NOT NULL,
  updated_at TEXT NOT NULL,
  deleted_at TEXT
);

CREATE TABLE IF NOT EXISTS then_and_now (
  id TEXT PRIMARY KEY,
  title_ar TEXT NOT NULL,
  title_fr TEXT NOT NULL,
  description_ar TEXT NOT NULL DEFAULT '',
  description_fr TEXT NOT NULL DEFAULT '',
  old_year_label TEXT NOT NULL DEFAULT 'أمس',
  new_year_label TEXT NOT NULL DEFAULT 'اليوم',
  old_image_url TEXT NOT NULL,
  new_image_url TEXT NOT NULL,
  place_id TEXT,
  sort_order INTEGER NOT NULL DEFAULT 0,
  version INTEGER NOT NULL DEFAULT 1,
  created_at TEXT NOT NULL,
  updated_at TEXT NOT NULL,
  deleted_at TEXT
);

CREATE TABLE IF NOT EXISTS announcements (
  id TEXT PRIMARY KEY,
  title_ar TEXT NOT NULL,
  title_fr TEXT NOT NULL DEFAULT '',
  kind TEXT NOT NULL DEFAULT 'announcement' CHECK (kind IN ('announcement', 'auction', 'tender', 'invitation')),
  image_url TEXT NOT NULL DEFAULT '',
  images_json TEXT NOT NULL DEFAULT '[]',
  starts_at TEXT,
  ends_at TEXT,
  sort_order INTEGER NOT NULL DEFAULT 0,
  is_published INTEGER NOT NULL DEFAULT 1,
  version INTEGER NOT NULL DEFAULT 1,
  created_at TEXT NOT NULL,
  updated_at TEXT NOT NULL,
  deleted_at TEXT
);

CREATE INDEX IF NOT EXISTS idx_mayors_sort ON mayors(sort_order ASC);
CREATE INDEX IF NOT EXISTS idx_mayors_version ON mayors(version);
CREATE INDEX IF NOT EXISTS idx_archive_version ON archive_photos(version);
CREATE INDEX IF NOT EXISTS idx_then_now_version ON then_and_now(version);
CREATE INDEX IF NOT EXISTS idx_announcements_version ON announcements(version);
CREATE INDEX IF NOT EXISTS idx_announcements_sort ON announcements(sort_order DESC, created_at DESC);

CREATE TABLE IF NOT EXISTS directory_items (
  id TEXT PRIMARY KEY,
  name_ar TEXT NOT NULL,
  name_fr TEXT NOT NULL DEFAULT '',
  category TEXT NOT NULL DEFAULT 'admin' CHECK (category IN ('admin', 'health', 'education', 'religion', 'transport', 'commerce', 'tourism', 'other')),
  description_ar TEXT NOT NULL DEFAULT '',
  description_fr TEXT NOT NULL DEFAULT '',
  address_ar TEXT NOT NULL DEFAULT '',
  phone TEXT NOT NULL DEFAULT '',
  opening_hours_ar TEXT NOT NULL DEFAULT '',
  latitude REAL,
  longitude REAL,
  sort_order INTEGER NOT NULL DEFAULT 0,
  is_published INTEGER NOT NULL DEFAULT 1,
  version INTEGER NOT NULL DEFAULT 1,
  created_at TEXT NOT NULL,
  updated_at TEXT NOT NULL,
  deleted_at TEXT
);

CREATE INDEX IF NOT EXISTS idx_directory_version ON directory_items(version);
CREATE INDEX IF NOT EXISTS idx_directory_sort ON directory_items(sort_order ASC, id ASC);

CREATE TABLE IF NOT EXISTS onboarding_slides (
  id TEXT PRIMARY KEY,
  badge_ar TEXT NOT NULL DEFAULT '',
  badge_fr TEXT NOT NULL DEFAULT '',
  title_ar TEXT NOT NULL,
  title_fr TEXT NOT NULL DEFAULT '',
  body_ar TEXT NOT NULL DEFAULT '',
  body_fr TEXT NOT NULL DEFAULT '',
  image_url TEXT NOT NULL DEFAULT '',
  image_key TEXT NOT NULL DEFAULT 'chetaibi_hero_baie',
  accent_color TEXT NOT NULL DEFAULT 'azure' CHECK (accent_color IN ('azure', 'coral', 'emerald', 'gold')),
  sort_order INTEGER NOT NULL DEFAULT 1,
  is_published INTEGER NOT NULL DEFAULT 1,
  version INTEGER NOT NULL DEFAULT 1,
  created_at TEXT NOT NULL,
  updated_at TEXT NOT NULL,
  deleted_at TEXT
);

CREATE INDEX IF NOT EXISTS idx_onboarding_version ON onboarding_slides(version);
CREATE INDEX IF NOT EXISTS idx_onboarding_sort ON onboarding_slides(sort_order ASC, id ASC);
CREATE TABLE IF NOT EXISTS hero_mood_images (
  id TEXT PRIMARY KEY,
  mood TEXT NOT NULL CHECK (mood IN ('sunny', 'cloudy', 'rainy', 'windy')),
  image_url TEXT NOT NULL,
  caption_ar TEXT NOT NULL DEFAULT '',
  caption_fr TEXT NOT NULL DEFAULT '',
  sort_order INTEGER NOT NULL DEFAULT 0,
  is_published INTEGER NOT NULL DEFAULT 1,
  version INTEGER NOT NULL DEFAULT 1,
  created_at TEXT NOT NULL,
  updated_at TEXT NOT NULL,
  deleted_at TEXT
);

CREATE INDEX IF NOT EXISTS idx_hero_moods_mood ON hero_mood_images(mood, sort_order ASC);
CREATE INDEX IF NOT EXISTS idx_hero_moods_version ON hero_mood_images(version);
