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

function KindIcon({ kind, size = 30, onDark = false }: { kind: AnnouncementKind; size?: number; onDark?: boolean }) {
  if (kind === 'auction') {
    const head = onDark ? '#FDE68A' : '#D97706';
    const handle = onDark ? '#FFFFFF' : '#92400E';
    return (
      <svg width={size} height={size} viewBox="0 0 24 24" fill="none">
        <rect x="5" y="4.5" width="11" height="5" rx="1.6" transform="rotate(-32 10.5 7)" fill={head} />
        <path d="M10.8 10.2l7 6.8" stroke={handle} strokeWidth="2.6" strokeLinecap="round" />
        <rect x="3.5" y="18.5" width="11.5" height="2.8" rx="1.4" fill={head} />
      </svg>
    );
  }
  if (kind === 'tender') {
    const body = onDark ? '#E0E7FF' : '#4F46E5';
    const lines = onDark ? '#4338CA' : '#FFFFFF';
    return (
      <svg width={size} height={size} viewBox="0 0 24 24" fill="none">
        <rect x="4.5" y="3" width="13.5" height="17.5" rx="2.8" fill={body} />
        <path d="M8 8.2h6.5M8 11.8h6.5M8 15.4h3.5" stroke={lines} strokeWidth="1.9" strokeLinecap="round" />
        <circle cx="17.5" cy="17.5" r="4.2" fill="#FBBF24" />
        <path d="M15.8 17.5l1.2 1.2 2.2-2.4" stroke="#1E1B4B" strokeWidth="1.7" strokeLinecap="round" strokeLinejoin="round" />
      </svg>
    );
  }
  if (kind === 'invitation') {
    const card = onDark ? '#FFE4E6' : '#E11D48';
    const stroke = onDark ? '#BE123C' : '#FFFFFF';
    return (
      <svg width={size} height={size} viewBox="0 0 24 24" fill="none">
        <rect x="2.5" y="5.5" width="19" height="13.5" rx="3" fill={card} />
        <path d="M4 7.5l8 5.8 8-5.8" stroke={stroke} strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" />
        <circle cx="19" cy="6" r="3" fill="#FBBF24" />
      </svg>
    );
  }
  const horn = onDark ? '#FEF08A' : '#008A9B';
  const wave = onDark ? '#FFFFFF' : '#FF6B4A';
  return (
    <svg width={size} height={size} viewBox="0 0 24 24" fill="none">
      <path d="M3 10a2 2 0 0 1 2-2h3l7.2-4v15L8 15H5a2 2 0 0 1-2-2v-3Z" fill={horn} />
      <rect x="5.5" y="15" width="2.8" height="5" rx="1.2" fill={wave} />
      <path d="M17.8 8.3c1.6 1.9 1.6 5.5 0 7.4M20.4 6.5c2.4 3 2.4 8 0 11" stroke={wave} strokeWidth="2.1" strokeLinecap="round" />
    </svg>
  );
}

const SHORT_KIND_AR: Record<AnnouncementKind, string> = {
  announcement: 'إعلان',
  auction: 'مزايدة',
  tender: 'استشارة',
  invitation: 'دعوة',
};

function displayAnnouncementTitle(item: AnnouncementItem): string {
  return item.title_ar && item.title_ar.trim()
    ? item.title_ar.trim()
    : (SHORT_KIND_AR[item.kind] || 'إعلان');
}

function getAnnouncementImages(item: AnnouncementItem): string[] {
  const out: string[] = [];
  if (item.image_url && item.image_url.trim()) out.push(item.image_url.trim());
  for (const u of item.images || []) {
    const t = (u || '').trim();
    if (t && !out.includes(t)) out.push(t);
  }
  return out;
}

const emptyForm = () => ({
  title_ar: '',
  kind: 'announcement' as AnnouncementKind,
  images: [] as string[],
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
  const [posterPreview, setPosterPreview] = useState<{ images: string[]; index: number } | null>(null);

  useEffect(() => {
    if (!posterPreview) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') setPosterPreview(null);
      if (e.key === 'ArrowLeft') {
        setPosterPreview((p) => (p && p.images.length > 1 ? { ...p, index: (p.index + 1) % p.images.length } : p));
      }
      if (e.key === 'ArrowRight') {
        setPosterPreview((p) => (p && p.images.length > 1 ? { ...p, index: (p.index - 1 + p.images.length) % p.images.length } : p));
      }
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
      images: getAnnouncementImages(item),
      starts_at: item.starts_at || '',
      ends_at: item.ends_at || '',
      sort_order: String(item.sort_order ?? 10),
      is_published: Boolean(item.is_published),
    });
    setModalOpen(true);
  }

  async function handleFilesChange(files: FileList | null) {
    if (!files || files.length === 0) return;
    const remaining = Math.max(0, 15 - form.images.length);
    if (remaining === 0) {
      onNotify('الحد الأقصى 15 صورة في الإعلان الواحد', true);
      return;
    }
    const list = Array.from(files).slice(0, remaining);
    setUploading(true);
    try {
      const uploadedUrls: string[] = [];
      for (const file of list) {
        const up = await uploadImage(file);
        uploadedUrls.push(up.url);
      }
      setForm((f) => ({ ...f, images: [...f.images, ...uploadedUrls.filter((u) => !f.images.includes(u))].slice(0, 15) }));
      onNotify(uploadedUrls.length > 1 ? `تم رفع ${uploadedUrls.length} صور بنجاح` : 'تم رفع صورة الإعلان بنجاح');
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'فشل رفع صور الإعلان', true);
    } finally {
      setUploading(false);
    }
  }

  function setPrimaryAnnouncementImage(idx: number) {
    setForm((f) => {
      if (idx <= 0 || idx >= f.images.length) return f;
      const chosen = f.images[idx];
      return { ...f, images: [chosen, ...f.images.filter((_, i) => i !== idx)] };
    });
  }

  function removeAnnouncementImage(idx: number) {
    setForm((f) => ({ ...f, images: f.images.filter((_, i) => i !== idx) }));
  }

  async function handleSave(e: FormEvent) {
    e.preventDefault();
    if (form.images.length === 0) {
      onNotify('يُرجى رفع صورة واحدة على الأقل للإعلان', true);
      return;
    }
    setSaving(true);
    try {
      const rawTitle = form.title_ar.trim();
      const resolvedTitle = rawTitle || SHORT_KIND_AR[form.kind] || 'إعلان';
      const payload = {
        title_ar: resolvedTitle,
        title_fr: rawTitle,
        kind: form.kind,
        image_url: form.images[0],
        images: form.images,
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
          images: getAnnouncementImages(item),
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
    if (!window.confirm(`هل تريد حذف الإعلان «${displayAnnouncementTitle(item)}»؟`)) return;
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
            تظهر آخر إعلانات <strong>الأسبوع الأخير</strong> كنافذة منبثقة (Stories) عند الضغط على زر «الإعلانات»، وتُحفظ جميع الإعلانات في صفحة الأرشيف. كتابة العنوان اختيارية.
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
                  onClick={() => { const imgs = getAnnouncementImages(item); if (imgs.length > 0) setPosterPreview({ images: imgs, index: 0 }); }}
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
                  <span
                    style={{
                      width: 60,
                      height: 60,
                      borderRadius: 18,
                      background: 'var(--bg-soft, #f3f7fa)',
                      border: `1.5px solid ${meta.badgeBg}33`,
                      display: 'grid',
                      placeItems: 'center',
                    }}
                  >
                    <KindIcon kind={item.kind || 'announcement'} size={34} />
                  </span>
                  <span style={{ fontSize: 12, fontWeight: 700, color: 'var(--ink)', textAlign: 'center', lineHeight: 1.25 }}>
                    {displayAnnouncementTitle(item)}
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
            const itemImages = getAnnouncementImages(item);
            return (
              <div key={item.id} className="panel" style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
                <div style={{ position: 'relative', borderRadius: 14, overflow: 'hidden', background: '#0b1f2a', aspectRatio: '4 / 3' }}>
                  {itemImages.length > 0 ? (
                    <img
                      src={resolveMediaUrl(itemImages[0])}
                      alt={item.title_ar}
                      onClick={() => setPosterPreview({ images: itemImages, index: 0 })}
                      style={{ width: '100%', height: '100%', objectFit: 'cover', display: 'block', cursor: 'zoom-in' }}
                    />
                  ) : (
                    <div style={{ width: '100%', height: '100%', display: 'grid', placeItems: 'center', color: '#fff', fontSize: 13 }}>
                      بدون صورة
                    </div>
                  )}
                  {itemImages.length > 1 && (
                    <span
                      style={{
                        position: 'absolute',
                        bottom: 10,
                        left: 10,
                        background: 'rgba(6, 30, 41, 0.8)',
                        color: '#fff',
                        padding: '3px 9px',
                        borderRadius: 999,
                        fontSize: 11.5,
                        fontWeight: 700,
                      }}
                    >
                      {itemImages.length} صور
                    </span>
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
                    <KindIcon kind={item.kind || 'announcement'} size={15} onDark />
                    {meta.label}
                  </span>
                </div>

                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8 }}>
                  <strong style={{ fontSize: 15 }}>{displayAnnouncementTitle(item)}</strong>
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
              <span>عنوان الإعلان (اختياري — إن تُرك فارغاً يظهر نوع الإعلان فقط)</span>
              <input
                type="text"
                maxLength={80}
                placeholder="اتركه فارغاً ليظهر (إعلان / مزايدة / استشارة / دعوة) تلقائياً"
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
                          display: 'grid',
                          placeItems: 'center',
                        }}
                      >
                        <KindIcon kind={k} size={34} />
                      </span>
                      <strong style={{ fontSize: 13, color: m.color }}>{m.label}</strong>
                    </button>
                  );
                })}
              </div>
            </div>

            <div className="field">
              <span>صور الإعلان (يمكن اختيار أكثر من صورة — حتى 15 صورة، الأولى هي الرئيسية) ({form.images.length}/15)</span>
              <input
                type="file"
                accept="image/jpeg,image/png,image/webp,image/gif"
                multiple
                disabled={uploading || form.images.length >= 15}
                onChange={(e) => {
                  handleFilesChange(e.target.files);
                  e.currentTarget.value = '';
                }}
              />
              {uploading && <small className="muted">جاري رفع الصور إلى الخادم...</small>}
              {form.images.length > 0 && (
                <div className="gallery-grid" style={{ marginTop: 8 }}>
                  {form.images.map((url, idx) => (
                    <div
                      key={`${url}-${idx}`}
                      className="gallery-item"
                      style={{
                        border: idx === 0 ? '2px solid var(--primary, #007a8c)' : '1px solid var(--border)',
                        background: '#0b1f2a',
                      }}
                    >
                      <img src={resolveMediaUrl(url)} alt="" style={{ objectFit: 'cover', height: 96 }} />
                      <button
                        type="button"
                        className="gallery-del-btn"
                        aria-label="حذف الصورة"
                        onClick={() => removeAnnouncementImage(idx)}
                      >
                        ×
                      </button>
                      {idx === 0 ? (
                        <span className="gallery-primary-badge">رئيسية</span>
                      ) : (
                        <button
                          type="button"
                          className="gallery-primary-btn"
                          onClick={() => setPrimaryAnnouncementImage(idx)}
                        >
                          ★ رئيسية
                        </button>
                      )}
                    </div>
                  ))}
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
          {posterPreview.images.length > 1 && (
            <button
              type="button"
              aria-label="الصورة السابقة"
              onClick={(e) => {
                e.stopPropagation();
                setPosterPreview((p) => (p ? { ...p, index: (p.index - 1 + p.images.length) % p.images.length } : p));
              }}
              style={{
                position: 'absolute',
                right: 18,
                top: '50%',
                transform: 'translateY(-50%)',
                width: 42,
                height: 42,
                borderRadius: '50%',
                border: 'none',
                background: 'rgba(255,255,255,0.22)',
                color: '#fff',
                fontSize: 22,
                cursor: 'pointer',
              }}
            >
              ›
            </button>
          )}
          <img
            src={resolveMediaUrl(posterPreview.images[posterPreview.index])}
            alt=""
            onClick={(e) => e.stopPropagation()}
            style={{ maxWidth: '94vw', maxHeight: '88vh', objectFit: 'contain', borderRadius: 12 }}
          />
          {posterPreview.images.length > 1 && (
            <>
              <button
                type="button"
                aria-label="الصورة التالية"
                onClick={(e) => {
                  e.stopPropagation();
                  setPosterPreview((p) => (p ? { ...p, index: (p.index + 1) % p.images.length } : p));
                }}
                style={{
                  position: 'absolute',
                  left: 18,
                  top: '50%',
                  transform: 'translateY(-50%)',
                  width: 42,
                  height: 42,
                  borderRadius: '50%',
                  border: 'none',
                  background: 'rgba(255,255,255,0.22)',
                  color: '#fff',
                  fontSize: 22,
                  cursor: 'pointer',
                }}
              >
                ‹
              </button>
              <div
                onClick={(e) => e.stopPropagation()}
                style={{
                  position: 'absolute',
                  bottom: 18,
                  left: '50%',
                  transform: 'translateX(-50%)',
                  background: 'rgba(0,0,0,0.6)',
                  color: '#fff',
                  padding: '4px 12px',
                  borderRadius: 999,
                  fontSize: 13,
                  fontWeight: 700,
                }}
              >
                {posterPreview.index + 1} / {posterPreview.images.length}
              </div>
            </>
          )}
        </div>
      )}
    </div>
  );
}
