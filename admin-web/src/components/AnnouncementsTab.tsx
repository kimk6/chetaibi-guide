import { useEffect, useState, type FormEvent } from 'react';
import {
  apiRequest,
  resolveMediaUrl,
  uploadImage,
  type AnnouncementItem,
  type AnnouncementKind,
} from '../api/client';
import { Modal } from './Modal';

interface Props {
  canEdit: boolean;
  items: AnnouncementItem[];
  onReload: () => Promise<void>;
  onNotify: (msg: string, isErr?: boolean) => void;
}

const KIND_META: Record<
  AnnouncementKind,
  { label: string; hint: string; bg: string; ring: string; badgeBg: string; color: string }
> = {
  announcement: {
    label: 'إعلان',
    hint: 'إعلان رسمي أو بلاغ بلدي',
    bg: 'linear-gradient(135deg, #00A8B5, #006D77)',
    ring: 'linear-gradient(135deg, #00D2D3, #0096C7, #FFB703)',
    badgeBg: '#00A8B5',
    color: '#007A8C',
  },
  auction: {
    label: 'مزايدة',
    hint: 'مزايدة علنية أو كراء أملاك',
    bg: 'linear-gradient(135deg, #F59E0B, #D97706)',
    ring: 'linear-gradient(135deg, #FFD166, #F59E0B, #EF4444)',
    badgeBg: '#D97706',
    color: '#B45309',
  },
  tender: {
    label: 'استشارة (صفقة عمومية)',
    hint: 'استشارة أو إعلان عن صفقة عمومية',
    bg: 'linear-gradient(135deg, #6366F1, #4338CA)',
    ring: 'linear-gradient(135deg, #818CF8, #4F46E5, #00D2D3)',
    badgeBg: '#4F46E5',
    color: '#4338CA',
  },
  invitation: {
    label: 'دعوة',
    hint: 'دعوة لحضور مناسبة أو لقاء',
    bg: 'linear-gradient(135deg, #FF6B4A, #E11D48)',
    ring: 'linear-gradient(135deg, #FF8A5B, #E11D48, #FFD166)',
    badgeBg: '#E11D48',
    color: '#BE123C',
  },
};

function KindIcon({ kind, size = 26 }: { kind: AnnouncementKind; size?: number }) {
  if (kind === 'auction') {
    return (
      <svg width={size} height={size} viewBox="0 0 24 24" fill="none">
        <rect x="6" y="4" width="12" height="5" rx="1.5" transform="rotate(-35 12 6.5)" fill="#FFF8DC" />
        <path d="M11 10.5l6.5 6.5" stroke="#FFFFFF" strokeWidth="2.5" strokeLinecap="round" />
        <rect x="4" y="18.5" width="11" height="2.6" rx="1.3" fill="#FFF8DC" />
      </svg>
    );
  }
  if (kind === 'tender') {
    return (
      <svg width={size} height={size} viewBox="0 0 24 24" fill="none">
        <rect x="5" y="3.5" width="14" height="17" rx="2.5" fill="#E0E7FF" />
        <path d="M8.5 8.5h7M8.5 12h7M8.5 15.5h4" stroke="#4338CA" strokeWidth="2" strokeLinecap="round" />
        <circle cx="17" cy="17.5" r="4" fill="#FFD166" />
        <path d="M15.6 17.5l1 1 2-2.2" stroke="#1E1B4B" strokeWidth="1.6" strokeLinecap="round" strokeLinejoin="round" />
      </svg>
    );
  }
  if (kind === 'invitation') {
    return (
      <svg width={size} height={size} viewBox="0 0 24 24" fill="none">
        <rect x="3" y="6" width="18" height="13" rx="2.5" fill="#FFE4E6" />
        <path d="M4 7.5l8 6 8-6" stroke="#BE123C" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" />
        <circle cx="18.5" cy="6" r="3" fill="#FFD166" />
      </svg>
    );
  }
  return (
    <svg width={size} height={size} viewBox="0 0 24 24" fill="none">
      <path d="M4 10.5v3a1.5 1.5 0 0 0 1.5 1.5H8l7.5 4.2V4.8L8 9H5.5A1.5 1.5 0 0 0 4 10.5Z" fill="#FFF3B0" />
      <path d="M18.2 8.5c1.5 1.8 1.5 5.2 0 7" stroke="#FFFFFF" strokeWidth="2.2" strokeLinecap="round" />
    </svg>
  );
}

const emptyForm = () => ({
  title_ar: '',
  kind: 'announcement' as AnnouncementKind,
  image_url: '',
  starts_at: '',
  ends_at: '',
  sort_order: '10',
  is_published: true,
});

export function AnnouncementsTab({ canEdit, items, onReload, onNotify }: Props) {
  const [modalOpen, setModalOpen] = useState(false);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [form, setForm] = useState(emptyForm());
  const [saving, setSaving] = useState(false);
  const [uploading, setUploading] = useState(false);
  const [posterPreview, setPosterPreview] = useState<string | null>(null);

  useEffect(() => {
    if (!posterPreview) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') setPosterPreview(null);
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [posterPreview]);

  function openCreate() {
    setEditingId(null);
    setForm(emptyForm());
    setModalOpen(true);
  }

  function openEdit(item: AnnouncementItem) {
    setEditingId(item.id);
    setForm({
      title_ar: item.title_ar,
      kind: item.kind || 'announcement',
      image_url: item.image_url || '',
      starts_at: item.starts_at || '',
      ends_at: item.ends_at || '',
      sort_order: String(item.sort_order ?? 10),
      is_published: Boolean(item.is_published),
    });
    setModalOpen(true);
  }

  async function handleFileChange(file: File | null) {
    if (!file) return;
    setUploading(true);
    try {
      const up = await uploadImage(file);
      setForm((f) => ({ ...f, image_url: up.url }));
      onNotify('تم رفع صورة الإعلان بنجاح');
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'فشل رفع صورة الإعلان', true);
    } finally {
      setUploading(false);
    }
  }

  async function handleSave(e: FormEvent) {
    e.preventDefault();
    if (!form.image_url.trim()) {
      onNotify('يُرجى رفع صورة الإعلان أولاً حتى تظهر للمواطنين عند الضغط على الحلقة', true);
      return;
    }
    setSaving(true);
    try {
      const payload = {
        title_ar: form.title_ar.trim(),
        title_fr: form.title_ar.trim(),
        kind: form.kind,
        image_url: form.image_url.trim(),
        starts_at: form.starts_at.trim() || null,
        ends_at: form.ends_at.trim() || null,
        sort_order: Number(form.sort_order) || 0,
        is_published: form.is_published,
      };
      if (editingId) {
        await apiRequest(`/admin/announcements/${editingId}`, {
          method: 'PUT',
          body: JSON.stringify(payload),
        });
        onNotify('تم تحديث الإعلان بنجاح');
      } else {
        await apiRequest('/admin/announcements', {
          method: 'POST',
          body: JSON.stringify(payload),
        });
        onNotify('تم نشر الإعلان بنجاح');
      }
      setModalOpen(false);
      await onReload();
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'تعذّر حفظ الإعلان', true);
    } finally {
      setSaving(false);
    }
  }

  async function handleTogglePublish(item: AnnouncementItem) {
    try {
      await apiRequest(`/admin/announcements/${item.id}`, {
        method: 'PUT',
        body: JSON.stringify({
          title_ar: item.title_ar,
          title_fr: item.title_fr || item.title_ar,
          kind: item.kind,
          image_url: item.image_url,
          starts_at: item.starts_at || null,
          ends_at: item.ends_at || null,
          sort_order: item.sort_order,
          is_published: !item.is_published,
        }),
      });
      await onReload();
      onNotify(!item.is_published ? 'تم تفعيل ظهور الإعلان' : 'تم إخفاء الإعلان');
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'تعذّر التحديث', true);
    }
  }

  async function handleDelete(item: AnnouncementItem) {
    if (!window.confirm(`هل تريد حذف الإعلان «${item.title_ar}»؟`)) return;
    try {
      await apiRequest(`/admin/announcements/${item.id}`, { method: 'DELETE' });
      await onReload();
      onNotify('تم حذف الإعلان');
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'تعذّر الحذف', true);
    }
  }

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      <div className="panel" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12 }}>
        <div>
          <h2 style={{ margin: 0 }}>إعلانات البلدية (Stories مصوّرة)</h2>
          <p className="muted" style={{ margin: '4px 0 0' }}>
            تظهر في أعلى الصفحة الرئيسية للتطبيق كحلقات بأيقونة ذكية. عند ضغط المواطن عليها تُعرض <strong>صورة الإعلان فقط بدون نص</strong>.
          </p>
        </div>
        {canEdit && (
          <button type="button" className="btn btn-primary" onClick={openCreate}>
            + إضافة إعلان مصوّر
          </button>
        )}
      </div>

      {/* Live Story Ring Preview Strip */}
      {items.length > 0 && (
        <div className="panel">
          <div style={{ fontWeight: 700, marginBottom: 10, fontSize: 14 }}>معاينة شكل الحلقات في التطبيق (اضغط لمعاينة الملصق فقط):</div>
          <div style={{ display: 'flex', gap: 16, overflowX: 'auto', paddingBottom: 6 }}>
            {items.map((item) => {
              const meta = KIND_META[item.kind] || KIND_META.announcement;
              return (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => item.image_url && setPosterPreview(item.image_url)}
                  style={{
                    background: 'none',
                    border: 'none',
                    padding: 0,
                    cursor: 'pointer',
                    display: 'flex',
                    flexDirection: 'column',
                    alignItems: 'center',
                    gap: 6,
                    width: 82,
                    flexShrink: 0,
                    opacity: item.is_published ? 1 : 0.45,
                  }}
                >
                  <span style={{ padding: 3, borderRadius: '50%', background: meta.ring, display: 'inline-flex' }}>
                    <span
                      style={{
                        width: 60,
                        height: 60,
                        borderRadius: '50%',
                        border: '3px solid #fff',
                        background: meta.bg,
                        display: 'grid',
                        placeItems: 'center',
                      }}
                    >
                      <KindIcon kind={item.kind || 'announcement'} size={28} />
                    </span>
                  </span>
                  <span style={{ fontSize: 12, fontWeight: 700, color: 'var(--ink)', textAlign: 'center', lineHeight: 1.25 }}>
                    {item.title_ar}
                  </span>
                </button>
              );
            })}
          </div>
        </div>
      )}

      {items.length === 0 ? (
        <div className="panel" style={{ textAlign: 'center', padding: '42px 20px' }}>
          <p className="muted" style={{ margin: '0 0 12px', fontSize: 15 }}>لا توجد إعلانات بلدية منشورة حالياً.</p>
          {canEdit && (
            <button type="button" className="btn btn-primary" onClick={openCreate}>
              + نشر أول إعلان بلدي
            </button>
          )}
        </div>
      ) : (
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(280px, 1fr))', gap: 16 }}>
          {items.map((item) => {
            const meta = KIND_META[item.kind] || KIND_META.announcement;
            return (
              <div key={item.id} className="panel" style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
                <div style={{ position: 'relative', borderRadius: 14, overflow: 'hidden', background: '#0b1f2a', aspectRatio: '4 / 3' }}>
                  {item.image_url ? (
                    <img
                      src={resolveMediaUrl(item.image_url)}
                      alt={item.title_ar}
                      onClick={() => setPosterPreview(item.image_url)}
                      style={{ width: '100%', height: '100%', objectFit: 'cover', display: 'block', cursor: 'zoom-in' }}
                    />
                  ) : (
                    <div style={{ width: '100%', height: '100%', display: 'grid', placeItems: 'center', color: '#fff', fontSize: 13 }}>
                      بدون صورة
                    </div>
                  )}
                  <span
                    style={{
                      position: 'absolute',
                      top: 10,
                      right: 10,
                      background: meta.badgeBg,
                      color: '#fff',
                      padding: '4px 10px',
                      borderRadius: 999,
                      fontSize: 12,
                      fontWeight: 700,
                      display: 'inline-flex',
                      alignItems: 'center',
                      gap: 5,
                    }}
                  >
                    <KindIcon kind={item.kind || 'announcement'} size={15} />
                    {meta.label}
                  </span>
                </div>

                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8 }}>
                  <strong style={{ fontSize: 15 }}>{item.title_ar}</strong>
                  <span className={`badge ${item.is_published ? 'badge-ok' : 'badge-warn'}`}>
                    {item.is_published ? 'ظاهر' : 'مخفي'}
                  </span>
                </div>

                {(item.starts_at || item.ends_at) && (
                  <div className="muted" style={{ fontSize: 12 }}>
                    الفترة: <span className="ltr">{item.starts_at || 'الآن'}</span> ← <span className="ltr">{item.ends_at || 'مفتوح'}</span>
                  </div>
                )}

                {canEdit && (
                  <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginTop: 'auto' }}>
                    <button type="button" className="btn btn-sm" onClick={() => openEdit(item)}>تعديل</button>
                    <button type="button" className="btn btn-sm" onClick={() => handleTogglePublish(item)}>
                      {item.is_published ? 'إخفاء' : 'نشر'}
                    </button>
                    <button type="button" className="btn btn-sm btn-danger" onClick={() => handleDelete(item)}>حذف</button>
                  </div>
                )}
              </div>
            );
          })}
        </div>
      )}

      {/* Create / Edit Modal */}
      {modalOpen && (
        <Modal open={modalOpen} title={editingId ? 'تعديل الإعلان البلدي' : 'إضافة إعلان بلدي جديد'} onClose={() => setModalOpen(false)}>
          <form onSubmit={handleSave} className="form-grid" style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
            <label className="field">
              <span>عنوان مختصر يظهر أسفل الحلقة فقط (2–60 حرفاً)</span>
              <input
                type="text"
                required
                minLength={2}
                maxLength={60}
                placeholder="مثال: مزايدة كراء الشاطئ / إعلان هام"
                value={form.title_ar}
                onChange={(e) => setForm((f) => ({ ...f, title_ar: e.target.value }))}
              />
            </label>

            <div className="field">
              <span>اختر نوع الإعلان والأيقونة الذكية</span>
              <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(140px, 1fr))', gap: 10 }}>
                {(Object.keys(KIND_META) as AnnouncementKind[]).map((k) => {
                  const m = KIND_META[k];
                  const active = form.kind === k;
                  return (
                    <button
                      key={k}
                      type="button"
                      onClick={() => setForm((f) => ({ ...f, kind: k }))}
                      style={{
                        border: active ? `2.5px solid ${m.badgeBg}` : '1.5px solid var(--border)',
                        background: active ? '#f0fdfa' : '#fff',
                        borderRadius: 14,
                        padding: '10px 8px',
                        cursor: 'pointer',
                        display: 'flex',
                        flexDirection: 'column',
                        alignItems: 'center',
                        gap: 6,
                        textAlign: 'center',
                      }}
                    >
                      <span
                        style={{
                          width: 44,
                          height: 44,
                          borderRadius: '50%',
                          background: m.bg,
                          display: 'grid',
                          placeItems: 'center',
                        }}
                      >
                        <KindIcon kind={k} size={24} />
                      </span>
                      <strong style={{ fontSize: 13, color: m.color }}>{m.label}</strong>
                    </button>
                  );
                })}
              </div>
            </div>

            <div className="field">
              <span>صورة ملصق الإعلان (تُعرض وحدها بدون أي نص عند الضغط)</span>
              <input
                type="file"
                accept="image/jpeg,image/png,image/webp,image/gif"
                disabled={uploading}
                onChange={(e) => handleFileChange(e.target.files?.[0] || null)}
              />
              {uploading && <small className="muted">جاري رفع الصورة إلى الخادم...</small>}
              {form.image_url && (
                <div style={{ marginTop: 8, borderRadius: 12, overflow: 'hidden', border: '1px solid var(--border)', maxHeight: 240, display: 'flex', justifyContent: 'center', background: '#0b1f2a' }}>
                  <img src={resolveMediaUrl(form.image_url)} alt="معاينة الإعلان" style={{ maxHeight: 240, maxWidth: '100%', objectFit: 'contain' }} />
                </div>
              )}
            </div>

            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10 }}>
              <label className="field">
                <span>تاريخ البدء (اختياري)</span>
                <input
                  type="date"
                  value={form.starts_at}
                  onChange={(e) => setForm((f) => ({ ...f, starts_at: e.target.value }))}
                />
              </label>
              <label className="field">
                <span>تاريخ الانتهاء (اختياري)</span>
                <input
                  type="date"
                  value={form.ends_at}
                  onChange={(e) => setForm((f) => ({ ...f, ends_at: e.target.value }))}
                />
              </label>
            </div>

            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10, alignItems: 'center' }}>
              <label className="field">
                <span>أولوية الظهور (الأكبر أولاً)</span>
                <input
                  type="number"
                  min={0}
                  max={500}
                  value={form.sort_order}
                  onChange={(e) => setForm((f) => ({ ...f, sort_order: e.target.value }))}
                />
              </label>
              <label style={{ display: 'flex', alignItems: 'center', gap: 8, fontWeight: 600, cursor: 'pointer', marginTop: 18 }}>
                <input
                  type="checkbox"
                  checked={form.is_published}
                  onChange={(e) => setForm((f) => ({ ...f, is_published: e.target.checked }))}
                />
                نشر مباشر في التطبيق
              </label>
            </div>

            <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 8, marginTop: 6 }}>
              <button type="button" className="btn" onClick={() => setModalOpen(false)}>إلغاء</button>
              <button type="submit" className="btn btn-primary" disabled={saving || uploading}>
                {saving ? 'جاري الحفظ...' : editingId ? 'حفظ التعديلات' : 'نشر الإعلان'}
              </button>
            </div>
          </form>
        </Modal>
      )}

      {/* Image-Only Fullscreen Lightbox Preview (zero text!) */}
      {posterPreview && (
        <div
          onClick={() => setPosterPreview(null)}
          style={{
            position: 'fixed',
            inset: 0,
            background: 'rgba(0,0,0,0.92)',
            zIndex: 9999,
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            padding: 16,
          }}
        >
          <button
            type="button"
            onClick={() => setPosterPreview(null)}
            aria-label="إغلاق"
            style={{
              position: 'absolute',
              top: 18,
              left: 18,
              width: 40,
              height: 40,
              borderRadius: '50%',
              border: 'none',
              background: 'rgba(255,255,255,0.2)',
              color: '#fff',
              fontSize: 20,
              cursor: 'pointer',
            }}
          >
            ✕
          </button>
          <img
            src={resolveMediaUrl(posterPreview)}
            alt=""
            onClick={(e) => e.stopPropagation()}
            style={{ maxWidth: '94vw', maxHeight: '90vh', objectFit: 'contain', borderRadius: 12 }}
          />
        </div>
      )}
    </div>
  );
}
