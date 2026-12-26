import { useEffect, useState, type FormEvent } from 'react';
import {
  apiRequest,
  resolveMediaUrl,
  uploadImage,
  uploadSingleFile,
  type ArchivePhoto,
  type HistoryEntry,
  type Mayor,
  type MunicipalityProfile,
  type Place,
  type ThenAndNowItem,
} from '../api/client';
import type { Lang } from '../i18n/translations';
import { Modal } from './Modal';
import { PlaceLocationPicker } from './AdminLeafletMap';

interface CommonProps {
  lang: Lang;
  canEdit: boolean;
  isSuper: boolean;
  onNotify: (msg: string, isErr?: boolean) => void;
}

const fallbackFr = (existing: string | undefined, arVal: string, minLen = 2) => {
  const clean = (existing || '').trim();
  if (clean.length >= minLen) return clean;
  return arVal.trim();
};

/* ================= معاينة تفاعلية: بين الأمس واليوم ================= */
export function BeforeAfterSlider({
  oldUrl,
  newUrl,
  oldLabel,
  newLabel,
}: {
  oldUrl: string;
  newUrl: string;
  oldLabel: string;
  newLabel: string;
}) {
  const [pos, setPos] = useState(50);
  return (
    <div style={{ position: 'relative', width: '100%', aspectRatio: '16 / 10', borderRadius: 14, overflow: 'hidden', background: '#0e2429', userSelect: 'none', direction: 'ltr' }}>
      <img src={resolveMediaUrl(newUrl)} alt={newLabel} style={{ position: 'absolute', inset: 0, width: '100%', height: '100%', objectFit: 'cover', display: 'block' }} />
      <div style={{ position: 'absolute', inset: 0, clipPath: `inset(0 ${100 - pos}% 0 0)` }}>
        <img src={resolveMediaUrl(oldUrl)} alt={oldLabel} style={{ position: 'absolute', inset: 0, width: '100%', height: '100%', objectFit: 'cover', filter: 'sepia(0.18) contrast(1.04)', display: 'block' }} />
      </div>
      <div style={{ position: 'absolute', top: 0, bottom: 0, left: `${pos}%`, width: 3, marginLeft: -1.5, background: '#ffffff', boxShadow: '0 0 10px rgba(0,0,0,0.45)', pointerEvents: 'none' }} />
      <div style={{ position: 'absolute', top: '50%', left: `${pos}%`, transform: 'translate(-50%, -50%)', width: 34, height: 34, borderRadius: '50%', background: 'rgba(12,94,110,0.92)', border: '2px solid #fff', color: '#fff', display: 'grid', placeItems: 'center', fontWeight: 700, fontSize: 13, pointerEvents: 'none', boxShadow: '0 4px 14px rgba(0,0,0,0.35)' }}>
        ↔
      </div>
      <span style={{ position: 'absolute', top: 10, left: 10, background: 'rgba(10,30,36,0.78)', color: '#fff', fontSize: 11, fontWeight: 700, padding: '3px 9px', borderRadius: 999, pointerEvents: 'none' }}>{oldLabel}</span>
      <span style={{ position: 'absolute', top: 10, right: 10, background: 'rgba(12,94,110,0.88)', color: '#fff', fontSize: 11, fontWeight: 700, padding: '3px 9px', borderRadius: 999, pointerEvents: 'none' }}>{newLabel}</span>
      <input
        type="range"
        min={5}
        max={95}
        value={pos}
        onChange={(e) => setPos(Number(e.target.value))}
        aria-label={`${oldLabel} / ${newLabel}`}
        style={{ position: 'absolute', inset: 0, width: '100%', height: '100%', opacity: 0, cursor: 'ew-resize', margin: 0 }}
      />
    </div>
  );
}

/* ================= 1. مقر البلدية ================= */
export function MunicipalityTab({
  lang,
  canEdit,
  profile,
  onReload,
  onNotify,
}: CommonProps & { profile: MunicipalityProfile | null; onReload: () => Promise<void> }) {
  const [saving, setSaving] = useState(false);
  const [uploading, setUploading] = useState(false);
  const [showMap, setShowMap] = useState(false);
  const [form, setForm] = useState({
    name_ar: profile?.name_ar || 'مقر بلدية شطايبي',
    founded_note_ar: profile?.founded_note_ar || '',
    description_ar: profile?.description_ar || '',
    address_ar: profile?.address_ar || '',
    postal_code: profile?.postal_code || '23014',
    daira_ar: profile?.daira_ar || 'شطايبي',
    wilaya_ar: profile?.wilaya_ar || 'عنابة',
    phone: profile?.phone || '',
    email: profile?.email || '',
    opening_hours_ar: profile?.opening_hours_ar || '',
    servicesText: (profile?.services || []).join('\n'),
    hero_image_url: profile?.hero_image_url || '',
    latitude: profile?.latitude != null ? String(profile.latitude) : '37.06504',
    longitude: profile?.longitude != null ? String(profile.longitude) : '7.37998',
  });

  useEffect(() => {
    if (!profile) return;
    setForm({
      name_ar: profile.name_ar || 'مقر بلدية شطايبي',
      founded_note_ar: profile.founded_note_ar || '',
      description_ar: profile.description_ar || '',
      address_ar: profile.address_ar || '',
      postal_code: profile.postal_code || '23014',
      daira_ar: profile.daira_ar || 'شطايبي',
      wilaya_ar: profile.wilaya_ar || 'عنابة',
      phone: profile.phone || '',
      email: profile.email || '',
      opening_hours_ar: profile.opening_hours_ar || '',
      servicesText: (profile.services || []).join('\n'),
      hero_image_url: profile.hero_image_url || '',
      latitude: profile.latitude != null ? String(profile.latitude) : '37.06504',
      longitude: profile.longitude != null ? String(profile.longitude) : '7.37998',
    });
  }, [profile]);

  const handleSave = async (e: FormEvent) => {
    e.preventDefault();
    setSaving(true);
    try {
      await apiRequest('/admin/municipality', {
        method: 'PUT',
        body: JSON.stringify({
          name_ar: form.name_ar,
          name_fr: fallbackFr(profile?.name_fr, form.name_ar, 2),
          founded_note_ar: form.founded_note_ar,
          founded_note_fr: profile?.founded_note_fr || form.founded_note_ar,
          description_ar: form.description_ar,
          description_fr: fallbackFr(profile?.description_fr, form.description_ar, 10),
          address_ar: form.address_ar,
          address_fr: profile?.address_fr || form.address_ar,
          postal_code: form.postal_code,
          daira_ar: form.daira_ar,
          daira_fr: profile?.daira_fr || form.daira_ar,
          wilaya_ar: form.wilaya_ar,
          wilaya_fr: profile?.wilaya_fr || form.wilaya_ar,
          phone: form.phone,
          email: form.email,
          opening_hours_ar: form.opening_hours_ar,
          opening_hours_fr: profile?.opening_hours_fr || form.opening_hours_ar,
          services: form.servicesText.split('\n').map((s) => s.trim()).filter(Boolean),
          hero_image_url: form.hero_image_url,
          latitude: form.latitude ? Number(form.latitude) : null,
          longitude: form.longitude ? Number(form.longitude) : null,
        }),
      });
      await onReload();
      onNotify('تم حفظ بيانات مقر البلدية بنجاح');
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'تعذر حفظ البيانات', true);
    } finally {
      setSaving(false);
    }
  };

  const handleHeroUpload = async (file: File) => {
    setUploading(true);
    try {
      const res = await uploadSingleFile('/admin/municipality/hero', file);
      setForm((f) => ({ ...f, hero_image_url: res.url }));
      await onReload();
      onNotify('تم رفع صورة مقر البلدية بنجاح');
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'تعذر رفع الصورة', true);
    } finally {
      setUploading(false);
    }
  };

  return (
    <div className="card">
      <div style={{ display: 'grid', gap: '1rem', gridTemplateColumns: 'repeat(auto-fit, minmax(min(100%, 240px), 1fr))', alignItems: 'center', marginBlockEnd: '1.25rem' }}>
        <div style={{ borderRadius: 14, overflow: 'hidden', background: '#0d2227', aspectRatio: '16 / 9' }}>
          {resolveMediaUrl(form.hero_image_url) ? (
            <img
              src={resolveMediaUrl(form.hero_image_url)}
              alt={form.name_ar}
              style={{ width: '100%', height: '100%', objectFit: 'cover', display: 'block' }}
            />
          ) : (
            <div style={{ width: '100%', height: '100%', display: 'grid', placeItems: 'center', color: 'rgba(255,255,255,0.75)', fontSize: 13 }}>بدون صورة</div>
          )}
        </div>
        <div style={{ display: 'grid', gap: '0.6rem' }}>
          <h2 style={{ margin: 0 }}>مقر بلدية شطايبي</h2>
          <p style={{ margin: 0, color: 'var(--ink-muted)', fontSize: '0.9rem' }}>
            جميع التفاصيل المحفوظة هنا تظهر مباشرةً في قسم البلدية داخل التطبيق.
          </p>
          {canEdit && (
            <label className="btn btn-primary btn-sm" style={{ width: 'fit-content', cursor: 'pointer' }}>
              {uploading ? 'جاري الرفع...' : 'تغيير صورة المقر'}
              <input
                type="file"
                accept="image/jpeg,image/png,image/webp,image/gif"
                hidden
                disabled={uploading}
                onChange={(e) => {
                  const f = e.target.files?.[0];
                  if (f) void handleHeroUpload(f);
                  e.target.value = '';
                }}
              />
            </label>
          )}
        </div>
      </div>

      <form onSubmit={handleSave} className="form-grid">
        <div className="form-field">
          <label>اسم المقر</label>
          <input value={form.name_ar} onChange={(e) => setForm({ ...form, name_ar: e.target.value })} required disabled={!canEdit} />
        </div>
        <div className="form-field">
          <label>ملاحظة التأسيس / التدشين</label>
          <input value={form.founded_note_ar} onChange={(e) => setForm({ ...form, founded_note_ar: e.target.value })} disabled={!canEdit} />
        </div>
        <div className="form-field full">
          <label>التعريف بمقر البلدية</label>
          <textarea rows={4} minLength={10} value={form.description_ar} onChange={(e) => setForm({ ...form, description_ar: e.target.value })} required disabled={!canEdit} />
        </div>
        <div className="form-field">
          <label>العنوان</label>
          <input value={form.address_ar} onChange={(e) => setForm({ ...form, address_ar: e.target.value })} disabled={!canEdit} />
        </div>
        <div className="form-field">
          <label>الرمز البريدي</label>
          <input className="ltr" value={form.postal_code} onChange={(e) => setForm({ ...form, postal_code: e.target.value })} disabled={!canEdit} />
        </div>
        <div className="form-field">
          <label>الهاتف الرسمي (اختياري)</label>
          <input className="ltr" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} disabled={!canEdit} />
        </div>
        <div className="form-field">
          <label>البريد الإلكتروني الرسمي</label>
          <input className="ltr" type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} disabled={!canEdit} />
        </div>
        <div className="form-field">
          <label>ساعات العمل</label>
          <input value={form.opening_hours_ar} onChange={(e) => setForm({ ...form, opening_hours_ar: e.target.value })} disabled={!canEdit} />
        </div>
        <div className="form-field">
          <label>رابط صورة المقر</label>
          <input className="ltr" value={form.hero_image_url} onChange={(e) => setForm({ ...form, hero_image_url: e.target.value })} disabled={!canEdit} />
        </div>
        <div className="form-field full">
          <label>المصالح والخدمات (مصلحة في كل سطر)</label>
          <textarea rows={4} value={form.servicesText} onChange={(e) => setForm({ ...form, servicesText: e.target.value })} disabled={!canEdit} />
        </div>
        <div className="form-field full">
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBlockEnd: '0.4rem' }}>
            <label>موقع مقر البلدية على الخريطة</label>
            <button type="button" className="btn btn-outline btn-sm" onClick={() => setShowMap((s) => !s)}>
              {showMap ? 'إخفاء الخريطة' : 'تحديد من الخريطة'}
            </button>
          </div>
          {showMap && (
            <PlaceLocationPicker
              lang={lang}
              latitude={form.latitude ? Number(form.latitude) : null}
              longitude={form.longitude ? Number(form.longitude) : null}
              onChange={(lat, lng) => setForm((f) => ({ ...f, latitude: lat.toFixed(5), longitude: lng.toFixed(5) }))}
            />
          )}
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '0.6rem', marginBlockStart: '0.5rem' }}>
            <input className="ltr" placeholder="خط العرض" value={form.latitude} onChange={(e) => setForm({ ...form, latitude: e.target.value })} disabled={!canEdit} />
            <input className="ltr" placeholder="خط الطول" value={form.longitude} onChange={(e) => setForm({ ...form, longitude: e.target.value })} disabled={!canEdit} />
          </div>
        </div>
        {canEdit && (
          <div className="form-footer form-field full">
            <button type="submit" className="btn btn-primary" disabled={saving}>
              {saving ? 'جاري الحفظ...' : 'حفظ بيانات البلدية'}
            </button>
          </div>
        )}
      </form>
    </div>
  );
}

/* ================= 2. رؤساء المجلس الشعبي البلدي (من الأحدث إلى الأقدم) ================= */
export function MayorsTab({
  canEdit,
  isSuper,
  mayors,
  onReload,
  onNotify,
}: CommonProps & { mayors: Mayor[]; onReload: () => Promise<void> }) {
  const [editing, setEditing] = useState<Mayor | 'new' | null>(null);
  const [uploadingId, setUploadingId] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);
  const [form, setForm] = useState({
    name_ar: '',
    period_ar: '',
    is_dec: false,
    is_current: false,
    photo_url: '',
    bio_ar: '',
    sort_order: '1',
  });

  // Sort strictly newest -> oldest with current mayor always pinned at the very top
  const sortedMayors = [...mayors].sort((a, b) => {
    if (a.is_current !== b.is_current) return a.is_current ? -1 : 1;
    return (b.sort_order ?? 0) - (a.sort_order ?? 0);
  });

  const openNew = () => {
    const maxOrder = mayors.reduce((acc, m) => Math.max(acc, m.sort_order || 0), 0);
    setForm({
      name_ar: '',
      period_ar: '',
      is_dec: false,
      is_current: false,
      photo_url: '',
      bio_ar: '',
      sort_order: String(maxOrder + 1),
    });
    setEditing('new');
  };

  const openEdit = (m: Mayor) => {
    setForm({
      name_ar: m.name_ar,
      period_ar: m.period_ar,
      is_dec: m.is_dec,
      is_current: m.is_current,
      photo_url: m.photo_url,
      bio_ar: m.bio_ar || '',
      sort_order: String(m.sort_order),
    });
    setEditing(m);
  };

  const save = async (e: FormEvent) => {
    e.preventDefault();
    if (saving) return;
    setSaving(true);
    try {
      const existing = editing && editing !== 'new' ? editing : null;
      const body = {
        name_ar: form.name_ar,
        name_fr: fallbackFr(existing?.name_fr, form.name_ar, 2),
        period_ar: form.period_ar,
        period_fr: fallbackFr(existing?.period_fr, form.period_ar, 2),
        is_dec: form.is_dec,
        is_current: form.is_current,
        photo_url: form.photo_url,
        bio_ar: form.bio_ar,
        bio_fr: existing?.bio_fr || form.bio_ar,
        sort_order: Number(form.sort_order) || 0,
      };
      if (editing === 'new') {
        await apiRequest('/admin/mayors', { method: 'POST', body: JSON.stringify(body) });
      } else if (editing) {
        await apiRequest(`/admin/mayors/${editing.id}`, { method: 'PUT', body: JSON.stringify(body) });
      }
      setEditing(null);
      await onReload();
      onNotify('تم حفظ بيانات رئيس البلدية');
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'تعذر الحفظ', true);
    } finally {
      setSaving(false);
    }
  };

  const uploadPhoto = async (id: string, file: File) => {
    setUploadingId(id);
    try {
      await uploadSingleFile(`/admin/mayors/${id}/photo`, file);
      await onReload();
      onNotify('تم تحديث الصورة بنجاح');
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'تعذر رفع الصورة', true);
    } finally {
      setUploadingId(null);
    }
  };

  const del = async (id: string) => {
    if (!confirm('هل تريد حذف هذا السجل؟')) return;
    try {
      await apiRequest(`/admin/mayors/${id}`, { method: 'DELETE' });
      await onReload();
      onNotify('تم الحذف');
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'تعذر الحذف', true);
    }
  };

  return (
    <div>
      <div className="toolbar" style={{ marginBlockEnd: '1rem' }}>
        <p style={{ margin: 0, color: 'var(--ink-muted)' }}>
          قائمة رؤساء المجلس الشعبي البلدي من الأحدث إلى الأقدم ({sortedMayors.length})
        </p>
        {canEdit && (
          <button type="button" className="btn btn-primary" onClick={openNew}>
            + إضافة رئيس بلدية
          </button>
        )}
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(min(100%, 240px), 1fr))', gap: '1rem' }}>
        {sortedMayors.map((m) => (
          <div
            key={m.id}
            className={m.is_current ? 'mayor-card-current' : 'card'}
            style={m.is_current ? undefined : { padding: '1rem', display: 'grid', gap: '0.7rem' }}
          >
            <div style={{ display: 'flex', gap: '0.95rem', alignItems: 'center', flexWrap: 'wrap' }}>
              <img
                src={m.photo_url ? resolveMediaUrl(m.photo_url) : undefined}
                alt={m.name_ar}
                style={{
                  width: m.is_current ? 84 : 64,
                  height: m.is_current ? 84 : 64,
                  borderRadius: '50%',
                  objectFit: 'cover',
                  border: m.is_current ? '3px solid #e6b566' : '2px solid var(--border)',
                  boxShadow: m.is_current ? '0 0 0 4px rgba(230, 181, 102, 0.25)' : 'none',
                  flexShrink: 0,
                }}
              />
              <div style={{ minWidth: 0, flex: 1 }}>
                <div style={{ display: 'flex', gap: '0.4rem', flexWrap: 'wrap', marginBlockEnd: '0.28rem' }}>
                  {m.is_current && <span className="badge badge-gold">رئيس المجلس الحالي</span>}
                  <span className={`badge ${m.is_current ? 'badge-teal' : 'badge-teal'}`} style={m.is_current ? { background: 'rgba(255,255,255,0.18)', color: '#fff' } : undefined}>
                    #{m.sort_order}
                  </span>
                  {m.is_dec && <span className="badge badge-caution">مندوبية تنفيذية</span>}
                </div>
                <div className={m.is_current ? 'mayor-name' : ''} style={m.is_current ? undefined : { fontWeight: 700, fontSize: '0.98rem' }}>
                  {m.name_ar}
                </div>
                <div className={`ltr ${m.is_current ? 'mayor-period' : ''}`} style={m.is_current ? undefined : { fontSize: '0.84rem', color: 'var(--teal-deep)', fontWeight: 600 }}>
                  {m.period_ar}
                </div>
                {m.bio_ar && (
                  <p className={m.is_current ? 'mayor-bio' : ''} style={m.is_current ? undefined : { margin: '0.25rem 0 0', fontSize: '0.82rem', color: 'var(--ink-muted)' }}>
                    {m.bio_ar}
                  </p>
                )}
              </div>
            </div>
            {canEdit && (
              <div style={{ display: 'flex', gap: '0.45rem', flexWrap: 'wrap' }}>
                <label className="btn btn-outline btn-sm" style={{ cursor: 'pointer' }}>
                  {uploadingId === m.id ? 'جاري الرفع...' : 'تغيير الصورة'}
                  <input type="file" accept="image/jpeg,image/png,image/webp,image/gif" hidden onChange={(e) => { const f = e.target.files?.[0]; if (f) void uploadPhoto(m.id, f); e.target.value = ''; }} />
                </label>
                <button type="button" className="btn btn-outline btn-sm" onClick={() => openEdit(m)}>تعديل</button>
                {isSuper && <button type="button" className="btn btn-danger btn-sm" onClick={() => void del(m.id)}>حذف</button>}
              </div>
            )}
          </div>
        ))}
      </div>

      <Modal open={Boolean(editing)} onClose={() => setEditing(null)} title={editing === 'new' ? 'إضافة رئيس بلدية' : 'تعديل بيانات رئيس البلدية'}>
        <form onSubmit={save} className="form-grid">
          <div className="form-field"><label>الاسم الكامل</label><input value={form.name_ar} onChange={(e) => setForm({ ...form, name_ar: e.target.value })} required /></div>
          <div className="form-field"><label>الفترة الزمنية</label><input value={form.period_ar} onChange={(e) => setForm({ ...form, period_ar: e.target.value })} placeholder="2021 - الآن" required /></div>
          <div className="form-field"><label>رقم الترتيب (الأكبر يظهر أولاً)</label><input type="number" value={form.sort_order} onChange={(e) => setForm({ ...form, sort_order: e.target.value })} /></div>
          <div className="form-field">
            <label>صورة الرئيس (رابط أو رفع)</label>
            <input className="ltr" value={form.photo_url} onChange={(e) => setForm({ ...form, photo_url: e.target.value })} />
            <label className="btn btn-outline btn-sm" style={{ width: 'fit-content', marginBlockStart: '0.35rem', cursor: 'pointer' }}>
              رفع صورة جديدة
              <input type="file" accept="image/jpeg,image/png,image/webp,image/gif" hidden onChange={async (e) => {
                const f = e.target.files?.[0];
                if (!f) return;
                try { const u = await uploadImage(f); setForm((prev) => ({ ...prev, photo_url: u.url })); onNotify('تم رفع الصورة بنجاح'); } catch (err) { onNotify(err instanceof Error ? err.message : 'تعذر الرفع', true); }
                e.target.value = '';
              }} />
            </label>
          </div>
          <div className="checkbox-row">
            <label><input type="checkbox" checked={form.is_current} onChange={(e) => setForm({ ...form, is_current: e.target.checked })} /> الرئيس الحالي</label>
            <label><input type="checkbox" checked={form.is_dec} onChange={(e) => setForm({ ...form, is_dec: e.target.checked })} /> مندوبية تنفيذية بلدية</label>
          </div>
          <div className="form-field full"><label>نبذة / إنجازات (اختياري)</label><textarea rows={2} value={form.bio_ar} onChange={(e) => setForm({ ...form, bio_ar: e.target.value })} /></div>
          <div className="form-footer form-field full">
            <button type="button" className="btn btn-outline" onClick={() => setEditing(null)}>إلغاء</button>
            <button type="submit" className="btn btn-primary" disabled={saving}>{saving ? 'جاري الحفظ...' : 'حفظ'}</button>
          </div>
        </form>
      </Modal>
    </div>
  );
}

/* ================= 3. التاريخ والأرشيف ================= */
export function HistoryArchiveTab({
  canEdit,
  isSuper,
  history,
  archivePhotos,
  onReload,
  onNotify,
}: CommonProps & { history: HistoryEntry[]; archivePhotos: ArchivePhoto[]; onReload: () => Promise<void> }) {
  const [sub, setSub] = useState<'timeline' | 'archive'>('timeline');
  const [editHist, setEditHist] = useState<HistoryEntry | 'new' | null>(null);
  const [histForm, setHistForm] = useState({ era_label_ar: '', year_range: '', title_ar: '', body_ar: '', sort_order: '1', source_note: '', image_url: '' });
  const [editArc, setEditArc] = useState<ArchivePhoto | 'new' | null>(null);
  const [arcForm, setArcForm] = useState({ title_ar: '', era_label: '', year_label: '', caption_ar: '', image_url: '', credit_note: '', sort_order: '1' });
  const [savingHist, setSavingHist] = useState(false);
  const [savingArc, setSavingArc] = useState(false);

  const saveHist = async (e: FormEvent) => {
    e.preventDefault();
    if (savingHist) return;
    setSavingHist(true);
    try {
      const existing = editHist && editHist !== 'new' ? editHist : null;
      const body = {
        era_label_ar: histForm.era_label_ar,
        era_label_fr: fallbackFr(existing?.era_label_fr, histForm.era_label_ar, 2),
        year_range: histForm.year_range,
        title_ar: histForm.title_ar,
        title_fr: fallbackFr(existing?.title_fr, histForm.title_ar, 2),
        body_ar: histForm.body_ar,
        body_fr: fallbackFr(existing?.body_fr, histForm.body_ar, 5),
        sort_order: Number(histForm.sort_order) || 0,
        source_note: histForm.source_note,
        image_url: histForm.image_url,
      };
      if (editHist === 'new') await apiRequest('/admin/history', { method: 'POST', body: JSON.stringify(body) });
      else if (editHist) await apiRequest(`/admin/history/${editHist.id}`, { method: 'PUT', body: JSON.stringify(body) });
      setEditHist(null);
      await onReload();
      onNotify('تم حفظ المرحلة التاريخية');
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'تعذر الحفظ', true);
    } finally {
      setSavingHist(false);
    }
  };

  const saveArc = async (e: FormEvent) => {
    e.preventDefault();
    if (savingArc) return;
    setSavingArc(true);
    try {
      const existing = editArc && editArc !== 'new' ? editArc : null;
      const body = {
        title_ar: arcForm.title_ar,
        title_fr: fallbackFr(existing?.title_fr, arcForm.title_ar, 2),
        era_label: arcForm.era_label,
        year_label: arcForm.year_label,
        caption_ar: arcForm.caption_ar,
        caption_fr: existing?.caption_fr || arcForm.caption_ar,
        image_url: arcForm.image_url,
        credit_note: arcForm.credit_note,
        sort_order: Number(arcForm.sort_order) || 0,
      };
      if (editArc === 'new') await apiRequest('/admin/archive-photos', { method: 'POST', body: JSON.stringify(body) });
      else if (editArc) await apiRequest(`/admin/archive-photos/${editArc.id}`, { method: 'PUT', body: JSON.stringify(body) });
      setEditArc(null);
      await onReload();
      onNotify('تم حفظ الصورة القديمة');
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'تعذر الحفظ', true);
    } finally {
      setSavingArc(false);
    }
  };

  return (
    <div style={{ display: 'grid', gap: '1rem' }}>
      <div style={{ display: 'flex', gap: '0.5rem', flexWrap: 'wrap', justifyContent: 'space-between', alignItems: 'center' }}>
        <div style={{ display: 'flex', gap: '0.5rem' }}>
          <button type="button" className={`btn ${sub === 'timeline' ? 'btn-primary' : 'btn-outline'}`} onClick={() => setSub('timeline')}>
            الخط الزمني للتاريخ ({history.length})
          </button>
          <button type="button" className={`btn ${sub === 'archive' ? 'btn-primary' : 'btn-outline'}`} onClick={() => setSub('archive')}>
            الصور القديمة ({archivePhotos.length})
          </button>
        </div>
        {canEdit && (
          <button
            type="button"
            className="btn btn-primary"
            onClick={() => {
              if (sub === 'timeline') {
                setHistForm({ era_label_ar: '', year_range: '', title_ar: '', body_ar: '', sort_order: String(history.length + 1), source_note: '', image_url: '' });
                setEditHist('new');
              } else {
                setArcForm({ title_ar: '', era_label: 'أرشيف شطايبي', year_label: '', caption_ar: '', image_url: '', credit_note: '', sort_order: String(archivePhotos.length + 1) });
                setEditArc('new');
              }
            }}
          >
            {sub === 'timeline' ? '+ إضافة حقبة تاريخية' : '+ نشر صورة قديمة'}
          </button>
        )}
      </div>

      {sub === 'timeline' ? (
        <div style={{ display: 'grid', gap: '0.85rem' }}>
          {history.map((h) => (
            <div key={h.id} className="card" style={{ display: 'grid', gap: '0.6rem', gridTemplateColumns: h.image_url ? '140px 1fr' : '1fr', alignItems: 'center' }}>
              {h.image_url && (
                <img src={resolveMediaUrl(h.image_url)} alt={h.title_ar} style={{ width: '100%', height: 100, objectFit: 'cover', borderRadius: 10 }} />
              )}
              <div style={{ display: 'grid', gap: '0.35rem' }}>
                <div style={{ display: 'flex', gap: '0.4rem', flexWrap: 'wrap', alignItems: 'center' }}>
                  <span className="badge badge-teal">{h.year_range}</span>
                  <span className="badge badge-pine">{h.era_label_ar}</span>
                  <strong style={{ marginInlineStart: '0.25rem' }}>{h.title_ar}</strong>
                </div>
                <p style={{ margin: 0, color: 'var(--ink-muted)', fontSize: '0.9rem' }}>{h.body_ar}</p>
                {canEdit && (
                  <div style={{ display: 'flex', gap: '0.4rem', flexWrap: 'wrap', marginBlockStart: '0.3rem' }}>
                    <label className="btn btn-outline btn-sm" style={{ cursor: 'pointer' }}>
                      رفع صورة
                      <input type="file" accept="image/jpeg,image/png,image/webp,image/gif" hidden onChange={async (e) => {
                        const f = e.target.files?.[0];
                        if (!f) return;
                        try { await uploadSingleFile(`/admin/history/${h.id}/image`, f); await onReload(); onNotify('تم رفع الصورة'); } catch (err) { onNotify(err instanceof Error ? err.message : 'تعذر الرفع', true); }
                        e.target.value = '';
                      }} />
                    </label>
                    <button type="button" className="btn btn-outline btn-sm" onClick={() => {
                      setHistForm({ era_label_ar: h.era_label_ar, year_range: h.year_range, title_ar: h.title_ar, body_ar: h.body_ar, sort_order: String(h.sort_order), source_note: h.source_note || '', image_url: h.image_url || '' });
                      setEditHist(h);
                    }}>تعديل</button>
                    {isSuper && <button type="button" className="btn btn-danger btn-sm" onClick={async () => {
                      if (!confirm('هل تريد حذف هذه الحقبة؟')) return;
                      try { await apiRequest(`/admin/history/${h.id}`, { method: 'DELETE' }); await onReload(); onNotify('تم الحذف'); } catch (err) { onNotify(err instanceof Error ? err.message : 'تعذر الحذف', true); }
                    }}>حذف</button>}
                  </div>
                )}
              </div>
            </div>
          ))}
        </div>
      ) : (
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(min(100%, 220px), 1fr))', gap: '1rem' }}>
          {archivePhotos.map((a) => (
            <div key={a.id} className="card" style={{ padding: '0.85rem', display: 'grid', gap: '0.6rem' }}>
              <img src={resolveMediaUrl(a.image_url)} alt={a.title_ar} style={{ width: '100%', height: 140, objectFit: 'cover', borderRadius: 10, filter: 'sepia(0.16)' }} />
              <div>
                <div style={{ display: 'flex', gap: '0.35rem', flexWrap: 'wrap', marginBlockEnd: '0.2rem' }}>
                  {a.year_label && <span className="badge badge-teal">{a.year_label}</span>}
                  {a.era_label && <span className="badge badge-caution">{a.era_label}</span>}
                </div>
                <strong>{a.title_ar}</strong>
                <p style={{ margin: '0.25rem 0 0', fontSize: '0.84rem', color: 'var(--ink-muted)' }}>{a.caption_ar}</p>
              </div>
              {canEdit && (
                <div style={{ display: 'flex', gap: '0.4rem', flexWrap: 'wrap' }}>
                  <button type="button" className="btn btn-outline btn-sm" onClick={() => {
                    setArcForm({ title_ar: a.title_ar, era_label: a.era_label, year_label: a.year_label, caption_ar: a.caption_ar, image_url: a.image_url, credit_note: a.credit_note, sort_order: String(a.sort_order) });
                    setEditArc(a);
                  }}>تعديل</button>
                  <button type="button" className="btn btn-danger btn-sm" onClick={async () => {
                    if (!confirm('هل تريد حذف هذه الصورة؟')) return;
                    try { await apiRequest(`/admin/archive-photos/${a.id}`, { method: 'DELETE' }); await onReload(); onNotify('تم الحذف'); } catch (err) { onNotify(err instanceof Error ? err.message : 'تعذر الحذف', true); }
                  }}>حذف</button>
                </div>
              )}
            </div>
          ))}
        </div>
      )}

      <Modal open={Boolean(editHist)} onClose={() => setEditHist(null)} title={editHist === 'new' ? 'إضافة حقبة تاريخية' : 'تعديل الحقبة'}>
        <form onSubmit={saveHist} className="form-grid">
          <div className="form-field"><label>اسم الحقبة</label><input value={histForm.era_label_ar} onChange={(e) => setHistForm({ ...histForm, era_label_ar: e.target.value })} required /></div>
          <div className="form-field"><label>الفترة الزمنية (مثال: 1869–1962)</label><input value={histForm.year_range} onChange={(e) => setHistForm({ ...histForm, year_range: e.target.value })} required /></div>
          <div className="form-field"><label>العنوان</label><input value={histForm.title_ar} onChange={(e) => setHistForm({ ...histForm, title_ar: e.target.value })} required /></div>
          <div className="form-field"><label>الترتيب</label><input type="number" value={histForm.sort_order} onChange={(e) => setHistForm({ ...histForm, sort_order: e.target.value })} /></div>
          <div className="form-field full"><label>النص التاريخي</label><textarea rows={4} minLength={5} value={histForm.body_ar} onChange={(e) => setHistForm({ ...histForm, body_ar: e.target.value })} required /></div>
          <div className="form-field full">
            <label>صورة مرفقة للحقبة (اختياري)</label>
            <input className="ltr" value={histForm.image_url} onChange={(e) => setHistForm({ ...histForm, image_url: e.target.value })} />
            <label className="btn btn-outline btn-sm" style={{ width: 'fit-content', marginBlockStart: '0.35rem', cursor: 'pointer' }}>
              رفع صورة
              <input type="file" accept="image/jpeg,image/png,image/webp,image/gif" hidden onChange={async (e) => {
                const f = e.target.files?.[0]; if (!f) return;
                try { const u = await uploadImage(f); setHistForm((p) => ({ ...p, image_url: u.url })); onNotify('تم رفع الصورة'); } catch (err) { onNotify(err instanceof Error ? err.message : 'تعذر الرفع', true); }
                e.target.value = '';
              }} />
            </label>
          </div>
          <div className="form-footer form-field full">
            <button type="button" className="btn btn-outline" onClick={() => setEditHist(null)}>إلغاء</button>
            <button type="submit" className="btn btn-primary" disabled={savingHist}>{savingHist ? 'جاري الحفظ...' : 'حفظ'}</button>
          </div>
        </form>
      </Modal>

      <Modal open={Boolean(editArc)} onClose={() => setEditArc(null)} title={editArc === 'new' ? 'نشر صورة قديمة للأرشيف' : 'تعديل صورة الأرشيف'}>
        <form onSubmit={saveArc} className="form-grid">
          <div className="form-field"><label>العنوان</label><input value={arcForm.title_ar} onChange={(e) => setArcForm({ ...arcForm, title_ar: e.target.value })} required /></div>
          <div className="form-field"><label>السنة / الفترة</label><input value={arcForm.year_label} onChange={(e) => setArcForm({ ...arcForm, year_label: e.target.value })} placeholder="1930" /></div>
          <div className="form-field"><label>التصنيف / الحقبة</label><input value={arcForm.era_label} onChange={(e) => setArcForm({ ...arcForm, era_label: e.target.value })} /></div>
          <div className="form-field"><label>الترتيب</label><input type="number" value={arcForm.sort_order} onChange={(e) => setArcForm({ ...arcForm, sort_order: e.target.value })} /></div>
          <div className="form-field full">
            <label>الصورة القديمة (مطلوبة)</label>
            {arcForm.image_url && <img src={resolveMediaUrl(arcForm.image_url)} alt="" style={{ width: 200, borderRadius: 10, marginBlockEnd: '0.4rem' }} />}
            <input className="ltr" value={arcForm.image_url} onChange={(e) => setArcForm({ ...arcForm, image_url: e.target.value })} required />
            <label className="btn btn-primary btn-sm" style={{ width: 'fit-content', marginBlockStart: '0.35rem', cursor: 'pointer' }}>
              رفع صورة من جهازك
              <input type="file" accept="image/jpeg,image/png,image/webp,image/gif" hidden onChange={async (e) => {
                const f = e.target.files?.[0]; if (!f) return;
                try { const u = await uploadImage(f); setArcForm((p) => ({ ...p, image_url: u.url })); onNotify('تم رفع الصورة'); } catch (err) { onNotify(err instanceof Error ? err.message : 'تعذر الرفع', true); }
                e.target.value = '';
              }} />
            </label>
          </div>
          <div className="form-field full"><label>وصف الصورة</label><textarea rows={2} value={arcForm.caption_ar} onChange={(e) => setArcForm({ ...arcForm, caption_ar: e.target.value })} /></div>
          <div className="form-field full"><label>المصدر / الحقوق</label><input value={arcForm.credit_note} onChange={(e) => setArcForm({ ...arcForm, credit_note: e.target.value })} /></div>
          <div className="form-footer form-field full">
            <button type="button" className="btn btn-outline" onClick={() => setEditArc(null)}>إلغاء</button>
            <button type="submit" className="btn btn-primary" disabled={savingArc}>{savingArc ? 'جاري الحفظ...' : 'حفظ الصورة'}</button>
          </div>
        </form>
      </Modal>
    </div>
  );
}

/* ================= 4. بين الأمس واليوم ================= */
export function ThenAndNowTab({
  canEdit,
  items,
  places,
  onReload,
  onNotify,
}: CommonProps & { items: ThenAndNowItem[]; places: Place[]; onReload: () => Promise<void> }) {
  const [editing, setEditing] = useState<ThenAndNowItem | 'new' | null>(null);
  const [saving, setSaving] = useState(false);
  const [form, setForm] = useState({
    title_ar: '',
    description_ar: '',
    old_year_label: 'أمس',
    new_year_label: 'اليوم',
    old_image_url: '',
    new_image_url: '',
    place_id: '',
    sort_order: '1',
  });

  const openNew = () => {
    setForm({
      title_ar: '',
      description_ar: '',
      old_year_label: 'أمس',
      new_year_label: 'اليوم',
      old_image_url: '',
      new_image_url: '',
      place_id: '',
      sort_order: String(items.length + 1),
    });
    setEditing('new');
  };

  const openEdit = (item: ThenAndNowItem) => {
    setForm({
      title_ar: item.title_ar,
      description_ar: item.description_ar,
      old_year_label: item.old_year_label,
      new_year_label: item.new_year_label,
      old_image_url: item.old_image_url,
      new_image_url: item.new_image_url,
      place_id: item.place_id || '',
      sort_order: String(item.sort_order),
    });
    setEditing(item);
  };

  const save = async (e: FormEvent) => {
    e.preventDefault();
    if (saving) return;
    setSaving(true);
    try {
      const existing = editing && editing !== 'new' ? editing : null;
      const body = {
        title_ar: form.title_ar,
        title_fr: fallbackFr(existing?.title_fr, form.title_ar, 2),
        description_ar: form.description_ar,
        description_fr: existing?.description_fr || form.description_ar,
        old_year_label: form.old_year_label,
        new_year_label: form.new_year_label,
        old_image_url: form.old_image_url,
        new_image_url: form.new_image_url,
        place_id: form.place_id || null,
        sort_order: Number(form.sort_order) || 0,
      };
      if (editing === 'new') await apiRequest('/admin/then-and-now', { method: 'POST', body: JSON.stringify(body) });
      else if (editing) await apiRequest(`/admin/then-and-now/${editing.id}`, { method: 'PUT', body: JSON.stringify(body) });
      setEditing(null);
      await onReload();
      onNotify('تم حفظ المقارنة بنجاح');
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'تعذر الحفظ', true);
    } finally {
      setSaving(false);
    }
  };

  return (
    <div style={{ display: 'grid', gap: '1rem' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '0.6rem' }}>
        <p style={{ margin: 0, color: 'var(--ink-muted)' }}>
          اسحب المؤشر على أي بطاقة لتجربة المقارنة بين الصورتين القديمة والحديثة.
        </p>
        {canEdit && (
          <button type="button" className="btn btn-primary" onClick={openNew}>
            + إضافة مقارنة (الأمس واليوم)
          </button>
        )}
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(min(100%, 260px), 1fr))', gap: '1.1rem' }}>
        {items.map((item) => (
          <div key={item.id} className="card" style={{ padding: '1rem', display: 'grid', gap: '0.75rem' }}>
            <BeforeAfterSlider
              oldUrl={item.old_image_url}
              newUrl={item.new_image_url}
              oldLabel={item.old_year_label}
              newLabel={item.new_year_label}
            />
            <div>
              <strong style={{ fontSize: '1rem' }}>{item.title_ar}</strong>
              <p style={{ margin: '0.25rem 0 0', fontSize: '0.86rem', color: 'var(--ink-muted)' }}>{item.description_ar}</p>
            </div>
            {canEdit && (
              <div style={{ display: 'flex', gap: '0.4rem', flexWrap: 'wrap' }}>
                <label className="btn btn-outline btn-sm" style={{ cursor: 'pointer' }}>
                  تغيير القديمة
                  <input type="file" accept="image/jpeg,image/png,image/webp,image/gif" hidden onChange={async (e) => {
                    const f = e.target.files?.[0]; if (!f) return;
                    try { await uploadSingleFile(`/admin/then-and-now/${item.id}/image/old`, f); await onReload(); onNotify('تم تحديث الصورة القديمة'); } catch (err) { onNotify(err instanceof Error ? err.message : 'تعذر التحديث', true); }
                    e.target.value = '';
                  }} />
                </label>
                <label className="btn btn-outline btn-sm" style={{ cursor: 'pointer' }}>
                  تغيير الحديثة
                  <input type="file" accept="image/jpeg,image/png,image/webp,image/gif" hidden onChange={async (e) => {
                    const f = e.target.files?.[0]; if (!f) return;
                    try { await uploadSingleFile(`/admin/then-and-now/${item.id}/image/new`, f); await onReload(); onNotify('تم تحديث الصورة الحديثة'); } catch (err) { onNotify(err instanceof Error ? err.message : 'تعذر التحديث', true); }
                    e.target.value = '';
                  }} />
                </label>
                <button type="button" className="btn btn-outline btn-sm" onClick={() => openEdit(item)}>تعديل</button>
                <button type="button" className="btn btn-danger btn-sm" onClick={async () => {
                  if (!confirm('هل تريد حذف هذه المقارنة؟')) return;
                  try { await apiRequest(`/admin/then-and-now/${item.id}`, { method: 'DELETE' }); await onReload(); onNotify('تم الحذف'); } catch (err) { onNotify(err instanceof Error ? err.message : 'تعذر الحذف', true); }
                }}>حذف</button>
              </div>
            )}
          </div>
        ))}
      </div>

      <Modal open={Boolean(editing)} onClose={() => setEditing(null)} title={editing === 'new' ? 'إضافة مقارنة بين الأمس واليوم' : 'تعديل المقارنة'}>
        <form onSubmit={save} className="form-grid">
          {form.old_image_url && form.new_image_url && (
            <div className="form-field full">
              <BeforeAfterSlider oldUrl={form.old_image_url} newUrl={form.new_image_url} oldLabel={form.old_year_label || 'أمس'} newLabel={form.new_year_label || 'اليوم'} />
            </div>
          )}
          <div className="form-field full"><label>عنوان المقارنة</label><input value={form.title_ar} onChange={(e) => setForm({ ...form, title_ar: e.target.value })} required /></div>
          <div className="form-field"><label>وسم الصورة القديمة (مثال: 1930 أو أمس)</label><input value={form.old_year_label} onChange={(e) => setForm({ ...form, old_year_label: e.target.value })} /></div>
          <div className="form-field"><label>وسم الصورة الحديثة (مثال: 2026 أو اليوم)</label><input value={form.new_year_label} onChange={(e) => setForm({ ...form, new_year_label: e.target.value })} /></div>
          <div className="form-field">
            <label>رابط/رفع الصورة القديمة</label>
            <input className="ltr" value={form.old_image_url} onChange={(e) => setForm({ ...form, old_image_url: e.target.value })} required />
            <label className="btn btn-outline btn-sm" style={{ width: 'fit-content', marginBlockStart: '0.35rem', cursor: 'pointer' }}>
              رفع الصورة القديمة
              <input type="file" accept="image/jpeg,image/png,image/webp,image/gif" hidden onChange={async (e) => {
                const f = e.target.files?.[0]; if (!f) return;
                try { const u = await uploadImage(f); setForm((p) => ({ ...p, old_image_url: u.url })); onNotify('تم رفع الصورة القديمة'); } catch (err) { onNotify(err instanceof Error ? err.message : 'تعذر الرفع', true); }
                e.target.value = '';
              }} />
            </label>
          </div>
          <div className="form-field">
            <label>رابط/رفع الصورة الحديثة</label>
            <input className="ltr" value={form.new_image_url} onChange={(e) => setForm({ ...form, new_image_url: e.target.value })} required />
            <label className="btn btn-outline btn-sm" style={{ width: 'fit-content', marginBlockStart: '0.35rem', cursor: 'pointer' }}>
              رفع الصورة الحديثة
              <input type="file" accept="image/jpeg,image/png,image/webp,image/gif" hidden onChange={async (e) => {
                const f = e.target.files?.[0]; if (!f) return;
                try { const u = await uploadImage(f); setForm((p) => ({ ...p, new_image_url: u.url })); onNotify('تم رفع الصورة الحديثة'); } catch (err) { onNotify(err instanceof Error ? err.message : 'تعذر الرفع', true); }
                e.target.value = '';
              }} />
            </label>
          </div>
          <div className="form-field">
            <label>ربط بمعلم على الخريطة (اختياري)</label>
            <select value={form.place_id} onChange={(e) => setForm({ ...form, place_id: e.target.value })}>
              <option value="">— بدون ربط —</option>
              {places.map((p) => <option key={p.id} value={p.id}>{p.name_ar}</option>)}
            </select>
          </div>
          <div className="form-field"><label>الترتيب</label><input type="number" value={form.sort_order} onChange={(e) => setForm({ ...form, sort_order: e.target.value })} /></div>
          <div className="form-field full"><label>وصف المقارنة</label><textarea rows={2} value={form.description_ar} onChange={(e) => setForm({ ...form, description_ar: e.target.value })} /></div>
          <div className="form-footer form-field full">
            <button type="button" className="btn btn-outline" onClick={() => setEditing(null)}>إلغاء</button>
            <button type="submit" className="btn btn-primary" disabled={saving}>{saving ? 'جاري الحفظ...' : 'حفظ'}</button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
