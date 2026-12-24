const { z } = require('zod');

const safeUrlSchema = z.string().max(500).refine((val) => {
  if (!val) return true;
  if (val.startsWith('/uploads/') || val.startsWith('/assets/')) return true;
  try {
    const parsed = new URL(val);
    return parsed.protocol === 'https:' || parsed.protocol === 'http:';
  } catch {
    return false;
  }
}, 'Invalid URL protocol');

const placeSchema = z.object({
  category_id: z.string().min(2).max(64),
  slug: z.string().min(2).max(100).regex(/^[a-z0-9-]+$/),
  name_ar: z.string().min(2).max(150),
  name_fr: z.string().min(2).max(150),
  summary_ar: z.string().min(4).max(300),
  summary_fr: z.string().min(4).max(300),
  description_ar: z.string().min(10).max(4000),
  description_fr: z.string().min(10).max(4000),
  tips_ar: z.string().max(1000).optional().default(''),
  tips_fr: z.string().max(1000).optional().default(''),
  latitude: z.number().min(36.0).max(38.0).nullable().optional(),
  longitude: z.number().min(6.0).max(9.0).nullable().optional(),
  coordinates_verified: z.boolean().optional().default(false),
  access_difficulty: z.enum(['easy', 'moderate', 'rugged']),
  swimming_status: z.enum(['allowed', 'caution', 'prohibited', 'not_applicable']),
  verification_status: z.enum(['verified', 'pending_field_check', 'seasonal_update']),
  source_note: z.string().max(500).optional().default(''),
  phone: z.string().max(40).optional().default(''),
  opening_hours: z.string().max(200).optional().default(''),
  amenities: z.array(z.string().max(60)).max(20).optional().default([]),
  image_key: z.string().max(80).regex(/^[a-z0-9_]+$/).optional().default('chetaibi_hero_baie'),
  image_url: safeUrlSchema.optional().default(''),
  is_featured: z.boolean().optional().default(false),
  is_published: z.boolean().optional().default(true),
});

const itinerarySchema = z.object({
  title_ar: z.string().min(3).max(160),
  title_fr: z.string().min(3).max(160),
  summary_ar: z.string().min(5).max(500),
  summary_fr: z.string().min(5).max(500),
  distance_km: z.number().min(0.1).max(300),
  duration_minutes: z.number().int().min(10).max(2880),
  difficulty: z.enum(['easy', 'moderate', 'rugged']),
  image_key: z.string().max(80).regex(/^[a-z0-9_]+$/).optional().default('chetaibi_hero_baie'),
  is_published: z.boolean().optional().default(true),
  stops: z.array(z.object({
    place_id: z.string().min(2).max(64),
    stop_order: z.number().int().min(1).max(50),
    note_ar: z.string().max(300).optional().default(''),
    note_fr: z.string().max(300).optional().default(''),
  })).min(1).max(20),
});

const eventSchema = z.object({
  title_ar: z.string().min(3).max(160),
  title_fr: z.string().min(3).max(160),
  body_ar: z.string().min(5).max(2000),
  body_fr: z.string().min(5).max(2000),
  event_type: z.enum(['season', 'heritage', 'alert', 'festival']),
  starts_at: z.string().max(40).nullable().optional(),
  ends_at: z.string().max(40).nullable().optional(),
  is_published: z.boolean().optional().default(true),
});

const emergencySchema = z.object({
  label_ar: z.string().min(2).max(140),
  label_fr: z.string().min(2).max(140),
  number: z.string().min(2).max(30).regex(/^[0-9+\s-]+$/),
  category: z.enum(['civil_protection', 'police', 'gendarmerie', 'medical', 'maritime', 'municipality', 'child_protection']),
  description_ar: z.string().max(400).optional().default(''),
  description_fr: z.string().max(400).optional().default(''),
  priority: z.number().int().min(1).max(100).optional().default(10),
});

const reviewCreateSchema = z.object({
  place_id: z.string().min(2).max(64),
  author_name: z.string().trim().min(2).max(80),
  rating: z.number().int().min(1).max(5),
  comment: z.string().trim().min(4).max(1000),
  client_uuid: z.string().uuid().optional(),
});

const reportCreateSchema = z.object({
  report_type: z.enum(['suggestion', 'issue', 'correction', 'safety']),
  place_id: z.string().min(2).max(64).nullable().optional(),
  title: z.string().trim().min(3).max(140),
  details: z.string().trim().min(6).max(2000),
  reporter_contact: z.string().trim().max(120).optional().default(''),
  latitude: z.number().min(36.0).max(38.0).nullable().optional(),
  longitude: z.number().min(6.0).max(9.0).nullable().optional(),
  client_uuid: z.string().uuid().optional(),
});

const loginSchema = z.object({
  email: z.string().email().max(160),
  password: z.string().min(6).max(128),
});

const userCreateSchema = z.object({
  email: z.string().email().max(160),
  full_name: z.string().trim().min(2).max(100),
  password: z.string().min(10).max(128),
  role: z.enum(['super_admin', 'editor', 'moderator']),
});

const userUpdateSchema = z.object({
  full_name: z.string().trim().min(2).max(100).optional(),
  role: z.enum(['super_admin', 'editor', 'moderator']).optional(),
  is_active: z.boolean().optional(),
  password: z.string().min(10).max(128).optional(),
});

const moderationSchema = z.object({
  status: z.enum(['pending', 'approved', 'rejected']),
});

const reportStatusSchema = z.object({
  status: z.enum(['open', 'in_review', 'resolved', 'rejected']),
  admin_note: z.string().max(1000).optional().default(''),
});

module.exports = {
  placeSchema,
  itinerarySchema,
  eventSchema,
  emergencySchema,
  reviewCreateSchema,
  reportCreateSchema,
  loginSchema,
  userCreateSchema,
  userUpdateSchema,
  moderationSchema,
  reportStatusSchema,
};
