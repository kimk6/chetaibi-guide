import React, { useRef, useState } from 'react';
import { apiRequest, HeroMoodImage, resolveMediaUrl, uploadImage } from '../api/client';

interface HeroMoodsTabProps {
  canEdit: boolean;
  items: HeroMoodImage[];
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

  const publishedCount = items.filter((i) => i.is_published).length;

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
            cta_label_ar: '',
            cta_label_fr: '',
            cta_target: '',
          }),
        });
      }
      setTitleInput('');
      setSubtitleInput('');
      await onReload();
      onNotify(files.length === 1 ? 'تمت إضافة الصورة إلى الواجهة الرئيسية.' : `تمت إضافة ${files.length} صور إلى الواجهة الرئيسية.`);
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'تعذر رفع الصورة.', true);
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
          cta_label_ar: '',
          cta_label_fr: '',
          cta_target: '',
        }),
      });
      setEditingId(null);
      await onReload();
      onNotify('تم تحديث نصوص الشريحة.');
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'تعذر حفظ التعديلات.', true);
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
      onNotify('تم استبدال الصورة بنجاح.');
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'تعذر استبدال الصورة.', true);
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
      onNotify(item.is_published ? 'تم إخفاء الشريحة من التطبيق.' : 'تم إظهار الشريحة في التطبيق.');
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'تعذر تغيير حالة النشر.', true);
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
      onNotify('تم حذف الشريحة.');
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'تعذر حذف الشريحة.', true);
    } finally {
      setBusyId(null);
    }
  };

  return (
    <div className="section-stack">
      <div className="panel">
        <div className="panel-head">
          <div>
            <h2 className="panel-title">صورة الواجهة الرئيسية</h2>
            <p className="panel-desc">الصورة الرئيسية التي تظهر في أعلى الشاشة الرئيسية للتطبيق (يتم عرض أول صورة نشطة).</p>
          </div>
          <div className="panel-meta-badges">
            <span className="badge badge-teal">النشطة: {publishedCount}</span>
            <span className="badge badge-neutral">الكل: {items.length}</span>
          </div>
        </div>

        {canEdit && (
          <div className="hero-upload-bar">
            <input type="text" className="input" placeholder="العنوان الرئيسي (اختياري)" value={titleInput} onChange={(e) => setTitleInput(e.target.value)} maxLength={80} />
            <input type="text" className="input" placeholder="النص الفرعي (اختياري)" value={subtitleInput} onChange={(e) => setSubtitleInput(e.target.value)} maxLength={110} />
            <input ref={addFileRef} type="file" accept="image/*" multiple style={{ display: 'none' }} onChange={handleAddSlide} />
            <input ref={replaceFileRef} type="file" accept="image/*" style={{ display: 'none' }} onChange={handleReplaceImage} />
            <button type="button" className="btn btn-primary" disabled={uploading} onClick={() => addFileRef.current?.click()}>
              {uploading ? 'جاري الرفع...' : '+ رفع صورة'}
            </button>
          </div>
        )}
      </div>

      {items.length === 0 ? (
        <div className="panel empty-state">
          <p>لا توجد صور مضافة للواجهة الرئيسية حالياً.</p>
          {canEdit && (
            <button type="button" className="btn btn-primary" onClick={() => addFileRef.current?.click()}>
              + رفع أول صورة
            </button>
          )}
        </div>
      ) : (
        <div className="hero-slides-grid">
          {items.map((slide, idx) => {
            const src = resolveMediaUrl(slide.image_url);
            const isEditing = editingId === slide.id;
            const isBusy = busyId === slide.id;
            const hasText = Boolean(slide.caption_ar || slide.subtitle_ar);
            return (
              <div key={slide.id} className={`hero-slide-card ${slide.is_published ? '' : 'is-hidden'}`}>
                <div className="hero-slide-preview">
                  {src && <img src={src} alt={slide.caption_ar || `صورة ${idx + 1}`} loading="lazy" />}
                  <div className="hero-mini-capsule" aria-hidden="true">
                    <strong>شطايبي</strong>
                    <span className="hero-mini-sep" />
                    <span>معاينة الواجهة</span>
                  </div>
                  {hasText && (
                    <div className="hero-slide-overlay">
                      {slide.caption_ar && <div className="hero-slide-title">{slide.caption_ar}</div>}
                      {slide.subtitle_ar && <div className="hero-slide-sub">{slide.subtitle_ar}</div>}
                    </div>
                  )}
                  <svg className="hero-mini-wave" viewBox="0 0 400 28" preserveAspectRatio="none" aria-hidden="true">
                    <path d="M0,14 C100,26 260,2 400,16 L400,28 L0,28 Z" fill="var(--surface)" />
                  </svg>
                  <span className={`hero-slide-status ${slide.is_published ? 'live' : 'hidden'}`}>
                    {slide.is_published ? `صورة ${idx + 1}` : 'مخفية'}
                  </span>
                </div>

                <div className="hero-slide-body">
                  {isEditing ? (
                    <div className="hero-slide-edit">
                      <input type="text" className="input" placeholder="العنوان الرئيسي (اتركه فارغاً لإخفائه)" value={editTitle} onChange={(e) => setEditTitle(e.target.value)} maxLength={80} />
                      <input type="text" className="input" placeholder="النص الفرعي (اتركه فارغاً لإخفائه)" value={editSubtitle} onChange={(e) => setEditSubtitle(e.target.value)} maxLength={110} />
                      <div className="row-actions">
                        <button type="button" className="btn btn-primary btn-sm" style={{ flex: 1 }} disabled={isBusy} onClick={() => handleSaveText(slide.id)}>
                          {isBusy ? 'جاري الحفظ...' : 'حفظ'}
                        </button>
                        <button type="button" className="btn btn-outline btn-sm" disabled={isBusy} onClick={() => setEditingId(null)}>إلغاء</button>
                      </div>
                    </div>
                  ) : (
                    canEdit && (
                      <div className="row-actions">
                        <button type="button" className="btn btn-outline btn-sm" style={{ flex: 1 }} disabled={isBusy} onClick={() => startEdit(slide)}>تعديل النص</button>
                        <button type="button" className="btn btn-outline btn-sm" style={{ flex: 1 }} disabled={isBusy} onClick={() => { setReplaceTargetId(slide.id); replaceFileRef.current?.click(); }}>تغيير الصورة</button>
                        <button type="button" className="btn btn-outline btn-sm" disabled={isBusy} onClick={() => handleTogglePublish(slide)}>{slide.is_published ? 'إخفاء' : 'إظهار'}</button>
                        <button type="button" className="btn btn-danger btn-sm" disabled={isBusy} onClick={() => handleDelete(slide)}>حذف</button>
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
