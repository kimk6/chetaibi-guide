import { useState, type ChangeEvent, type FormEvent } from 'react';
import {
  apiRequest,
  resolveMediaUrl,
  uploadImage,
  type ItineraryItem,
  type ItineraryStop,
  type Place,
} from '../api/client';
import { Modal } from './Modal';

interface Props {
  canEdit: boolean;
  items: ItineraryItem[];
  places: Place[];
  onReload: () => Promise<void>;
  onNotify: (msg: string, isErr?: boolean) => void;
}

const DIFF_META: Record<string, { label: string; bg: string; color: string }> = {
  easy: { label: 'سهل', bg: '#d1fae5', color: '#047857' },
  moderate: { label: 'متوسط', bg: '#fef3c7', color: '#b45309' },
  rugged: { label: 'وعر', bg: '#fee2e2', color: '#b91c1c' },
};

const BUNDLED_IMAGES = [
  { key: 'chetaibi_sables_dor', label: 'شاطئ الرمال الذهبية' },
  { key: 'chetaibi_hero_baie', label: 'خليج شطايبي' },
  { key: 'chetaibi_cap_de_fer', label: 'رأس الحديد' },
  { key: 'chetaibi_sainte_piastre', label: 'جزيرة سانت بييتر' },
  { key: 'chetaibi_fishing_port', label: 'ميناء الصيد' },
  { key: 'chetaibi_tacatua_heritage', label: 'آثار تاكاتوا' },
];

interface DraftStop {
  place_id: string;
  note_ar: string;
}

const emptyForm = (defaultPlaceId: string) => ({
  title_ar: '',
  summary_ar: '',
  distance_km: '4.5',
  duration_minutes: '120',
  difficulty: 'easy' as 'easy' | 'moderate' | 'rugged',
  image_key: 'chetaibi_sables_dor',
  image_url: '',
  is_published: true,
  stops: defaultPlaceId ? [{ place_id: defaultPlaceId, note_ar: '' }] : ([] as DraftStop[]),
});

export function ItinerariesTab({ canEdit, items, places, onReload, onNotify }: Props) {
  const [modalOpen, setModalOpen] = useState(false);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [form, setForm] = useState(emptyForm(places[0]?.id || ''));
  const [saving, setSaving] = useState(false);
  const [uploading, setUploading] = useState(false);

  const placeName = (id: string) => places.find((p) => p.id === id)?.name_ar || id;

  function openCreate() {
    setEditingId(null);
    setForm(emptyForm(places[0]?.id || ''));
    setModalOpen(true);
  }

  function openEdit(itn: ItineraryItem) {
    setEditingId(itn.id);
    const orderedStops = [...(itn.stops || [])]
      .sort((a, b) => a.stop_order - b.stop_order)
      .map((s) => ({ place_id: s.place_id, note_ar: s.note_ar || '' }));
    setForm({
      title_ar: itn.title_ar || '',
      summary_ar: itn.summary_ar || '',
      distance_km: String(itn.distance_km ?? 1),
      duration_minutes: String(itn.duration_minutes ?? 60),
      difficulty: itn.difficulty || 'easy',
      image_key: itn.image_key || 'chetaibi_sables_dor',
      image_url: itn.image_url || '',
      is_published: itn.is_published !== false,
      stops: orderedStops.length > 0 ? orderedStops : places[0] ? [{ place_id: places[0].id, note_ar: '' }] : [],
    });
    setModalOpen(true);
  }

  async function handleFileUpload(e: ChangeEvent<HTMLInputElement>) {
    const file = e.target.files?.[0];
    if (!file) return;
    setUploading(true);
    try {
      const res = await uploadImage(file);
      setForm((prev) => ({ ...prev, image_url: res.url }));
      onNotify('تم رفع صورة غلاف المسار بنجاح');
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'تعذّر رفع الصورة', true);
    } finally {
      setUploading(false);
      e.target.value = '';
    }
  }

  function addStop() {
    const fallback = places[0]?.id || '';
    if (!fallback) return;
    setForm((prev) => ({ ...prev, stops: [...prev.stops, { place_id: fallback, note_ar: '' }] }));
  }

  function removeStop(idx: number) {
    setForm((prev) => ({ ...prev, stops: prev.stops.filter((_, i) => i !== idx) }));
  }

  function moveStop(idx: number, dir: -1 | 1) {
    setForm((prev) => {
      const target = idx + dir;
      if (target < 0 || target >= prev.stops.length) return prev;
      const next = [...prev.stops];
      const tmp = next[idx];
      next[idx] = next[target];
      next[target] = tmp;
      return { ...prev, stops: next };
    });
  }

  async function handleSave(e: FormEvent) {
    e.preventDefault();
    if (form.stops.length === 0) {
      onNotify('أضف محطة واحدة على الأقل داخل المسار السياحي', true);
      return;
    }
    setSaving(true);
    try {
      const stopsPayload: ItineraryStop[] = form.stops.map((s, idx) => ({
        place_id: s.place_id,
        stop_order: idx + 1,
        note_ar: s.note_ar.trim(),
        note_fr: s.note_ar.trim(),
      }));
      const payload = {
        title_ar: form.title_ar.trim(),
        title_fr: form.title_ar.trim(),
        summary_ar: form.summary_ar.trim(),
        summary_fr: form.summary_ar.trim(),
        distance_km: Math.max(0.1, Number(form.distance_km) || 1),
        duration_minutes: Math.max(10, Math.round(Number(form.duration_minutes) || 60)),
        difficulty: form.difficulty,
        image_key: form.image_key || 'chetaibi_sables_dor',
        image_url: form.image_url.trim(),
        is_published: form.is_published,
        stops: stopsPayload,
      };
      if (editingId) {
        await apiRequest(`/admin/itineraries/${editingId}`, { method: 'PUT', body: JSON.stringify(payload) });
        onNotify('تم تحديث المسار السياحي ومحطاته بنجاح');
      } else {
        await apiRequest('/admin/itineraries', { method: 'POST', body: JSON.stringify(payload) });
        onNotify('تمت إضافة المسار السياحي الجديد بنجاح');
      }
      setModalOpen(false);
      await onReload();
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'تعذّر حفظ المسار', true);
    } finally {
      setSaving(false);
    }
  }

  async function handleDelete(itn: ItineraryItem) {
    if (!window.confirm(`حذف المسار «${itn.title_ar}»؟`)) return;
    try {
      await apiRequest(`/admin/itineraries/${itn.id}`, { method: 'DELETE' });
      onNotify('تم حذف المسار السياحي');
      await onReload();
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'تعذّر الحذف', true);
    }
  }

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
      <div className="panel" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12 }}>
        <div>
          <h2 style={{ margin: 0 }}>إدارة المسارات السياحية ({items.length})</h2>
          <p className="muted" style={{ margin: '4px 0 0' }}>
            أضف مسارات سياحية حقيقية، عدّل تفاصيلها، واربط محطاتها بالأماكن والشواطئ بالترتيب الذي تريده.
          </p>
        </div>
        {canEdit && (
          <button type="button" className="btn btn-primary" onClick={openCreate}>
            + إضافة مسار سياحي
          </button>
        )}
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(300px, 1fr))', gap: 16 }}>
        {items.map((itn) => {
          const dm = DIFF_META[itn.difficulty] || DIFF_META.easy;
          const orderedStops = [...(itn.stops || [])].sort((a, b) => a.stop_order - b.stop_order);
          return (
            <div key={itn.id} className="panel" style={{ padding: 0, overflow: 'hidden', display: 'flex', flexDirection: 'column' }}>
              <div style={{ position: 'relative', height: 148 }}>
                <img
                  src={resolveMediaUrl(itn.image_url, itn.image_key)}
                  alt={itn.title_ar}
                  style={{ width: '100%', height: '100%', objectFit: 'cover', display: 'block' }}
                />
                <div style={{ position: 'absolute', top: 10, right: 10, display: 'flex', gap: 6 }}>
                  <span style={{ background: dm.bg, color: dm.color, fontSize: 11, fontWeight: 800, padding: '3px 10px', borderRadius: 999 }}>
                    {dm.label}
                  </span>
                  {itn.is_published === false && (
                    <span style={{ background: '#fee2e2', color: '#b91c1c', fontSize: 11, fontWeight: 800, padding: '3px 9px', borderRadius: 999 }}>
                      مخفي
                    </span>
                  )}
                </div>
              </div>
              <div style={{ padding: 14, display: 'flex', flexDirection: 'column', gap: 8, flex: 1 }}>
                <h3 style={{ margin: 0, fontSize: 16 }}>{itn.title_ar}</h3>
                <p className="muted" style={{ margin: 0, fontSize: 13 }}>{itn.summary_ar}</p>
                <div style={{ display: 'flex', gap: 10, fontSize: 12, fontWeight: 700, color: '#0369a1' }}>
                  <span>{itn.distance_km} كم</span>
                  <span>·</span>
                  <span>{itn.duration_minutes} دقيقة</span>
                  <span>·</span>
                  <span>{orderedStops.length} محطات</span>
                </div>
                {orderedStops.length > 0 && (
                  <div style={{ display: 'flex', flexDirection: 'column', gap: 4, background: '#f8fafc', borderRadius: 10, padding: 8 }}>
                    {orderedStops.slice(0, 4).map((st, idx) => (
                      <div key={`${itn.id}-${idx}`} style={{ fontSize: 12, display: 'flex', gap: 6, alignItems: 'center' }}>
                        <span style={{ width: 18, height: 18, borderRadius: 999, background: '#007A8C', color: '#fff', display: 'inline-flex', alignItems: 'center', justifyContent: 'center', fontSize: 10, fontWeight: 700, flexShrink: 0 }}>
                          {idx + 1}
                        </span>
                        <span style={{ whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>{placeName(st.place_id)}</span>
                      </div>
                    ))}
                    {orderedStops.length > 4 && (
                      <span className="muted" style={{ fontSize: 11 }}>+ {orderedStops.length - 4} محطات أخرى</span>
                    )}
                  </div>
                )}
                {canEdit && (
                  <div style={{ display: 'flex', gap: 8, marginTop: 'auto', paddingTop: 6 }}>
                    <button type="button" className="btn btn-outline btn-sm" onClick={() => openEdit(itn)}>
                      تعديل
                    </button>
                    <button type="button" className="btn btn-danger btn-sm" onClick={() => handleDelete(itn)}>
                      حذف
                    </button>
                  </div>
                )}
              </div>
            </div>
          );
        })}
      </div>

      <Modal
        open={modalOpen}
        title={editingId ? 'تعديل المسار السياحي' : 'إضافة مسار سياحي جديد'}
        onClose={() => setModalOpen(false)}
      >
        <form onSubmit={handleSave} style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
          <label className="field">
            <span>عنوان المسار *</span>
            <input
              required
              minLength={3}
              maxLength={160}
              value={form.title_ar}
              onChange={(e) => setForm({ ...form, title_ar: e.target.value })}
              placeholder="مثال: جولة بين الشواطئ الذهبية والميناء"
            />
          </label>

          <label className="field">
            <span>وصف مختصر للمسار *</span>
            <textarea
              required
              rows={2}
              minLength={5}
              maxLength={500}
              value={form.summary_ar}
              onChange={(e) => setForm({ ...form, summary_ar: e.target.value })}
              placeholder="اشرح فكرة المسار لمن يناسبه..."
            />
          </label>

          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 8 }}>
            <label className="field">
              <span>المسافة (كم) *</span>
              <input
                type="number"
                step="0.1"
                min="0.1"
                max="300"
                required
                value={form.distance_km}
                onChange={(e) => setForm({ ...form, distance_km: e.target.value })}
              />
            </label>
            <label className="field">
              <span>المدة (دقيقة) *</span>
              <input
                type="number"
                step="5"
                min="10"
                max="2880"
                required
                value={form.duration_minutes}
                onChange={(e) => setForm({ ...form, duration_minutes: e.target.value })}
              />
            </label>
            <label className="field">
              <span>مستوى الصعوبة</span>
              <select
                value={form.difficulty}
                onChange={(e) => setForm({ ...form, difficulty: e.target.value as 'easy' | 'moderate' | 'rugged' })}
              >
                <option value="easy">سهل</option>
                <option value="moderate">متوسط</option>
                <option value="rugged">وعر</option>
              </select>
            </label>
          </div>

          <div className="field">
            <span>صورة الغلاف</span>
            <div style={{ display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap' }}>
              <label className="btn btn-outline btn-sm" style={{ cursor: uploading ? 'wait' : 'pointer' }}>
                {uploading ? 'جاري الرفع...' : '📤 رفع صورة غلاف'}
                <input type="file" accept="image/jpeg,image/png,image/webp,image/gif" hidden disabled={uploading} onChange={handleFileUpload} />
              </label>
              {form.image_url && (
                <button type="button" className="btn btn-outline btn-sm" onClick={() => setForm({ ...form, image_url: '' })}>
                  العودة للصورة الجاهزة
                </button>
              )}
            </div>
            <select
              value={form.image_key}
              onChange={(e) => setForm({ ...form, image_key: e.target.value })}
              style={{ marginTop: 6 }}
            >
              {BUNDLED_IMAGES.map((img) => (
                <option key={img.key} value={img.key}>{img.label}</option>
              ))}
            </select>
            <img
              src={resolveMediaUrl(form.image_url, form.image_key)}
              alt="preview"
              style={{ width: '100%', height: 110, objectFit: 'cover', borderRadius: 10, marginTop: 6 }}
            />
          </div>

          {/* Interactive Stops Builder */}
          <div className="field">
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 4 }}>
              <span>محطات المسار ({form.stops.length})</span>
              <button type="button" className="btn btn-outline btn-sm" onClick={addStop}>
                + إضافة محطة
              </button>
            </div>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
              {form.stops.map((st, idx) => (
                <div key={idx} style={{ background: '#f8fafc', border: '1px solid #e2e8f0', borderRadius: 12, padding: 10, display: 'flex', flexDirection: 'column', gap: 6 }}>
                  <div style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                    <strong style={{ minWidth: 22, textAlign: 'center' }}>{idx + 1}.</strong>
                    <select
                      value={st.place_id}
                      onChange={(e) => {
                        const val = e.target.value;
                        setForm((prev) => ({
                          ...prev,
                          stops: prev.stops.map((row, i) => (i === idx ? { ...row, place_id: val } : row)),
                        }));
                      }}
                      style={{ flex: 1 }}
                    >
                      {places.map((p) => (
                        <option key={p.id} value={p.id}>{p.name_ar}</option>
                      ))}
                    </select>
                    <button type="button" className="btn btn-outline btn-sm" disabled={idx === 0} onClick={() => moveStop(idx, -1)}>↑</button>
                    <button type="button" className="btn btn-outline btn-sm" disabled={idx === form.stops.length - 1} onClick={() => moveStop(idx, 1)}>↓</button>
                    <button type="button" className="btn btn-danger btn-sm" onClick={() => removeStop(idx)}>×</button>
                  </div>
                  <input
                    value={st.note_ar}
                    placeholder="ملاحظة اختيارية لهذه المحطة (مثال: أفضل وقت للزيارة صباحاً)"
                    maxLength={300}
                    onChange={(e) => {
                      const val = e.target.value;
                      setForm((prev) => ({
                        ...prev,
                        stops: prev.stops.map((row, i) => (i === idx ? { ...row, note_ar: val } : row)),
                      }));
                    }}
                  />
                </div>
              ))}
            </div>
          </div>

          <label style={{ display: 'flex', alignItems: 'center', gap: 8, cursor: 'pointer' }}>
            <input
              type="checkbox"
              checked={form.is_published}
              onChange={(e) => setForm({ ...form, is_published: e.target.checked })}
            />
            <span>نشر المسار في التطبيق</span>
          </label>

          <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 8, marginTop: 8 }}>
            <button type="button" className="btn btn-outline" onClick={() => setModalOpen(false)}>إلغاء</button>
            <button type="submit" className="btn btn-primary" disabled={saving || uploading}>
              {saving ? 'جاري الحفظ...' : editingId ? 'حفظ التعديلات' : 'إضافة المسار'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
