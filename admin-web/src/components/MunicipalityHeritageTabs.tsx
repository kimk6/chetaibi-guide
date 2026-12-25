import { useState, type FormEvent } from 'react';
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

/* ================= Interactive Before/After Slider Preview ================= */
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

/* ================= 1. MUNICIPALITY PROFILE TAB ================= */
export function MunicipalityTab({
  lang,
  canEdit,
  profile,
  onReload,
  onNotify,
}: CommonProps & { profile: MunicipalityProfile | null; onReload: () => Promise<void> }) {
  const ar = lang === 'ar';
  const [saving, setSaving] = useState(false);
  const [uploading, setUploading] = useState(false);
  const [showMap, setShowMap] = useState(false);
  const [form, setForm] = useState({
    name_ar: profile?.name_ar || 'مقر بلدية شطايبي',
    name_fr: profile?.name_fr || 'Siège de l’APC de Chétaïbi',
    founded_note_ar: profile?.founded_note_ar || '',
    founded_note_fr: profile?.founded_note_fr || '',
    description_ar: profile?.description_ar || '',
    description_fr: profile?.description_fr || '',
    address_ar: profile?.address_ar || '',
    address_fr: profile?.address_fr || '',
    postal_code: profile?.postal_code || '23014',
    daira_ar: profile?.daira_ar || '',
    daira_fr: profile?.daira_fr || '',
    wilaya_ar: profile?.wilaya_ar || '',
    wilaya_fr: profile?.wilaya_fr || '',
    phone: profile?.phone || '',
    email: profile?.email || '',
    opening_hours_ar: profile?.opening_hours_ar || '',
    opening_hours_fr: profile?.opening_hours_fr || '',
    servicesText: (profile?.services || []).join('\n'),
    hero_image_url: profile?.hero_image_url || '',
    latitude: profile?.latitude != null ? String(profile.latitude) : '37.06504',
    longitude: profile?.longitude != null ? String(profile.longitude) : '7.37998',
  });

  const handleSave = async (e: FormEvent) => {
    e.preventDefault();
    setSaving(true);
    try {
      await apiRequest('/admin/municipality', {
        method: 'PUT',
        body: JSON.stringify({
          name_ar: form.name_ar,
          name_fr: form.name_fr,
          founded_note_ar: form.founded_note_ar,
          founded_note_fr: form.founded_note_fr,
          description_ar: form.description_ar,
          description_fr: form.description_fr,
          address_ar: form.address_ar,
          address_fr: form.address_fr,
          postal_code: form.postal_code,
          daira_ar: form.daira_ar,
          daira_fr: form.daira_fr,
          wilaya_ar: form.wilaya_ar,
          wilaya_fr: form.wilaya_fr,
          phone: form.phone,
          email: form.email,
          opening_hours_ar: form.opening_hours_ar,
          opening_hours_fr: form.opening_hours_fr,
          services: form.servicesText.split('\n').map((s) => s.trim()).filter(Boolean),
          hero_image_url: form.hero_image_url,
          latitude: form.latitude ? Number(form.latitude) : null,
          longitude: form.longitude ? Number(form.longitude) : null,
        }),
      });
      await onReload();
      onNotify(ar ? 'تم حفظ بيانات مقر البلدية بنجاح' : 'Données de l’APC enregistrées');
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'Error', true);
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
      onNotify(ar ? 'تم رفع صورة مقر البلدية بنجاح' : 'Photo de la mairie téléversée');
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'Upload failed', true);
    } finally {
      setUploading(false);
    }
  };

  return (
    <div className="card">
      <div style={{ display: 'grid', gap: '1rem', gridTemplateColumns: 'repeat(auto-fit, minmax(260px, 1fr))', alignItems: 'center', marginBlockEnd: '1.25rem' }}>
        <div style={{ borderRadius: 14, overflow: 'hidden', background: '#0d2227', aspectRatio: '16 / 9' }}>
          <img
            src={resolveMediaUrl(form.hero_image_url, 'chetaibi_fishing_port')}
            alt={form.name_ar}
            style={{ width: '100%', height: '100%', objectFit: 'cover', display: 'block' }}
          />
        </div>
        <div style={{ display: 'grid', gap: '0.6rem' }}>
          <h2 style={{ margin: 0 }}>{ar ? 'مقر بلدية شطايبي (APC)' : 'Siège de l’APC de Chétaïbi'}</h2>
          <p style={{ margin: 0, color: 'var(--ink-muted)', fontSize: '0.9rem' }}>
            {ar
              ? 'جميع التفاصيل هنا تظهر مباشرة في قسم البلدية داخل التطبيق للجمهور.'
              : 'Toutes ces informations s’affichent directement dans la section Commune de l’application.'}
          </p>
          {canEdit && (
            <label className="btn btn-primary btn-sm" style={{ width: 'fit-content', cursor: 'pointer' }}>
              {uploading ? (ar ? 'جاري الرفع...' : 'Envoi...') : (ar ? '📷 تغيير صورة المقر' : '📷 Changer la photo')}
              <input
                type="file"
                accept="image/*"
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
          <label>{ar ? 'الاسم (عربي)' : 'Nom (AR)'}</label>
          <input value={form.name_ar} onChange={(e) => setForm({ ...form, name_ar: e.target.value })} required disabled={!canEdit} />
        </div>
        <div className="form-field">
          <label>{ar ? 'الاسم (فرنسي)' : 'Nom (FR)'}</label>
          <input className="ltr" value={form.name_fr} onChange={(e) => setForm({ ...form, name_fr: e.target.value })} required disabled={!canEdit} />
        </div>
        <div className="form-field">
          <label>{ar ? 'ملاحظة التأسيس / التدشين (عربي)' : 'Note d’inauguration (AR)'}</label>
          <input value={form.founded_note_ar} onChange={(e) => setForm({ ...form, founded_note_ar: e.target.value })} disabled={!canEdit} />
        </div>
        <div className="form-field">
          <label>{ar ? 'ملاحظة التأسيس / التدشين (فرنسي)' : 'Note d’inauguration (FR)'}</label>
          <input className="ltr" value={form.founded_note_fr} onChange={(e) => setForm({ ...form, founded_note_fr: e.target.value })} disabled={!canEdit} />
        </div>
        <div className="form-field full">
          <label>{ar ? 'التعريف بمقر البلدية (عربي)' : 'Présentation (AR)'}</label>
          <textarea rows={4} value={form.description_ar} onChange={(e) => setForm({ ...form, description_ar: e.target.value })} required disabled={!canEdit} />
        </div>
        <div className="form-field full">
          <label>{ar ? 'التعريف بمقر البلدية (فرنسي)' : 'Présentation (FR)'}</label>
          <textarea className="ltr" rows={4} value={form.description_fr} onChange={(e) => setForm({ ...form, description_fr: e.target.value })} required disabled={!canEdit} />
        </div>
        <div className="form-field">
          <label>{ar ? 'العنوان (عربي)' : 'Adresse (AR)'}</label>
          <input value={form.address_ar} onChange={(e) => setForm({ ...form, address_ar: e.target.value })} disabled={!canEdit} />
        </div>
        <div className="form-field">
          <label>{ar ? 'العنوان (فرنسي)' : 'Adresse (FR)'}</label>
          <input className="ltr" value={form.address_fr} onChange={(e) => setForm({ ...form, address_fr: e.target.value })} disabled={!canEdit} />
        </div>
        <div className="form-field">
          <label>{ar ? 'الرمز البريدي' : 'Code postal'}</label>
          <input className="ltr" value={form.postal_code} onChange={(e) => setForm({ ...form, postal_code: e.target.value })} disabled={!canEdit} />
        </div>
        <div className="form-field">
          <label>{ar ? 'الهاتف الرسمي (اختياري)' : 'Téléphone officiel'}</label>
          <input className="ltr" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} disabled={!canEdit} />
        </div>
        <div className="form-field">
          <label>{ar ? 'البريد الإلكتروني الرسمي' : 'E-mail officiel'}</label>
          <input className="ltr" type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} disabled={!canEdit} />
        </div>
        <div className="form-field">
          <label>{ar ? 'ساعات العمل (عربي)' : 'Horaires (AR)'}</label>
          <input value={form.opening_hours_ar} onChange={(e) => setForm({ ...form, opening_hours_ar: e.target.value })} disabled={!canEdit} />
        </div>
        <div className="form-field">
          <label>{ar ? 'ساعات العمل (فرنسي)' : 'Horaires (FR)'}</label>
          <input className="ltr" value={form.opening_hours_fr} onChange={(e) => setForm({ ...form, opening_hours_fr: e.target.value })} disabled={!canEdit} />
        </div>
        <div className="form-field">
          <label>{ar ? 'رابط صورة المقر' : 'URL photo du siège'}</label>
          <input className="ltr" value={form.hero_image_url} onChange={(e) => setForm({ ...form, hero_image_url: e.target.value })} disabled={!canEdit} />
        </div>
        <div className="form-field full">
          <label>{ar ? 'المصالح والخدمات (مصلحة في كل سطر)' : 'Services (un par ligne)'}</label>
          <textarea rows={4} value={form.servicesText} onChange={(e) => setForm({ ...form, servicesText: e.target.value })} disabled={!canEdit} />
        </div>
        <div className="form-field full">
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBlockEnd: '0.4rem' }}>
            <label>{ar ? 'موقع مقر البلدية على الخريطة' : 'Position GPS de l’APC'}</label>
            <button type="button" className="btn btn-outline btn-sm" onClick={() => setShowMap((s) => !s)}>
              {showMap ? (ar ? 'إخفاء الخريطة' : 'Masquer') : (ar ? 'تحديد من الخريطة' : 'Choisir sur la carte')}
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
            <input className="ltr" placeholder="Latitude" value={form.latitude} onChange={(e) => setForm({ ...form, latitude: e.target.value })} disabled={!canEdit} />
            <input className="ltr" placeholder="Longitude" value={form.longitude} onChange={(e) => setForm({ ...form, longitude: e.target.value })} disabled={!canEdit} />
          </div>
        </div>
        {canEdit && (
          <div className="form-footer form-field full">
            <button type="submit" className="btn btn-primary" disabled={saving}>
              {saving ? (ar ? 'جاري الحفظ...' : 'Enregistrement...') : (ar ? 'حفظ بيانات البلدية' : 'Enregistrer')}
            </button>
          </div>
        )}
      </form>
    </div>
  );
}

/* ================= 2. MAYORS TAB ================= */
export function MayorsTab({
  lang,
  canEdit,
  isSuper,
  mayors,
  onReload,
  onNotify,
}: CommonProps & { mayors: Mayor[]; onReload: () => Promise<void> }) {
  const ar = lang === 'ar';
  const [editing, setEditing] = useState<Mayor | 'new' | null>(null);
  const [uploadingId, setUploadingId] = useState<string | null>(null);
  const [form, setForm] = useState({
    name_ar: '', name_fr: '', period_ar: '', period_fr: '',
    is_dec: false, is_current: false, photo_url: '', bio_ar: '', bio_fr: '', sort_order: '1',
  });

  const openNew = () => {
    setForm({
      name_ar: '', name_fr: '', period_ar: '', period_fr: '',
      is_dec: false, is_current: false, photo_url: '', bio_ar: '', bio_fr: '',
      sort_order: String(mayors.length + 1),
    });
    setEditing('new');
  };

  const openEdit = (m: Mayor) => {
    setForm({
      name_ar: m.name_ar, name_fr: m.name_fr, period_ar: m.period_ar, period_fr: m.period_fr,
      is_dec: m.is_dec, is_current: m.is_current, photo_url: m.photo_url,
      bio_ar: m.bio_ar || '', bio_fr: m.bio_fr || '', sort_order: String(m.sort_order),
    });
    setEditing(m);
  };

  const save = async (e: FormEvent) => {
    e.preventDefault();
    try {
      const body = { ...form, sort_order: Number(form.sort_order) || 0 };
      if (editing === 'new') {
        await apiRequest('/admin/mayors', { method: 'POST', body: JSON.stringify(body) });
      } else if (editing) {
        await apiRequest(`/admin/mayors/${editing.id}`, { method: 'PUT', body: JSON.stringify(body) });
      }
      setEditing(null);
      await onReload();
      onNotify(ar ? 'تم حفظ بيانات رئيس البلدية' : 'Maire enregistré');
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'Error', true);
    }
  };

  const uploadPhoto = async (id: string, file: File) => {
    setUploadingId(id);
    try {
      await uploadSingleFile(`/admin/mayors/${id}/photo`, file);
      await onReload();
      onNotify(ar ? 'تم تحديث الصورة' : 'Photo mise à jour');
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'Error', true);
    } finally {
      setUploadingId(null);
    }
  };

  const del = async (id: string) => {
    if (!confirm(ar ? 'هل تريد حذف هذا السجل؟' : 'Supprimer cet enregistrement ?')) return;
    try {
      await apiRequest(`/admin/mayors/${id}`, { method: 'DELETE' });
      await onReload();
      onNotify(ar ? 'تم الحذف' : 'Supprimé');
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'Error', true);
    }
  };

  return (
    <div>
      <div className="toolbar" style={{ marginBlockEnd: '1rem', display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '0.6rem' }}>
        <p style={{ margin: 0, color: 'var(--ink-muted)' }}>
          {ar ? `الترتيب الزمني لرؤساء المجلس الشعبي البلدي (${mayors.length})` : `Chronologie des présidents d’APC (${mayors.length})`}
        </p>
        {canEdit && (
          <button type="button" className="btn btn-primary" onClick={openNew}>
            {ar ? '+ إضافة رئيس بلدية' : '+ Ajouter un président'}
          </button>
        )}
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(240px, 1fr))', gap: '1rem' }}>
        {mayors.map((m) => (
          <div key={m.id} className="card" style={{ padding: '1rem', display: 'grid', gap: '0.65rem' }}>
            <div style={{ display: 'flex', gap: '0.8rem', alignItems: 'center' }}>
              <img
                src={m.photo_url ? resolveMediaUrl(m.photo_url) : './assets/chetaibi_fishing_port.jpg'}
                alt={m.name_ar}
                style={{ width: 64, height: 64, borderRadius: '50%', objectFit: 'cover', border: m.is_current ? '3px solid var(--teal-bright)' : '2px solid var(--border)', flexShrink: 0 }}
              />
              <div style={{ minWidth: 0 }}>
                <div style={{ fontWeight: 700, fontSize: '0.96rem' }}>{ar ? m.name_ar : m.name_fr}</div>
                <div className="ltr" style={{ fontSize: '0.82rem', color: 'var(--ink-muted)' }}>{ar ? m.period_ar : m.period_fr}</div>
                <div style={{ display: 'flex', gap: '0.35rem', flexWrap: 'wrap', marginBlockStart: '0.25rem' }}>
                  <span className="badge badge-teal">#{m.sort_order}</span>
                  {m.is_current && <span className="badge badge-ok">{ar ? 'حالي' : 'Actuel'}</span>}
                  {m.is_dec && <span className="badge badge-warn">DEC</span>}
                </div>
              </div>
            </div>
            {canEdit && (
              <div style={{ display: 'flex', gap: '0.4rem', flexWrap: 'wrap' }}>
                <label className="btn btn-outline btn-sm" style={{ cursor: 'pointer' }}>
                  {uploadingId === m.id ? '...' : (ar ? '📷 صورة' : '📷 Photo')}
                  <input type="file" accept="image/*" hidden onChange={(e) => { const f = e.target.files?.[0]; if (f) void uploadPhoto(m.id, f); e.target.value = ''; }} />
                </label>
                <button type="button" className="btn btn-outline btn-sm" onClick={() => openEdit(m)}>{ar ? 'تعديل' : 'Modifier'}</button>
                {isSuper && <button type="button" className="btn btn-danger btn-sm" onClick={() => void del(m.id)}>{ar ? 'حذف' : 'Suppr.'}</button>}
              </div>
            )}
          </div>
        ))}
      </div>

      <Modal open={Boolean(editing)} onClose={() => setEditing(null)} title={editing === 'new' ? (ar ? 'إضافة رئيس بلدية' : 'Ajouter un maire') : (ar ? 'تعديل بيانات رئيس البلدية' : 'Modifier le maire')}>
        <form onSubmit={save} className="form-grid">
          <div className="form-field"><label>{ar ? 'الاسم (عربي)' : 'Nom (AR)'}</label><input value={form.name_ar} onChange={(e) => setForm({ ...form, name_ar: e.target.value })} required /></div>
          <div className="form-field"><label>{ar ? 'الاسم (فرنسي)' : 'Nom (FR)'}</label><input className="ltr" value={form.name_fr} onChange={(e) => setForm({ ...form, name_fr: e.target.value })} required /></div>
          <div className="form-field"><label>{ar ? 'الفترة (عربي)' : 'Mandat (AR)'}</label><input value={form.period_ar} onChange={(e) => setForm({ ...form, period_ar: e.target.value })} placeholder="2021 - الآن" required /></div>
          <div className="form-field"><label>{ar ? 'الفترة (فرنسي)' : 'Mandat (FR)'}</label><input className="ltr" value={form.period_fr} onChange={(e) => setForm({ ...form, period_fr: e.target.value })} placeholder="2021 - Présent" required /></div>
          <div className="form-field"><label>{ar ? 'الترتيب الزمني' : 'Ordre chronologique'}</label><input type="number" value={form.sort_order} onChange={(e) => setForm({ ...form, sort_order: e.target.value })} /></div>
          <div className="form-field">
            <label>{ar ? 'صورة الرئيس (رابط أو رفع)' : 'Photo (URL ou envoi)'}</label>
            <input className="ltr" value={form.photo_url} onChange={(e) => setForm({ ...form, photo_url: e.target.value })} />
            <label className="btn btn-outline btn-sm" style={{ width: 'fit-content', marginBlockStart: '0.35rem', cursor: 'pointer' }}>
              {ar ? '📤 رفع صورة جديدة' : '📤 Téléverser'}
              <input type="file" accept="image/*" hidden onChange={async (e) => {
                const f = e.target.files?.[0];
                if (!f) return;
                try { const u = await uploadImage(f); setForm((prev) => ({ ...prev, photo_url: u.url })); onNotify(ar ? 'تم الرفع' : 'Téléversé'); } catch (err) { onNotify(err instanceof Error ? err.message : 'Error', true); }
                e.target.value = '';
              }} />
            </label>
          </div>
          <div className="checkbox-row">
            <label><input type="checkbox" checked={form.is_current} onChange={(e) => setForm({ ...form, is_current: e.target.checked })} /> {ar ? 'الرئيس الحالي' : 'Président actuel'}</label>
            <label><input type="checkbox" checked={form.is_dec} onChange={(e) => setForm({ ...form, is_dec: e.target.checked })} /> {ar ? 'مندوبية تنفيذية بلدية (DEC)' : 'Délégation exécutive (DEC)'}</label>
          </div>
          <div className="form-field full"><label>{ar ? 'نبذة / إنجازات (عربي - اختياري)' : 'Bio (AR)'}</label><textarea rows={2} value={form.bio_ar} onChange={(e) => setForm({ ...form, bio_ar: e.target.value })} /></div>
          <div className="form-field full"><label>{ar ? 'نبذة / إنجازات (فرنسي - اختياري)' : 'Bio (FR)'}</label><textarea className="ltr" rows={2} value={form.bio_fr} onChange={(e) => setForm({ ...form, bio_fr: e.target.value })} /></div>
          <div className="form-footer form-field full">
            <button type="button" className="btn btn-outline" onClick={() => setEditing(null)}>{ar ? 'إلغاء' : 'Annuler'}</button>
            <button type="submit" className="btn btn-primary">{ar ? 'حفظ' : 'Enregistrer'}</button>
          </div>
        </form>
      </Modal>
    </div>
  );
}

/* ================= 3. HISTORY TIMELINE + OLD ARCHIVE PHOTOS ================= */
export function HistoryArchiveTab({
  lang,
  canEdit,
  isSuper,
  history,
  archivePhotos,
  onReload,
  onNotify,
}: CommonProps & { history: HistoryEntry[]; archivePhotos: ArchivePhoto[]; onReload: () => Promise<void> }) {
  const ar = lang === 'ar';
  const [sub, setSub] = useState<'timeline' | 'archive'>('timeline');
  const [editHist, setEditHist] = useState<HistoryEntry | 'new' | null>(null);
  const [histForm, setHistForm] = useState({ era_label_ar: '', era_label_fr: '', year_range: '', title_ar: '', title_fr: '', body_ar: '', body_fr: '', sort_order: '1', source_note: '', image_url: '' });
  const [editArc, setEditArc] = useState<ArchivePhoto | 'new' | null>(null);
  const [arcForm, setArcForm] = useState({ title_ar: '', title_fr: '', era_label: '', year_label: '', caption_ar: '', caption_fr: '', image_url: '', credit_note: '', sort_order: '1' });

  const saveHist = async (e: FormEvent) => {
    e.preventDefault();
    try {
      const body = { ...histForm, sort_order: Number(histForm.sort_order) || 0 };
      if (editHist === 'new') await apiRequest('/admin/history', { method: 'POST', body: JSON.stringify(body) });
      else if (editHist) await apiRequest(`/admin/history/${editHist.id}`, { method: 'PUT', body: JSON.stringify(body) });
      setEditHist(null); await onReload(); onNotify(ar ? 'تم حفظ المرحلة التاريخية' : 'Étape enregistrée');
    } catch (err) { onNotify(err instanceof Error ? err.message : 'Error', true); }
  };

  const saveArc = async (e: FormEvent) => {
    e.preventDefault();
    try {
      const body = { ...arcForm, sort_order: Number(arcForm.sort_order) || 0 };
      if (editArc === 'new') await apiRequest('/admin/archive-photos', { method: 'POST', body: JSON.stringify(body) });
      else if (editArc) await apiRequest(`/admin/archive-photos/${editArc.id}`, { method: 'PUT', body: JSON.stringify(body) });
      setEditArc(null); await onReload(); onNotify(ar ? 'تم حفظ الصورة القديمة' : 'Photo d’archive enregistrée');
    } catch (err) { onNotify(err instanceof Error ? err.message : 'Error', true); }
  };

  return (
    <div style={{ display: 'grid', gap: '1rem' }}>
      <div style={{ display: 'flex', gap: '0.5rem', flexWrap: 'wrap', justifyContent: 'space-between', alignItems: 'center' }}>
        <div style={{ display: 'flex', gap: '0.5rem' }}>
          <button type="button" className={`btn ${sub === 'timeline' ? 'btn-primary' : 'btn-outline'}`} onClick={() => setSub('timeline')}>
            {ar ? `التايم لاين التاريخي (${history.length})` : `Frise chronologique (${history.length})`}
          </button>
          <button type="button" className={`btn ${sub === 'archive' ? 'btn-primary' : 'btn-outline'}`} onClick={() => setSub('archive')}>
            {ar ? `الصور القديمة (${archivePhotos.length})` : `Photos anciennes (${archivePhotos.length})`}
          </button>
        </div>
        {canEdit && (
          <button
            type="button"
            className="btn btn-primary"
            onClick={() => {
              if (sub === 'timeline') {
                setHistForm({ era_label_ar: '', era_label_fr: '', year_range: '', title_ar: '', title_fr: '', body_ar: '', body_fr: '', sort_order: String(history.length + 1), source_note: '', image_url: '' });
                setEditHist('new');
              } else {
                setArcForm({ title_ar: '', title_fr: '', era_label: ar ? 'أرشيف شطايبي' : 'Archives Chétaïbi', year_label: '', caption_ar: '', caption_fr: '', image_url: '', credit_note: '', sort_order: String(archivePhotos.length + 1) });
                setEditArc('new');
              }
            }}
          >
            {sub === 'timeline' ? (ar ? '+ إضافة حقبة تاريخية' : '+ Ajouter une époque') : (ar ? '+ نشر صورة قديمة' : '+ Publier une photo ancienne')}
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
                  <span className="badge">{ar ? h.era_label_ar : h.era_label_fr}</span>
                  <strong style={{ marginInlineStart: '0.25rem' }}>{ar ? h.title_ar : h.title_fr}</strong>
                </div>
                <p style={{ margin: 0, color: 'var(--ink-muted)', fontSize: '0.9rem' }}>{ar ? h.body_ar : h.body_fr}</p>
                {canEdit && (
                  <div style={{ display: 'flex', gap: '0.4rem', flexWrap: 'wrap', marginBlockStart: '0.3rem' }}>
                    <label className="btn btn-outline btn-sm" style={{ cursor: 'pointer' }}>
                      {ar ? '📷 صورة' : '📷 Photo'}
                      <input type="file" accept="image/*" hidden onChange={async (e) => {
                        const f = e.target.files?.[0];
                        if (!f) return;
                        try { await uploadSingleFile(`/admin/history/${h.id}/image`, f); await onReload(); onNotify(ar ? 'تم رفع الصورة' : 'Photo ajoutée'); } catch (err) { onNotify(err instanceof Error ? err.message : 'Error', true); }
                        e.target.value = '';
                      }} />
                    </label>
                    <button type="button" className="btn btn-outline btn-sm" onClick={() => {
                      setHistForm({ era_label_ar: h.era_label_ar, era_label_fr: h.era_label_fr, year_range: h.year_range, title_ar: h.title_ar, title_fr: h.title_fr, body_ar: h.body_ar, body_fr: h.body_fr, sort_order: String(h.sort_order), source_note: h.source_note || '', image_url: h.image_url || '' });
                      setEditHist(h);
                    }}>{ar ? 'تعديل' : 'Modifier'}</button>
                    {isSuper && <button type="button" className="btn btn-danger btn-sm" onClick={async () => {
                      if (!confirm(ar ? 'حذف هذه الحقبة؟' : 'Supprimer ?')) return;
                      try { await apiRequest(`/admin/history/${h.id}`, { method: 'DELETE' }); await onReload(); onNotify(ar ? 'تم الحذف' : 'Supprimé'); } catch (err) { onNotify(err instanceof Error ? err.message : 'Error', true); }
                    }}>{ar ? 'حذف' : 'Suppr.'}</button>}
                  </div>
                )}
              </div>
            </div>
          ))}
        </div>
      ) : (
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(250px, 1fr))', gap: '1rem' }}>
          {archivePhotos.map((a) => (
            <div key={a.id} className="card" style={{ padding: '0.85rem', display: 'grid', gap: '0.6rem' }}>
              <img src={resolveMediaUrl(a.image_url)} alt={a.title_ar} style={{ width: '100%', aspectRatio: '4 / 3', objectFit: 'cover', borderRadius: 10, filter: 'sepia(0.16)' }} />
              <div>
                <div style={{ display: 'flex', gap: '0.35rem', flexWrap: 'wrap', marginBlockEnd: '0.2rem' }}>
                  {a.year_label && <span className="badge badge-teal">{a.year_label}</span>}
                  {a.era_label && <span className="badge">{a.era_label}</span>}
                </div>
                <strong>{ar ? a.title_ar : a.title_fr}</strong>
                <p style={{ margin: '0.25rem 0 0', fontSize: '0.84rem', color: 'var(--ink-muted)' }}>{ar ? a.caption_ar : a.caption_fr}</p>
              </div>
              {canEdit && (
                <div style={{ display: 'flex', gap: '0.4rem', flexWrap: 'wrap' }}>
                  <button type="button" className="btn btn-outline btn-sm" onClick={() => {
                    setArcForm({ title_ar: a.title_ar, title_fr: a.title_fr, era_label: a.era_label, year_label: a.year_label, caption_ar: a.caption_ar, caption_fr: a.caption_fr, image_url: a.image_url, credit_note: a.credit_note, sort_order: String(a.sort_order) });
                    setEditArc(a);
                  }}>{ar ? 'تعديل' : 'Modifier'}</button>
                  <button type="button" className="btn btn-danger btn-sm" onClick={async () => {
                    if (!confirm(ar ? 'حذف الصورة؟' : 'Supprimer ?')) return;
                    try { await apiRequest(`/admin/archive-photos/${a.id}`, { method: 'DELETE' }); await onReload(); onNotify(ar ? 'تم الحذف' : 'Supprimé'); } catch (err) { onNotify(err instanceof Error ? err.message : 'Error', true); }
                  }}>{ar ? 'حذف' : 'Suppr.'}</button>
                </div>
              )}
            </div>
          ))}
        </div>
      )}

      <Modal open={Boolean(editHist)} onClose={() => setEditHist(null)} title={editHist === 'new' ? (ar ? 'إضافة حقبة تاريخية' : 'Ajouter une époque') : (ar ? 'تعديل الحقبة' : 'Modifier')}>
        <form onSubmit={saveHist} className="form-grid">
          <div className="form-field"><label>{ar ? 'اسم الحقبة (عربي)' : 'Époque (AR)'}</label><input value={histForm.era_label_ar} onChange={(e) => setHistForm({ ...histForm, era_label_ar: e.target.value })} required /></div>
          <div className="form-field"><label>{ar ? 'اسم الحقبة (فرنسي)' : 'Époque (FR)'}</label><input className="ltr" value={histForm.era_label_fr} onChange={(e) => setHistForm({ ...histForm, era_label_fr: e.target.value })} required /></div>
          <div className="form-field"><label>{ar ? 'الفترة الزمنية (مثال: 1869–1962)' : 'Période'}</label><input value={histForm.year_range} onChange={(e) => setHistForm({ ...histForm, year_range: e.target.value })} required /></div>
          <div className="form-field"><label>{ar ? 'الترتيب' : 'Ordre'}</label><input type="number" value={histForm.sort_order} onChange={(e) => setHistForm({ ...histForm, sort_order: e.target.value })} /></div>
          <div className="form-field"><label>{ar ? 'العنوان (عربي)' : 'Titre (AR)'}</label><input value={histForm.title_ar} onChange={(e) => setHistForm({ ...histForm, title_ar: e.target.value })} required /></div>
          <div className="form-field"><label>{ar ? 'العنوان (فرنسي)' : 'Titre (FR)'}</label><input className="ltr" value={histForm.title_fr} onChange={(e) => setHistForm({ ...histForm, title_fr: e.target.value })} required /></div>
          <div className="form-field full"><label>{ar ? 'النص التاريخي (عربي)' : 'Texte (AR)'}</label><textarea rows={3} value={histForm.body_ar} onChange={(e) => setHistForm({ ...histForm, body_ar: e.target.value })} required /></div>
          <div className="form-field full"><label>{ar ? 'النص التاريخي (فرنسي)' : 'Texte (FR)'}</label><textarea className="ltr" rows={3} value={histForm.body_fr} onChange={(e) => setHistForm({ ...histForm, body_fr: e.target.value })} required /></div>
          <div className="form-field full">
            <label>{ar ? 'صورة مرفقة للحقبة (اختياري)' : 'Image (optionnelle)'}</label>
            <input className="ltr" value={histForm.image_url} onChange={(e) => setHistForm({ ...histForm, image_url: e.target.value })} />
            <label className="btn btn-outline btn-sm" style={{ width: 'fit-content', marginBlockStart: '0.35rem', cursor: 'pointer' }}>
              {ar ? '📤 رفع صورة' : '📤 Téléverser'}
              <input type="file" accept="image/*" hidden onChange={async (e) => {
                const f = e.target.files?.[0]; if (!f) return;
                try { const u = await uploadImage(f); setHistForm((p) => ({ ...p, image_url: u.url })); onNotify(ar ? 'تم الرفع' : 'Téléversé'); } catch (err) { onNotify(err instanceof Error ? err.message : 'Error', true); }
                e.target.value = '';
              }} />
            </label>
          </div>
          <div className="form-footer form-field full">
            <button type="button" className="btn btn-outline" onClick={() => setEditHist(null)}>{ar ? 'إلغاء' : 'Annuler'}</button>
            <button type="submit" className="btn btn-primary">{ar ? 'حفظ' : 'Enregistrer'}</button>
          </div>
        </form>
      </Modal>

      <Modal open={Boolean(editArc)} onClose={() => setEditArc(null)} title={editArc === 'new' ? (ar ? 'نشر صورة قديمة للأرشيف' : 'Ajouter une photo ancienne') : (ar ? 'تعديل صورة الأرشيف' : 'Modifier la photo')}>
        <form onSubmit={saveArc} className="form-grid">
          <div className="form-field"><label>{ar ? 'العنوان (عربي)' : 'Titre (AR)'}</label><input value={arcForm.title_ar} onChange={(e) => setArcForm({ ...arcForm, title_ar: e.target.value })} required /></div>
          <div className="form-field"><label>{ar ? 'العنوان (فرنسي)' : 'Titre (FR)'}</label><input className="ltr" value={arcForm.title_fr} onChange={(e) => setArcForm({ ...arcForm, title_fr: e.target.value })} required /></div>
          <div className="form-field"><label>{ar ? 'السنة / الفترة' : 'Année'}</label><input value={arcForm.year_label} onChange={(e) => setArcForm({ ...arcForm, year_label: e.target.value })} placeholder="1930" /></div>
          <div className="form-field"><label>{ar ? 'التصنيف / الحقبة' : 'Époque'}</label><input value={arcForm.era_label} onChange={(e) => setArcForm({ ...arcForm, era_label: e.target.value })} /></div>
          <div className="form-field full">
            <label>{ar ? 'الصورة القديمة (مطلوبة)' : 'Photo ancienne (requise)'}</label>
            {arcForm.image_url && <img src={resolveMediaUrl(arcForm.image_url)} alt="" style={{ width: 200, borderRadius: 10, marginBlockEnd: '0.4rem' }} />}
            <input className="ltr" value={arcForm.image_url} onChange={(e) => setArcForm({ ...arcForm, image_url: e.target.value })} required />
            <label className="btn btn-primary btn-sm" style={{ width: 'fit-content', marginBlockStart: '0.35rem', cursor: 'pointer' }}>
              {ar ? '📤 رفع صورة من جهازك' : '📤 Téléverser une photo'}
              <input type="file" accept="image/*" hidden onChange={async (e) => {
                const f = e.target.files?.[0]; if (!f) return;
                try { const u = await uploadImage(f); setArcForm((p) => ({ ...p, image_url: u.url })); onNotify(ar ? 'تم رفع الصورة' : 'Photo téléversée'); } catch (err) { onNotify(err instanceof Error ? err.message : 'Error', true); }
                e.target.value = '';
              }} />
            </label>
          </div>
          <div className="form-field full"><label>{ar ? 'وصف (عربي)' : 'Légende (AR)'}</label><textarea rows={2} value={arcForm.caption_ar} onChange={(e) => setArcForm({ ...arcForm, caption_ar: e.target.value })} /></div>
          <div className="form-field full"><label>{ar ? 'وصف (فرنسي)' : 'Légende (FR)'}</label><textarea className="ltr" rows={2} value={arcForm.caption_fr} onChange={(e) => setArcForm({ ...arcForm, caption_fr: e.target.value })} /></div>
          <div className="form-field"><label>{ar ? 'المصدر / الحقوق' : 'Crédit'}</label><input value={arcForm.credit_note} onChange={(e) => setArcForm({ ...arcForm, credit_note: e.target.value })} /></div>
          <div className="form-field"><label>{ar ? 'الترتيب' : 'Ordre'}</label><input type="number" value={arcForm.sort_order} onChange={(e) => setArcForm({ ...arcForm, sort_order: e.target.value })} /></div>
          <div className="form-footer form-field full">
            <button type="button" className="btn btn-outline" onClick={() => setEditArc(null)}>{ar ? 'إلغاء' : 'Annuler'}</button>
            <button type="submit" className="btn btn-primary">{ar ? 'حفظ الصورة' : 'Enregistrer'}</button>
          </div>
        </form>
      </Modal>
    </div>
  );
}

/* ================= 4. THEN & NOW ("بين الأمس واليوم") TAB ================= */
export function ThenAndNowTab({
  lang,
  canEdit,
  items,
  places,
  onReload,
  onNotify,
}: CommonProps & { items: ThenAndNowItem[]; places: Place[]; onReload: () => Promise<void> }) {
  const ar = lang === 'ar';
  const [editing, setEditing] = useState<ThenAndNowItem | 'new' | null>(null);
  const [form, setForm] = useState({
    title_ar: '', title_fr: '', description_ar: '', description_fr: '',
    old_year_label: 'أمس', new_year_label: 'اليوم',
    old_image_url: '', new_image_url: '', place_id: '', sort_order: '1',
  });

  const openNew = () => {
    setForm({
      title_ar: '', title_fr: '', description_ar: '', description_fr: '',
      old_year_label: ar ? 'أمس' : 'Hier', new_year_label: ar ? 'اليوم' : 'Aujourd’hui',
      old_image_url: '', new_image_url: '', place_id: '', sort_order: String(items.length + 1),
    });
    setEditing('new');
  };

  const openEdit = (item: ThenAndNowItem) => {
    setForm({
      title_ar: item.title_ar, title_fr: item.title_fr,
      description_ar: item.description_ar, description_fr: item.description_fr,
      old_year_label: item.old_year_label, new_year_label: item.new_year_label,
      old_image_url: item.old_image_url, new_image_url: item.new_image_url,
      place_id: item.place_id || '', sort_order: String(item.sort_order),
    });
    setEditing(item);
  };

  const save = async (e: FormEvent) => {
    e.preventDefault();
    try {
      const body = { ...form, place_id: form.place_id || null, sort_order: Number(form.sort_order) || 0 };
      if (editing === 'new') await apiRequest('/admin/then-and-now', { method: 'POST', body: JSON.stringify(body) });
      else if (editing) await apiRequest(`/admin/then-and-now/${editing.id}`, { method: 'PUT', body: JSON.stringify(body) });
      setEditing(null); await onReload(); onNotify(ar ? 'تم حفظ المقارنة بنجاح' : 'Comparaison enregistrée');
    } catch (err) { onNotify(err instanceof Error ? err.message : 'Error', true); }
  };

  return (
    <div style={{ display: 'grid', gap: '1rem' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '0.6rem' }}>
        <p style={{ margin: 0, color: 'var(--ink-muted)' }}>
          {ar ? 'اسحب المؤشر على أي بطاقة لتجربة المقارنة بين الصورتين القديمة والحديثة.' : 'Glissez le curseur pour comparer chaque paire avant / aujourd’hui.'}
        </p>
        {canEdit && (
          <button type="button" className="btn btn-primary" onClick={openNew}>
            {ar ? '+ إضافة مقارنة (الأمس واليوم)' : '+ Ajouter Hier / Aujourd’hui'}
          </button>
        )}
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(320px, 1fr))', gap: '1.1rem' }}>
        {items.map((item) => (
          <div key={item.id} className="card" style={{ padding: '1rem', display: 'grid', gap: '0.75rem' }}>
            <BeforeAfterSlider
              oldUrl={item.old_image_url}
              newUrl={item.new_image_url}
              oldLabel={item.old_year_label}
              newLabel={item.new_year_label}
            />
            <div>
              <strong style={{ fontSize: '1rem' }}>{ar ? item.title_ar : item.title_fr}</strong>
              <p style={{ margin: '0.25rem 0 0', fontSize: '0.86rem', color: 'var(--ink-muted)' }}>{ar ? item.description_ar : item.description_fr}</p>
            </div>
            {canEdit && (
              <div style={{ display: 'flex', gap: '0.4rem', flexWrap: 'wrap' }}>
                <label className="btn btn-outline btn-sm" style={{ cursor: 'pointer' }}>
                  {ar ? '📷 قديمة' : '📷 Ancienne'}
                  <input type="file" accept="image/*" hidden onChange={async (e) => {
                    const f = e.target.files?.[0]; if (!f) return;
                    try { await uploadSingleFile(`/admin/then-and-now/${item.id}/image/old`, f); await onReload(); onNotify(ar ? 'تم تحديث الصورة القديمة' : 'Ancienne image mise à jour'); } catch (err) { onNotify(err instanceof Error ? err.message : 'Error', true); }
                    e.target.value = '';
                  }} />
                </label>
                <label className="btn btn-outline btn-sm" style={{ cursor: 'pointer' }}>
                  {ar ? '📷 حديثة' : '📷 Récente'}
                  <input type="file" accept="image/*" hidden onChange={async (e) => {
                    const f = e.target.files?.[0]; if (!f) return;
                    try { await uploadSingleFile(`/admin/then-and-now/${item.id}/image/new`, f); await onReload(); onNotify(ar ? 'تم تحديث الصورة الحديثة' : 'Image récente mise à jour'); } catch (err) { onNotify(err instanceof Error ? err.message : 'Error', true); }
                    e.target.value = '';
                  }} />
                </label>
                <button type="button" className="btn btn-outline btn-sm" onClick={() => openEdit(item)}>{ar ? 'تعديل' : 'Modifier'}</button>
                <button type="button" className="btn btn-danger btn-sm" onClick={async () => {
                  if (!confirm(ar ? 'حذف هذه المقارنة؟' : 'Supprimer ?')) return;
                  try { await apiRequest(`/admin/then-and-now/${item.id}`, { method: 'DELETE' }); await onReload(); onNotify(ar ? 'تم الحذف' : 'Supprimé'); } catch (err) { onNotify(err instanceof Error ? err.message : 'Error', true); }
                }}>{ar ? 'حذف' : 'Suppr.'}</button>
              </div>
            )}
          </div>
        ))}
      </div>

      <Modal open={Boolean(editing)} onClose={() => setEditing(null)} title={editing === 'new' ? (ar ? 'إضافة مقارنة بين الأمس واليوم' : 'Nouvelle comparaison') : (ar ? 'تعديل المقارنة' : 'Modifier la comparaison')}>
        <form onSubmit={save} className="form-grid">
          {form.old_image_url && form.new_image_url && (
            <div className="form-field full">
              <BeforeAfterSlider oldUrl={form.old_image_url} newUrl={form.new_image_url} oldLabel={form.old_year_label || 'أمس'} newLabel={form.new_year_label || 'اليوم'} />
            </div>
          )}
          <div className="form-field"><label>{ar ? 'العنوان (عربي)' : 'Titre (AR)'}</label><input value={form.title_ar} onChange={(e) => setForm({ ...form, title_ar: e.target.value })} required /></div>
          <div className="form-field"><label>{ar ? 'العنوان (فرنسي)' : 'Titre (FR)'}</label><input className="ltr" value={form.title_fr} onChange={(e) => setForm({ ...form, title_fr: e.target.value })} required /></div>
          <div className="form-field"><label>{ar ? 'وسم الصورة القديمة (مثال: 1930 أو أمس)' : 'Étiquette ancienne'}</label><input value={form.old_year_label} onChange={(e) => setForm({ ...form, old_year_label: e.target.value })} /></div>
          <div className="form-field"><label>{ar ? 'وسم الصورة الحديثة (مثال: 2026 أو اليوم)' : 'Étiquette récente'}</label><input value={form.new_year_label} onChange={(e) => setForm({ ...form, new_year_label: e.target.value })} /></div>
          <div className="form-field">
            <label>{ar ? 'رابط/رفع الصورة القديمة' : 'Photo ancienne'}</label>
            <input className="ltr" value={form.old_image_url} onChange={(e) => setForm({ ...form, old_image_url: e.target.value })} required />
            <label className="btn btn-outline btn-sm" style={{ width: 'fit-content', marginBlockStart: '0.35rem', cursor: 'pointer' }}>
              {ar ? '📤 رفع الصورة القديمة' : '📤 Upload ancienne'}
              <input type="file" accept="image/*" hidden onChange={async (e) => {
                const f = e.target.files?.[0]; if (!f) return;
                try { const u = await uploadImage(f); setForm((p) => ({ ...p, old_image_url: u.url })); onNotify(ar ? 'تم رفع الصورة القديمة' : 'Téléversé'); } catch (err) { onNotify(err instanceof Error ? err.message : 'Error', true); }
                e.target.value = '';
              }} />
            </label>
          </div>
          <div className="form-field">
            <label>{ar ? 'رابط/رفع الصورة الحديثة' : 'Photo récente'}</label>
            <input className="ltr" value={form.new_image_url} onChange={(e) => setForm({ ...form, new_image_url: e.target.value })} required />
            <label className="btn btn-outline btn-sm" style={{ width: 'fit-content', marginBlockStart: '0.35rem', cursor: 'pointer' }}>
              {ar ? '📤 رفع الصورة الحديثة' : '📤 Upload récente'}
              <input type="file" accept="image/*" hidden onChange={async (e) => {
                const f = e.target.files?.[0]; if (!f) return;
                try { const u = await uploadImage(f); setForm((p) => ({ ...p, new_image_url: u.url })); onNotify(ar ? 'تم رفع الصورة الحديثة' : 'Téléversé'); } catch (err) { onNotify(err instanceof Error ? err.message : 'Error', true); }
                e.target.value = '';
              }} />
            </label>
          </div>
          <div className="form-field">
            <label>{ar ? 'ربط بمعلم على الخريطة (اختياري)' : 'Lieu associé'}</label>
            <select value={form.place_id} onChange={(e) => setForm({ ...form, place_id: e.target.value })}>
              <option value="">{ar ? '— بدون ربط —' : '— Aucun —'}</option>
              {places.map((p) => <option key={p.id} value={p.id}>{ar ? p.name_ar : p.name_fr}</option>)}
            </select>
          </div>
          <div className="form-field"><label>{ar ? 'الترتيب' : 'Ordre'}</label><input type="number" value={form.sort_order} onChange={(e) => setForm({ ...form, sort_order: e.target.value })} /></div>
          <div className="form-field full"><label>{ar ? 'وصف المقارنة (عربي)' : 'Description (AR)'}</label><textarea rows={2} value={form.description_ar} onChange={(e) => setForm({ ...form, description_ar: e.target.value })} /></div>
          <div className="form-field full"><label>{ar ? 'وصف المقارنة (فرنسي)' : 'Description (FR)'}</label><textarea className="ltr" rows={2} value={form.description_fr} onChange={(e) => setForm({ ...form, description_fr: e.target.value })} /></div>
          <div className="form-footer form-field full">
            <button type="button" className="btn btn-outline" onClick={() => setEditing(null)}>{ar ? 'إلغاء' : 'Annuler'}</button>
            <button type="submit" className="btn btn-primary">{ar ? 'حفظ' : 'Enregistrer'}</button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
