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
    <div style={{ display: 'flex', flexDirection: 'column', gap: 14, minWidth: 0, maxWidth: '100%' }}>
      <div className="panel" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 10 }}>
        <h2 style={{ margin: 0, fontSize: 18 }}>إعلانات البلدية ({items.length})</h2>
        {canEdit && (
          <button type="button" className="btn btn-primary btn-sm" onClick={openCreate}>
            + إعلان جديد
          </button>
        )}
      </div>

      {items.length === 0 ? (
        <div className="panel" style={{ textAlign: 'center', padding: '32px 16px' }}>
          <p className="muted" style={{ margin: '0 0 12px', fontSize: 14 }}>لا توجد إعلانات حالياً.</p>
          {canEdit && (
            <button type="button" className="btn btn-primary btn-sm" onClick={openCreate}>
              + إضافة إعلان
            </button>
          )}
        </div>
      ) : (
        <div className="ann-list-grid">
          {items.map((item) => {
            const meta = KIND_META[item.kind] || KIND_META.announcement;
            const itemImages = getAnnouncementImages(item);
            return (
              <div key={item.id} className="panel ann-card">
                <button
                  type="button"
                  className="ann-thumb-btn"
                  onClick={() => itemImages.length > 0 && setPosterPreview({ images: itemImages, index: 0 })}
                  aria-label={displayAnnouncementTitle(item)}
                >
                  {itemImages.length > 0 ? (
                    <img src={resolveMediaUrl(itemImages[0])} alt={item.title_ar} />
                  ) : (
                    <span style={{ color: '#fff', fontSize: 11 }}>بدون صورة</span>
                  )}
                  {itemImages.length > 1 && (
                    <span
                      style={{
                        position: 'absolute',
                        bottom: 4,
                        left: 4,
                        background: 'rgba(6, 30, 41, 0.85)',
                        color: '#fff',
                        padding: '1px 6px',
                        borderRadius: 999,
                        fontSize: 10,
                        fontWeight: 700,
                      }}
                    >
                      {itemImages.length}
                    </span>
                  )}
                </button>

                <div className="ann-card-body">
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: 6, flexWrap: 'wrap' }}>
                    <span
                      style={{
                        background: meta.badgeBg,
                        color: '#fff',
                        padding: '2px 8px',
                        borderRadius: 999,
                        fontSize: 11,
                        fontWeight: 700,
                        display: 'inline-flex',
                        alignItems: 'center',
                        gap: 4,
                      }}
                    >
                      <KindIcon kind={item.kind || 'announcement'} size={13} onDark />
                      {SHORT_KIND_AR[item.kind] || 'إعلان'}
                    </span>
                    <span className={`badge ${item.is_published ? 'badge-ok' : 'badge-warn'}`} style={{ fontSize: 11 }}>
                      {item.is_published ? 'ظاهر' : 'مخفي'}
                    </span>
                  </div>

                  <strong style={{ fontSize: 14, lineHeight: 1.35, overflowWrap: 'anywhere' }}>
                    {displayAnnouncementTitle(item)}
                  </strong>

                  {(item.starts_at || item.ends_at) && (
                    <div className="muted" style={{ fontSize: 11.5 }}>
                      <span className="ltr">{item.starts_at || '—'}</span> ← <span className="ltr">{item.ends_at || '—'}</span>
                    </div>
                  )}

                  {canEdit && (
                    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', marginTop: 'auto' }}>
                      <button type="button" className="btn btn-sm" onClick={() => openEdit(item)}>تعديل</button>
                      <button type="button" className="btn btn-sm" onClick={() => handleTogglePublish(item)}>
                        {item.is_published ? 'إخفاء' : 'نشر'}
                      </button>
                      <button type="button" className="btn btn-sm btn-danger" onClick={() => handleDelete(item)}>حذف</button>
                    </div>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      )}

      {/* Create / Edit Modal */}
      {modalOpen && (
        <Modal open={modalOpen} title={editingId ? 'تعديل الإعلان' : 'إعلان جديد'} onClose={() => setModalOpen(false)}>
          <form onSubmit={handleSave} className="form-grid" style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
            <label className="field">
              <span>العنوان (اختياري)</span>
              <input
                type="text"
                maxLength={80}
                placeholder="تلقائي حسب النوع"
                value={form.title_ar}
                onChange={(e) => setForm((f) => ({ ...f, title_ar: e.target.value }))}
              />
            </label>

            <div className="field">
              <span>النوع</span>
              <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(110px, 1fr))', gap: 8 }}>
                {(Object.keys(KIND_META) as AnnouncementKind[]).map((k) => {
                  const m = KIND_META[k];
                  const active = form.kind === k;
                  return (
                    <button
                      key={k}
                      type="button"
                      onClick={() => setForm((f) => ({ ...f, kind: k }))}
                      style={{
                        border: active ? `2px solid ${m.badgeBg}` : '1.5px solid var(--border)',
                        background: active ? '#f0fdfa' : '#fff',
                        borderRadius: 12,
                        padding: '8px 6px',
                        cursor: 'pointer',
                        display: 'flex',
                        flexDirection: 'column',
                        alignItems: 'center',
                        gap: 4,
                        textAlign: 'center',
                      }}
                    >
                      <KindIcon kind={k} size={26} />
                      <strong style={{ fontSize: 12, color: m.color }}>{SHORT_KIND_AR[k]}</strong>
                    </button>
                  );
                })}
              </div>
            </div>

            <div className="field">
              <span>الصور ({form.images.length}/15)</span>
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
              {uploading && <small className="muted">جاري الرفع...</small>}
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
                      <img src={resolveMediaUrl(url)} alt="" />
                      <button
                        type="button"
                        className="gallery-del-btn"
                        aria-label="حذف"
                        onClick={() => removeAnnouncementImage(idx)}
                      >
                        ×
                      </button>
                      {idx === 0 ? (
                        <span className="gallery-primary-badge">الأولى</span>
                      ) : (
                        <button
                          type="button"
                          className="gallery-primary-btn"
                          onClick={() => setPrimaryAnnouncementImage(idx)}
                        >
                          ★ الأولى
                        </button>
                      )}
                    </div>
                  ))}
                </div>
              )}
            </div>

            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(130px, 1fr))', gap: 10 }}>
              <label className="field">
                <span>تاريخ البدء</span>
                <input
                  type="date"
                  value={form.starts_at}
                  onChange={(e) => setForm((f) => ({ ...f, starts_at: e.target.value }))}
                />
              </label>
              <label className="field">
                <span>تاريخ الانتهاء</span>
                <input
                  type="date"
                  value={form.ends_at}
                  onChange={(e) => setForm((f) => ({ ...f, ends_at: e.target.value }))}
                />
              </label>
            </div>

            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(130px, 1fr))', gap: 10, alignItems: 'center' }}>
              <label className="field">
                <span>الترتيب</span>
                <input
                  type="number"
                  min={0}
                  max={500}
                  value={form.sort_order}
                  onChange={(e) => setForm((f) => ({ ...f, sort_order: e.target.value }))}
                />
              </label>
              <label style={{ display: 'flex', alignItems: 'center', gap: 8, fontWeight: 600, cursor: 'pointer' }}>
                <input
                  type="checkbox"
                  checked={form.is_published}
                  onChange={(e) => setForm((f) => ({ ...f, is_published: e.target.checked }))}
                />
                نشر مباشر
              </label>
            </div>

            <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 8, marginTop: 4 }}>
              <button type="button" className="btn btn-sm" onClick={() => setModalOpen(false)}>إلغاء</button>
              <button type="submit" className="btn btn-primary btn-sm" disabled={saving || uploading}>
                {saving ? 'جاري الحفظ...' : editingId ? 'حفظ' : 'نشر'}
              </button>
            </div>
          </form>
        </Modal>
      )}

      {/* Fullscreen Lightbox Preview */}
      {posterPreview && (
        <div
          onClick={() => setPosterPreview(null)}
          style={{
            position: 'fixed',
            inset: 0,
            width: '100vw',
            height: '100svh',
            boxSizing: 'border-box',
            overflow: 'hidden',
            background: 'rgba(0,0,0,0.92)',
            zIndex: 9999,
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            padding: 12,
          }}
        >
          <button
            type="button"
            onClick={() => setPosterPreview(null)}
            aria-label="إغلاق"
            style={{
              position: 'fixed',
              top: 14,
              left: 14,
              width: 38,
              height: 38,
              borderRadius: '50%',
              border: 'none',
              background: 'rgba(255,255,255,0.22)',
              color: '#fff',
              fontSize: 18,
              cursor: 'pointer',
            }}
          >
            ✕
          </button>
          {posterPreview.images.length > 1 && (
            <button
              type="button"
              aria-label="السابقة"
              onClick={(e) => {
                e.stopPropagation();
                setPosterPreview((p) => (p ? { ...p, index: (p.index - 1 + p.images.length) % p.images.length } : p));
              }}
              style={{
                position: 'fixed',
                right: 10,
                top: '50%',
                transform: 'translateY(-50%)',
                width: 38,
                height: 38,
                borderRadius: '50%',
                border: 'none',
                background: 'rgba(255,255,255,0.24)',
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
            style={{ maxWidth: 'calc(100vw - 24px)', maxHeight: 'calc(100svh - 96px)', objectFit: 'contain', borderRadius: 10 }}
          />
          {posterPreview.images.length > 1 && (
            <>
              <button
                type="button"
                aria-label="التالية"
                onClick={(e) => {
                  e.stopPropagation();
                  setPosterPreview((p) => (p ? { ...p, index: (p.index + 1) % p.images.length } : p));
                }}
                style={{
                  position: 'fixed',
                  left: 10,
                  top: '50%',
                  transform: 'translateY(-50%)',
                  width: 38,
                  height: 38,
                  borderRadius: '50%',
                  border: 'none',
                  background: 'rgba(255,255,255,0.24)',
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
                  position: 'fixed',
                  bottom: 16,
                  left: '50%',
                  transform: 'translateX(-50%)',
                  background: 'rgba(0,0,0,0.65)',
                  color: '#fff',
                  padding: '3px 12px',
                  borderRadius: 999,
                  fontSize: 12,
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
