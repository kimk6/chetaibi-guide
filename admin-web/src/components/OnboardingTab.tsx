import { useState, type ChangeEvent, type FormEvent } from 'react';
import {
  apiRequest,
  resolveMediaUrl,
  uploadImage,
  type OnboardingAccent,
  type OnboardingSlide,
} from '../api/client';
import { Modal } from './Modal';

interface Props {
  canEdit: boolean;
  items: OnboardingSlide[];
  onReload: () => Promise<void>;
  onNotify: (msg: string, isErr?: boolean) => void;
}

const ACCENT_META: Record<OnboardingAccent, { label: string; color: string; bg: string }> = {
  azure: { label: 'أزور المتوسط', color: '#00A8B5', bg: '#E0F7FA' },
  emerald: { label: 'أخضر إيدوغ', color: '#10B981', bg: '#D1FAE5' },
  coral: { label: 'مرجاني ساحلي', color: '#FF6B4A', bg: '#FFE4DD' },
  gold: { label: 'ذهبي رملي', color: '#D97706', bg: '#FEF3C7' },
};

const BUNDLED_IMAGES = [
  { key: 'chetaibi_hero_baie', label: 'خليج شطايبي' },
  { key: 'chetaibi_sables_dor', label: 'شاطئ الرمال الذهبية' },
  { key: 'chetaibi_fishing_port', label: 'ميناء الصيد' },
  { key: 'chetaibi_sainte_piastre', label: 'جزيرة سانت بييتر' },
  { key: 'chetaibi_tacatua_heritage', label: 'آثار تاكاتوا' },
  { key: 'chetaibi_cap_de_fer', label: 'رأس الحديد' },
];

const emptyForm = (nextOrder: number) => ({
  badge_ar: 'شطايبي · عنابة',
  title_ar: '',
  body_ar: '',
  image_url: '',
  image_key: 'chetaibi_hero_baie',
  accent_color: 'azure' as OnboardingAccent,
  sort_order: String(nextOrder),
  is_published: true,
});

export function OnboardingTab({ canEdit, items, onReload, onNotify }: Props) {
  const [modalOpen, setModalOpen] = useState(false);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [form, setForm] = useState(emptyForm(1));
  const [saving, setSaving] = useState(false);
  const [uploading, setUploading] = useState(false);
  const [previewIdx, setPreviewIdx] = useState(0);

  const sorted = [...items].sort((a, b) => a.sort_order - b.sort_order);
  const activePreview = sorted[Math.min(previewIdx, Math.max(0, sorted.length - 1))] || null;

  function openCreate() {
    setEditingId(null);
    const maxOrder = sorted.reduce((m, s) => Math.max(m, s.sort_order), 0);
    setForm(emptyForm(maxOrder + 1));
    setModalOpen(true);
  }

  function openEdit(slide: OnboardingSlide) {
    setEditingId(slide.id);
    setForm({
      badge_ar: slide.badge_ar || '',
      title_ar: slide.title_ar || '',
      body_ar: slide.body_ar || '',
      image_url: slide.image_url || '',
      image_key: slide.image_key || 'chetaibi_hero_baie',
      accent_color: slide.accent_color || 'azure',
      sort_order: String(slide.sort_order ?? 1),
      is_published: Boolean(slide.is_published),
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
      onNotify('تم رفع صورة شاشة البداية بنجاح');
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'تعذّر رفع الصورة', true);
    } finally {
      setUploading(false);
      e.target.value = '';
    }
  }

  async function handleSave(e: FormEvent) {
    e.preventDefault();
    setSaving(true);
    try {
      const payload = {
        badge_ar: form.badge_ar.trim(),
        badge_fr: form.badge_ar.trim(),
        title_ar: form.title_ar.trim(),
        title_fr: form.title_ar.trim(),
        body_ar: form.body_ar.trim(),
        body_fr: form.body_ar.trim(),
        image_url: form.image_url.trim(),
        image_key: form.image_key || 'chetaibi_hero_baie',
        accent_color: form.accent_color,
        sort_order: Number(form.sort_order) || 1,
        is_published: form.is_published,
      };
      if (editingId) {
        await apiRequest(`/admin/onboarding/${editingId}`, { method: 'PUT', body: JSON.stringify(payload) });
        onNotify('تم تحديث شريحة شاشة البداية');
      } else {
        await apiRequest('/admin/onboarding', { method: 'POST', body: JSON.stringify(payload) });
        onNotify('تمت إضافة شريحة جديدة إلى شاشة البداية');
      }
      setModalOpen(false);
      await onReload();
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'تعذّر حفظ الشريحة', true);
    } finally {
      setSaving(false);
    }
  }

  async function handleDelete(slide: OnboardingSlide) {
    if (!window.confirm(`حذف الشريحة «${slide.title_ar}»؟`)) return;
    try {
      await apiRequest(`/admin/onboarding/${slide.id}`, { method: 'DELETE' });
      onNotify('تم حذف الشريحة');
      await onReload();
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'تعذّر حذف الشريحة', true);
    }
  }

  const previewImg = activePreview
    ? resolveMediaUrl(activePreview.image_url, activePreview.image_key)
    : '';
  const previewAccent = activePreview ? ACCENT_META[activePreview.accent_color] || ACCENT_META.azure : ACCENT_META.azure;

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
      <div className="panel" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12 }}>
        <div>
          <h2 style={{ margin: 0 }}>تخصيص شاشة البداية (عند أول فتح للتطبيق)</h2>
          <p className="muted" style={{ margin: '4px 0 0' }}>
            تحكّم في الشرائح، الصور، العناوين، الشارات، الألوان، وترتيب الظهور. تظهر تلقائياً في التطبيق ويمكن معاينتها من الإعدادات.
          </p>
        </div>
        {canEdit && (
          <button type="button" className="btn btn-primary" onClick={openCreate}>
            + إضافة شريحة جديدة
          </button>
        )}
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(290px, 1fr))', gap: 18, alignItems: 'start' }}>
        {/* Live Mobile Mockup Preview */}
        <div className="panel" style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 12 }}>
          <strong style={{ fontSize: 14 }}>معاينة حيّة لشاشة الهاتف</strong>
          <div
            style={{
              width: 260,
              height: 500,
              borderRadius: 32,
              overflow: 'hidden',
              position: 'relative',
              background: '#06202B',
              boxShadow: '0 18px 40px rgba(8, 30, 42, 0.24)',
              border: '6px solid #0F2530',
            }}
          >
            {activePreview ? (
              <>
                <img
                  src={previewImg}
                  alt={activePreview.title_ar}
                  style={{ width: '100%', height: '100%', objectFit: 'cover', display: 'block' }}
                />
                <div
                  style={{
                    position: 'absolute',
                    inset: 0,
                    background: 'linear-gradient(180deg, rgba(4,24,34,0.28) 0%, rgba(4,24,34,0.18) 38%, rgba(4,24,34,0.88) 100%)',
                  }}
                />
                <div style={{ position: 'absolute', top: 14, left: 14, right: 14, display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                  <span style={{ background: 'rgba(255,255,255,0.22)', backdropFilter: 'blur(6px)', color: '#fff', fontSize: 11, fontWeight: 700, padding: '4px 10px', borderRadius: 999 }}>
                    العربية
                  </span>
                  <span style={{ color: 'rgba(255,255,255,0.9)', fontSize: 11, fontWeight: 600 }}>تخطي</span>
                </div>
                <div style={{ position: 'absolute', bottom: 20, left: 16, right: 16, display: 'flex', flexDirection: 'column', gap: 8, textAlign: 'right' }}>
                  {activePreview.badge_ar && (
                    <span style={{ alignSelf: 'flex-start', background: previewAccent.color, color: '#fff', fontSize: 11, fontWeight: 800, padding: '3px 10px', borderRadius: 999 }}>
                      {activePreview.badge_ar}
                    </span>
                  )}
                  <div style={{ color: '#fff', fontSize: 20, fontWeight: 900, lineHeight: 1.25 }}>
                    {activePreview.title_ar}
                  </div>
                  <div style={{ color: 'rgba(255,255,255,0.88)', fontSize: 12, lineHeight: 1.55 }}>
                    {activePreview.body_ar}
                  </div>
                  <div style={{ display: 'flex', gap: 5, justifyContent: 'center', margin: '4px 0' }}>
                    {sorted.map((s, idx) => (
                      <button
                        key={s.id}
                        type="button"
                        onClick={() => setPreviewIdx(idx)}
                        style={{
                          width: idx === previewIdx ? 22 : 7,
                          height: 7,
                          borderRadius: 999,
                          border: 'none',
                          cursor: 'pointer',
                          padding: 0,
                          background: idx === previewIdx ? previewAccent.color : 'rgba(255,255,255,0.45)',
                        }}
                      />
                    ))}
                  </div>
                  <div
                    style={{
                      background: previewAccent.color,
                      color: '#fff',
                      textAlign: 'center',
                      padding: '10px 14px',
                      borderRadius: 14,
                      fontWeight: 800,
                      fontSize: 13,
                    }}
                  >
                    {previewIdx >= sorted.length - 1 ? 'ابدأ الاستكشاف' : 'التالي'}
                  </div>
                </div>
              </>
            ) : (
              <div style={{ color: '#fff', height: '100%', display: 'flex', alignItems: 'center', justifyContent: 'center', padding: 20, textAlign: 'center' }}>
                لا توجد شرائح بعد. أضف أول شريحة لمعاينتها هنا.
              </div>
            )}
          </div>
          {sorted.length > 1 && (
            <div style={{ display: 'flex', gap: 8 }}>
              {sorted.map((s, idx) => (
                <button
                  key={s.id}
                  type="button"
                  className={idx === previewIdx ? 'btn btn-primary btn-sm' : 'btn btn-outline btn-sm'}
                  onClick={() => setPreviewIdx(idx)}
                >
                  شريحة {idx + 1}
                </button>
              ))}
            </div>
          )}
        </div>

        {/* Slides List */}
        <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
          {sorted.map((slide, idx) => {
            const acc = ACCENT_META[slide.accent_color] || ACCENT_META.azure;
            return (
              <div
                key={slide.id}
                className="panel"
                style={{
                  display: 'flex',
                  gap: 14,
                  alignItems: 'center',
                  border: idx === previewIdx ? `2px solid ${acc.color}` : undefined,
                  cursor: 'pointer',
                }}
                onClick={() => setPreviewIdx(idx)}
              >
                <img
                  src={resolveMediaUrl(slide.image_url, slide.image_key)}
                  alt={slide.title_ar}
                  style={{ width: 78, height: 108, objectFit: 'cover', borderRadius: 14, flexShrink: 0 }}
                />
                <div style={{ flex: 1, minWidth: 0, display: 'flex', flexDirection: 'column', gap: 5 }}>
                  <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', alignItems: 'center' }}>
                    <span style={{ background: acc.bg, color: acc.color, padding: '2px 9px', borderRadius: 999, fontSize: 11, fontWeight: 700 }}>
                      #{slide.sort_order} · {acc.label}
                    </span>
                    {!slide.is_published && (
                      <span style={{ background: '#fee2e2', color: '#b91c1c', padding: '2px 8px', borderRadius: 999, fontSize: 11, fontWeight: 700 }}>
                        مخفية
                      </span>
                    )}
                  </div>
                  <div style={{ fontWeight: 800, fontSize: 15 }}>{slide.title_ar}</div>
                  {slide.badge_ar && <div className="muted" style={{ fontSize: 12 }}>الشارة: {slide.badge_ar}</div>}
                  <div className="muted" style={{ fontSize: 13 }}>{slide.body_ar}</div>
                  {canEdit && (
                    <div style={{ display: 'flex', gap: 8, marginTop: 6 }} onClick={(e) => e.stopPropagation()}>
                      <button type="button" className="btn btn-outline btn-sm" onClick={() => openEdit(slide)}>
                        تعديل
                      </button>
                      <button type="button" className="btn btn-danger btn-sm" onClick={() => handleDelete(slide)}>
                        حذف
                      </button>
                    </div>
                  )}
                </div>
              </div>
            );
          })}
          {sorted.length === 0 && (
            <div className="panel muted" style={{ textAlign: 'center', padding: 32 }}>
              لا توجد شرائح مضافة بعد.
            </div>
          )}
        </div>
      </div>

      <Modal
        open={modalOpen}
        title={editingId ? 'تعديل شريحة شاشة البداية' : 'إضافة شريحة جديدة'}
        onClose={() => setModalOpen(false)}
      >
        <form onSubmit={handleSave} style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 120px', gap: 10 }}>
            <label className="field">
              <span>الشارة العلوية (اختياري)</span>
              <input
                value={form.badge_ar}
                onChange={(e) => setForm({ ...form, badge_ar: e.target.value })}
                placeholder="مثال: شطايبي · عنابة"
                maxLength={60}
              />
            </label>
            <label className="field">
              <span>الترتيب</span>
              <input
                type="number"
                min={0}
                max={100}
                value={form.sort_order}
                onChange={(e) => setForm({ ...form, sort_order: e.target.value })}
              />
            </label>
          </div>

          <label className="field">
            <span>العنوان الرئيسي *</span>
            <input
              required
              minLength={2}
              maxLength={120}
              value={form.title_ar}
              onChange={(e) => setForm({ ...form, title_ar: e.target.value })}
              placeholder="مثال: مرحباً بك في شطايبي"
            />
          </label>

          <label className="field">
            <span>النص التوضيحي</span>
            <textarea
              rows={3}
              maxLength={400}
              value={form.body_ar}
              onChange={(e) => setForm({ ...form, body_ar: e.target.value })}
              placeholder="وصف موجز وجذاب يظهر تحت العنوان..."
            />
          </label>

          <div className="field">
            <span>لون التمييز والزر</span>
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(2, 1fr)', gap: 8 }}>
              {(Object.keys(ACCENT_META) as OnboardingAccent[]).map((key) => {
                const m = ACCENT_META[key];
                const active = form.accent_color === key;
                return (
                  <button
                    key={key}
                    type="button"
                    onClick={() => setForm({ ...form, accent_color: key })}
                    style={{
                      display: 'flex',
                      alignItems: 'center',
                      gap: 8,
                      padding: '8px 12px',
                      borderRadius: 12,
                      cursor: 'pointer',
                      border: active ? `2px solid ${m.color}` : '1px solid #cbd5e1',
                      background: active ? m.bg : '#fff',
                      fontWeight: active ? 800 : 600,
                    }}
                  >
                    <span style={{ width: 16, height: 16, borderRadius: 999, background: m.color }} />
                    <span>{m.label}</span>
                  </button>
                );
              })}
            </div>
          </div>

          <div className="field">
            <span>صورة الخلفية (رفع صورة مخصصة أو اختيار صورة جاهزة)</span>
            <div style={{ display: 'flex', gap: 10, alignItems: 'center', flexWrap: 'wrap' }}>
              <label className="btn btn-outline btn-sm" style={{ cursor: uploading ? 'wait' : 'pointer' }}>
                {uploading ? 'جاري الرفع...' : '📤 رفع صورة من الجهاز'}
                <input type="file" accept="image/jpeg,image/png,image/webp,image/gif" hidden disabled={uploading} onChange={handleFileUpload} />
              </label>
              {form.image_url && (
                <button
                  type="button"
                  className="btn btn-outline btn-sm"
                  onClick={() => setForm({ ...form, image_url: '' })}
                >
                  استخدام الصورة الجاهزة بدلاً منها
                </button>
              )}
            </div>
            <select
              value={form.image_key}
              onChange={(e) => setForm({ ...form, image_key: e.target.value })}
              style={{ marginTop: 6 }}
            >
              {BUNDLED_IMAGES.map((img) => (
                <option key={img.key} value={img.key}>
                  {img.label}
                </option>
              ))}
            </select>
            <img
              src={resolveMediaUrl(form.image_url, form.image_key)}
              alt="preview"
              style={{ width: '100%', height: 140, objectFit: 'cover', borderRadius: 12, marginTop: 8 }}
            />
          </div>

          <label style={{ display: 'flex', alignItems: 'center', gap: 8, cursor: 'pointer' }}>
            <input
              type="checkbox"
              checked={form.is_published}
              onChange={(e) => setForm({ ...form, is_published: e.target.checked })}
            />
            <span>إظهار الشريحة في شاشة البداية بالتطبيق</span>
          </label>

          <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 8, marginTop: 8 }}>
            <button type="button" className="btn btn-outline" onClick={() => setModalOpen(false)}>
              إلغاء
            </button>
            <button type="submit" className="btn btn-primary" disabled={saving || uploading}>
              {saving ? 'جاري الحفظ...' : editingId ? 'حفظ التعديلات' : 'إضافة الشريحة'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
