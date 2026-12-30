import React, { useRef, useState } from 'react';
import { apiRequest, HeroMoodImage, resolveMediaUrl, uploadImage } from '../api/client';

interface HeroMoodsTabProps {
  canEdit: boolean;
  items: HeroMoodImage[];
  customSubtitleAr?: string;
  onReload: () => Promise<void> | void;
  onNotify: (msg: string, isErr?: boolean) => void;
}

export const HeroMoodsTab: React.FC<HeroMoodsTabProps> = ({ canEdit, items, onReload, onNotify }) => {
  const [titleInput, setTitleInput] = useState('');
  const [subtitleInput, setSubtitleInput] = useState('');
  const [uploading, setUploading] = useState(false);
  const [busyId, setBusyId] = useState<string | null>(null);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [editTitle, setEditTitle] = useState('');
  const [editSubtitle, setEditSubtitle] = useState('');
  const addFileRef = useRef<HTMLInputElement | null>(null);
  const replaceFileRef = useRef<HTMLInputElement | null>(null);
  const [replaceTargetId, setReplaceTargetId] = useState<string | null>(null);

  const handleAddSlide = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const files = Array.from(e.target.files || []);
    if (!files.length) return;
    setUploading(true);
    try {
      for (const file of files) {
        const up = await uploadImage(file);
        await apiRequest('/admin/hero-moods', {
          method: 'POST',
          body: JSON.stringify({
            mood: 'sunny',
            image_url: up.url,
            caption_ar: titleInput.trim(),
            caption_fr: titleInput.trim(),
            subtitle_ar: subtitleInput.trim(),
            subtitle_fr: subtitleInput.trim(),
          }),
        });
      }
      setTitleInput('');
      setSubtitleInput('');
      await onReload();
      onNotify(files.length === 1 ? 'تمت إضافة شريحة الهيرو بنجاح' : `تمت إضافة ${files.length} شرائح بنجاح`);
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'تعذر رفع الشريحة', true);
    } finally {
      setUploading(false);
      if (addFileRef.current) addFileRef.current.value = '';
    }
  };

  const startEdit = (item: HeroMoodImage) => {
    setEditingId(item.id);
    setEditTitle(item.caption_ar || '');
    setEditSubtitle(item.subtitle_ar || '');
  };

  const handleSaveText = async (id: string) => {
    setBusyId(id);
    try {
      await apiRequest(`/admin/hero-moods/${id}`, {
        method: 'PUT',
        body: JSON.stringify({
          caption_ar: editTitle.trim(),
          caption_fr: editTitle.trim(),
          subtitle_ar: editSubtitle.trim(),
          subtitle_fr: editSubtitle.trim(),
        }),
      });
      setEditingId(null);
      await onReload();
      onNotify('تم تحديث نص الشريحة بنجاح');
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'تعذر حفظ النص', true);
    } finally {
      setBusyId(null);
    }
  };

  const handleReplaceImage = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file || !replaceTargetId) return;
    setBusyId(replaceTargetId);
    try {
      const up = await uploadImage(file);
      await apiRequest(`/admin/hero-moods/${replaceTargetId}`, {
        method: 'PUT',
        body: JSON.stringify({ image_url: up.url }),
      });
      await onReload();
      onNotify('تم تغيير صورة الشريحة بنجاح');
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'تعذر تغيير الصورة', true);
    } finally {
      setBusyId(null);
      setReplaceTargetId(null);
      if (replaceFileRef.current) replaceFileRef.current.value = '';
    }
  };

  const handleTogglePublish = async (item: HeroMoodImage) => {
    setBusyId(item.id);
    try {
      await apiRequest(`/admin/hero-moods/${item.id}`, {
        method: 'PUT',
        body: JSON.stringify({ is_published: !item.is_published }),
      });
      await onReload();
      onNotify(item.is_published ? 'تم إخفاء الشريحة من التطبيق' : 'تم إظهار الشريحة في التطبيق');
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'تعذر تغيير حالة الشريحة', true);
    } finally {
      setBusyId(null);
    }
  };

  const handleDelete = async (item: HeroMoodImage) => {
    if (!window.confirm('هل تريد حذف هذه الشريحة نهائياً؟')) return;
    setBusyId(item.id);
    try {
      await apiRequest(`/admin/hero-moods/${item.id}`, { method: 'DELETE' });
      await onReload();
      onNotify('تم حذف الشريحة بنجاح');
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'تعذر حذف الشريحة', true);
    } finally {
      setBusyId(null);
    }
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      <div className="panel" style={{ padding: 20 }}>
        <div style={{ display: 'flex', flexWrap: 'wrap', justifyContent: 'space-between', alignItems: 'center', gap: 10 }}>
          <div>
            <h2 style={{ margin: 0, fontSize: '1.15rem', fontWeight: 800 }}>شرائح الهيرو الذكية</h2>
            <p style={{ margin: '6px 0 0', opacity: 0.72, fontSize: '0.88rem', lineHeight: 1.6 }}>
              تحكّم كامل في الصور والنصوص التي تتبدل بسلاسة في أعلى الشاشة الرئيسية للتطبيق (يُنصح بـ 3 إلى 4 شرائح). يمكنك ترك النص فارغاً لعرض الصورة صافية.
            </p>
          </div>
          <div style={{ fontWeight: 800, fontSize: '0.9rem', opacity: 0.85 }}>الشرائح: {items.length}</div>
        </div>

        {canEdit && (
          <div style={{ display: 'flex', flexWrap: 'wrap', gap: 10, marginTop: 16, alignItems: 'center' }}>
            <input type="text" className="input" placeholder="عنوان رئيسي اختياري (مثال: شواطئ شطايبي الساحرة)" value={titleInput} onChange={(e) => setTitleInput(e.target.value)} maxLength={80} style={{ flex: '1 1 220px' }} />
            <input type="text" className="input" placeholder="سطر فرعي اختياري (مثال: اكتشف الخليج والمغارات)" value={subtitleInput} onChange={(e) => setSubtitleInput(e.target.value)} maxLength={110} style={{ flex: '1 1 220px' }} />
            <input ref={addFileRef} type="file" accept="image/*" multiple style={{ display: 'none' }} onChange={handleAddSlide} />
            <input ref={replaceFileRef} type="file" accept="image/*" style={{ display: 'none' }} onChange={handleReplaceImage} />
            <button type="button" className="btn btn-primary" disabled={uploading} onClick={() => addFileRef.current?.click()}>
              {uploading ? 'جاري الرفع...' : '+ إضافة شريحة'}
            </button>
          </div>
        )}
      </div>

      {items.length === 0 ? (
        <div className="panel" style={{ padding: '36px 16px', textAlign: 'center', opacity: 0.78 }}>
          لا توجد شرائح مضافة بعد. أضف 3 أو 4 صور جميلة لشطايبي لتظهر في واجهة التطبيق الرئيسية.
        </div>
      ) : (
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(260px, 1fr))', gap: 16 }}>
          {items.map((slide, idx) => {
            const src = resolveMediaUrl(slide.image_url);
            const isEditing = editingId === slide.id;
            const isBusy = busyId === slide.id;
            return (
              <div key={slide.id} className="panel" style={{ padding: 0, overflow: 'hidden', display: 'flex', flexDirection: 'column', opacity: slide.is_published ? 1 : 0.65 }}>
                <div style={{ position: 'relative', aspectRatio: '16 / 10', background: '#0f172a' }}>
                  {src && <img src={src} alt={slide.caption_ar || `شريحة ${idx + 1}`} style={{ width: '100%', height: '100%', objectFit: 'cover', display: 'block' }} loading="lazy" />}
                  {(slide.caption_ar || slide.subtitle_ar) && (
                    <div style={{ position: 'absolute', inset: 0, background: 'linear-gradient(to top, rgba(2,18,28,0.72), transparent 58%)', display: 'flex', flexDirection: 'column', justifyContent: 'flex-end', padding: 12, color: '#fff' }}>
                      {slide.caption_ar && <div style={{ fontWeight: 800, fontSize: '0.92rem' }}>{slide.caption_ar}</div>}
                      {slide.subtitle_ar && <div style={{ fontSize: '0.76rem', opacity: 0.88, marginTop: 2 }}>{slide.subtitle_ar}</div>}
                    </div>
                  )}
                  <span style={{ position: 'absolute', top: 8, right: 8, padding: '3px 9px', borderRadius: 999, fontSize: '0.72rem', fontWeight: 800, background: slide.is_published ? 'rgba(15,118,110,0.92)' : 'rgba(100,116,139,0.92)', color: '#fff' }}>
                    {slide.is_published ? `شريحة ${idx + 1}` : 'مخفية'}
                  </span>
                </div>

                <div style={{ padding: 12, display: 'flex', flexDirection: 'column', gap: 8 }}>
                  {isEditing ? (
                    <>
                      <input type="text" className="input" placeholder="عنوان الشريحة (اتركه فارغاً للحذف)" value={editTitle} onChange={(e) => setEditTitle(e.target.value)} maxLength={80} />
                      <input type="text" className="input" placeholder="سطر فرعي (اتركه فارغاً للحذف)" value={editSubtitle} onChange={(e) => setEditSubtitle(e.target.value)} maxLength={110} />
                      <div style={{ display: 'flex', gap: 8 }}>
                        <button type="button" className="btn btn-primary" disabled={isBusy} onClick={() => handleSaveText(slide.id)} style={{ flex: 1 }}>
                          {isBusy ? '...' : 'حفظ النص'}
                        </button>
                        <button type="button" className="btn" disabled={isBusy} onClick={() => setEditingId(null)}>إلغاء</button>
                      </div>
                    </>
                  ) : (
                    canEdit && (
                      <div style={{ display: 'flex', flexWrap: 'wrap', gap: 6 }}>
                        <button type="button" className="btn" disabled={isBusy} onClick={() => startEdit(slide)} style={{ flex: '1 1 auto', fontSize: '0.78rem', padding: '6px 10px' }}>تعديل النص</button>
                        <button type="button" className="btn" disabled={isBusy} onClick={() => { setReplaceTargetId(slide.id); replaceFileRef.current?.click(); }} style={{ flex: '1 1 auto', fontSize: '0.78rem', padding: '6px 10px' }}>تغيير الصورة</button>
                        <button type="button" className="btn" disabled={isBusy} onClick={() => handleTogglePublish(slide)} style={{ fontSize: '0.78rem', padding: '6px 10px' }}>{slide.is_published ? 'إخفاء' : 'إظهار'}</button>
                        <button type="button" disabled={isBusy} onClick={() => handleDelete(slide)} style={{ border: 'none', borderRadius: 8, padding: '6px 10px', background: 'rgba(220,38,38,0.12)', color: '#b91c1c', fontWeight: 700, fontSize: '0.78rem', cursor: 'pointer' }}>حذف</button>
                      </div>
                    )
                  )}
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
};
