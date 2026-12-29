import React, { useEffect, useMemo, useRef, useState } from 'react';
import { apiRequest, HeroMoodImage, HeroMoodKey, resolveMediaUrl, uploadImage } from '../api/client';

interface HeroMoodsTabProps {
  canEdit: boolean;
  items: HeroMoodImage[];
  customSubtitleAr: string;
  onReload: () => Promise<void> | void;
  onNotify: (msg: string, isErr?: boolean) => void;
}

const MOOD_META: {
  key: HeroMoodKey;
  label: string;
  subtitle: string;
  color: string;
  bg: string;
}[] = [
  { key: 'sunny', label: 'أجواء مشمسة وصافية', subtitle: 'تظهر تلقائياً في الأيام المشمسة والبحر الهادئ', color: '#D97706', bg: 'rgba(245, 158, 11, 0.12)' },
  { key: 'cloudy', label: 'أجواء غائمة أو معتدلة', subtitle: 'تظهر تلقائياً في الأجواء الغائمة واللطيفة', color: '#0284C7', bg: 'rgba(14, 165, 233, 0.12)' },
  { key: 'rainy', label: 'أجواء ممطرة وشتوية', subtitle: 'تظهر تلقائياً عند تساقط الأمطار أو الضباب', color: '#2563EB', bg: 'rgba(37, 99, 235, 0.12)' },
  { key: 'windy', label: 'رياح قوية أو بحر هائج', subtitle: 'تظهر تلقائياً عند اشتداد الرياح أو ارتفاع الأمواج', color: '#0F766E', bg: 'rgba(15, 118, 110, 0.12)' },
];

export const HeroMoodsTab: React.FC<HeroMoodsTabProps> = ({ canEdit, items, customSubtitleAr, onReload, onNotify }) => {
  const [selectedMood, setSelectedMood] = useState<HeroMoodKey>('sunny');
  const [uploading, setUploading] = useState(false);
  const [deletingId, setDeletingId] = useState<string | null>(null);
  const [captionAr, setCaptionAr] = useState('');
  const fileInputRef = useRef<HTMLInputElement | null>(null);
  const [subtitleInput, setSubtitleInput] = useState(customSubtitleAr || '');
  const [savingSubtitle, setSavingSubtitle] = useState(false);

  useEffect(() => {
    setSubtitleInput(customSubtitleAr || '');
  }, [customSubtitleAr]);

  const hasCustomSubtitle = Boolean((customSubtitleAr || '').trim());

  const handleSaveSubtitle = async () => {
    setSavingSubtitle(true);
    try {
      await apiRequest('/admin/hero-subtitle', {
        method: 'PUT',
        body: JSON.stringify({
          custom_subtitle_ar: subtitleInput.trim(),
          custom_subtitle_fr: '',
        }),
      });
      await onReload();
      onNotify(
        subtitleInput.trim()
          ? 'تم حفظ النص المخصص أسفل الهيرو بنجاح'
          : 'تمت استعادة النص الافتراضي أسفل الهيرو'
      );
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'تعذر حفظ النص المخصص', true);
    } finally {
      setSavingSubtitle(false);
    }
  };

  const handleClearSubtitle = async () => {
    setSavingSubtitle(true);
    try {
      await apiRequest('/admin/hero-subtitle', {
        method: 'PUT',
        body: JSON.stringify({
          custom_subtitle_ar: '',
          custom_subtitle_fr: '',
        }),
      });
      setSubtitleInput('');
      await onReload();
      onNotify('تم حذف النص المخصص واستعادة النص الافتراضي');
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'تعذر حذف النص المخصص', true);
    } finally {
      setSavingSubtitle(false);
    }
  };

  const grouped = useMemo(() => {
    const map: Record<HeroMoodKey, HeroMoodImage[]> = { sunny: [], cloudy: [], rainy: [], windy: [] };
    for (const item of items) {
      if (item.mood in map) map[item.mood].push(item);
    }
    return map;
  }, [items]);

  const currentMeta = MOOD_META.find((m) => m.key === selectedMood) || MOOD_META[0];
  const currentItems = grouped[selectedMood] || [];

  const handleUploadFiles = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const files = Array.from(e.target.files || []);
    if (files.length === 0) return;
    setUploading(true);
    let okCount = 0;
    try {
      for (const file of files) {
        const up = await uploadImage(file);
        await apiRequest('/admin/hero-moods', {
          method: 'POST',
          body: JSON.stringify({ mood: selectedMood, image_url: up.url, caption_ar: captionAr.trim(), caption_fr: '' }),
        });
        okCount++;
      }
      setCaptionAr('');
      await onReload();
      onNotify(`تمت إضافة ${okCount === 1 ? 'صورة واحدة' : `${okCount} صور`} بنجاح إلى «${currentMeta.label}»`);
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'تعذر رفع الصور', true);
    } finally {
      setUploading(false);
      if (fileInputRef.current) fileInputRef.current.value = '';
    }
  };

  const handleDelete = async (item: HeroMoodImage) => {
    if (!window.confirm('هل تريد حذف هذه الصورة من غلاف الأجواء؟')) return;
    setDeletingId(item.id);
    try {
      await apiRequest(`/admin/hero-moods/${item.id}`, { method: 'DELETE' });
      await onReload();
      onNotify('تم حذف الصورة بنجاح');
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'تعذر حذف الصورة', true);
    } finally {
      setDeletingId(null);
    }
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      <div className="panel" style={{ padding: 20 }}>
        <div style={{ display: 'flex', flexWrap: 'wrap', justifyContent: 'space-between', alignItems: 'center', gap: 12 }}>
          <div>
            <h2 style={{ margin: 0, fontSize: '1.15rem', fontWeight: 800 }}>النص المخصص أسفل الهيرو</h2>
            <p style={{ margin: '6px 0 0', opacity: 0.72, fontSize: '0.88rem', lineHeight: 1.6 }}>
              يظهر هذا النص تلقائياً تحت «اكتشف شطايبي» عندما لا توجد إعلانات أو تنويهات جديدة. عند حذفه أو تركه فارغاً يظهر النص الافتراضي: «جوهرة الساحل الشرقي الجزائري».
            </p>
          </div>
          <span
            style={{
              fontSize: '0.8rem',
              fontWeight: 700,
              padding: '4px 10px',
              borderRadius: 999,
              background: hasCustomSubtitle ? 'rgba(16, 185, 129, 0.14)' : 'rgba(148, 163, 184, 0.18)',
              color: hasCustomSubtitle ? '#047857' : '#475569',
              whiteSpace: 'nowrap',
            }}
          >
            {hasCustomSubtitle ? 'مفعّل حالياً' : 'الوضع الافتراضي'}
          </span>
        </div>

        <div style={{ display: 'flex', flexWrap: 'wrap', alignItems: 'center', gap: 10, marginTop: 14 }}>
          <div style={{ flex: '1 1 280px', display: 'flex', flexDirection: 'column', gap: 4 }}>
            <input
              type="text"
              value={subtitleInput}
              maxLength={90}
              disabled={!canEdit || savingSubtitle}
              onChange={(e) => setSubtitleInput(e.target.value)}
              placeholder="مثال: جوهرة الساحل الشرقي الجزائري"
              style={{
                width: '100%',
                padding: '10px 12px',
                borderRadius: 10,
                border: '1px solid rgba(148, 163, 184, 0.45)',
                fontSize: '0.92rem',
              }}
            />
            <span style={{ fontSize: '0.75rem', opacity: 0.65 }}>{subtitleInput.length}/90 حرف</span>
          </div>
          <button
            type="button"
            onClick={handleSaveSubtitle}
            disabled={!canEdit || savingSubtitle}
            style={{
              padding: '10px 16px',
              borderRadius: 10,
              border: 'none',
              background: '#0f766e',
              color: '#fff',
              fontWeight: 700,
              cursor: !canEdit || savingSubtitle ? 'not-allowed' : 'pointer',
            }}
          >
            {savingSubtitle ? 'جاري الحفظ...' : 'حفظ النص'}
          </button>
          {hasCustomSubtitle && (
            <button
              type="button"
              onClick={handleClearSubtitle}
              disabled={!canEdit || savingSubtitle}
              style={{
                padding: '10px 14px',
                borderRadius: 10,
                border: '1px solid rgba(220, 38, 38, 0.35)',
                background: 'rgba(220, 38, 38, 0.08)',
                color: '#b91c1c',
                fontWeight: 700,
                cursor: !canEdit || savingSubtitle ? 'not-allowed' : 'pointer',
              }}
            >
              حذف / استعادة الافتراضي
            </button>
          )}
        </div>
      </div>
      <div className="panel" style={{ padding: 20 }}>
        <div style={{ display: 'flex', flexWrap: 'wrap', justifyContent: 'space-between', alignItems: 'center', gap: 12 }}>
          <div>
            <h2 style={{ margin: 0, fontSize: '1.15rem', fontWeight: 800 }}>غلاف اليوم الذكي (صور الأجواء)</h2>
            <p style={{ margin: '6px 0 0', opacity: 0.72, fontSize: '0.88rem', lineHeight: 1.6 }}>
              ارفع عدة صور لكل حالة جوية في شطايبي (مثلاً 5 صور للجو الممطر و5 للمشمس). يختار التطبيق تلقائياً صورة مختلفة كل يوم تناسب الطقس الحالي، وفي حال تركت أي حالة فارغة يستخدم صور الشواطئ والمعالم تلقائياً.
            </p>
          </div>
          <div style={{ fontWeight: 800, fontSize: '0.9rem', opacity: 0.85 }}>الإجمالي: {items.length} صورة</div>
        </div>
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(190px, 1fr))', gap: 12 }}>
        {MOOD_META.map((m) => {
          const active = selectedMood === m.key;
          const count = grouped[m.key].length;
          return (
            <button
              key={m.key}
              type="button"
              onClick={() => setSelectedMood(m.key)}
              style={{
                textAlign: 'right', padding: '14px 16px', borderRadius: 16,
                border: active ? `2px solid ${m.color}` : '1px solid var(--border, rgba(15,23,42,0.12))',
                background: active ? m.bg : 'var(--surface, #fff)',
                cursor: 'pointer', display: 'flex', flexDirection: 'column', gap: 6, transition: 'all 160ms ease',
              }}
            >
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', width: '100%' }}>
                <span style={{ fontWeight: 800, fontSize: '0.94rem', color: 'inherit' }}>{m.label}</span>
                <span style={{ fontSize: '0.75rem', fontWeight: 800, padding: '2px 8px', borderRadius: 999, background: count > 0 ? m.color : 'rgba(100,116,139,0.2)', color: count > 0 ? '#fff' : 'inherit' }}>
                  {count} {count === 1 ? 'صورة' : 'صور'}
                </span>
              </div>
              <span style={{ fontSize: '0.76rem', opacity: 0.72, lineHeight: 1.4 }}>{m.subtitle}</span>
            </button>
          );
        })}
      </div>

      <div className="panel" style={{ padding: 20, display: 'flex', flexDirection: 'column', gap: 16 }}>
        <div style={{ display: 'flex', flexWrap: 'wrap', justifyContent: 'space-between', alignItems: 'center', gap: 12 }}>
          <div>
            <h3 style={{ margin: 0, fontSize: '1rem', fontWeight: 800, color: currentMeta.color }}>{currentMeta.label} ({currentItems.length})</h3>
            <div style={{ fontSize: '0.82rem', opacity: 0.7, marginTop: 4 }}>{currentMeta.subtitle}</div>
          </div>
          {canEdit && (
            <div style={{ display: 'flex', flexWrap: 'wrap', alignItems: 'center', gap: 10 }}>
              <input type="text" className="input" placeholder="وصف قصير اختياري (مثلاً: ميناء شطايبي)" value={captionAr} onChange={(e) => setCaptionAr(e.target.value)} style={{ minWidth: 210 }} />
              <input ref={fileInputRef} type="file" accept="image/*" multiple style={{ display: 'none' }} onChange={handleUploadFiles} />
              <button type="button" className="btn btn-primary" disabled={uploading} onClick={() => fileInputRef.current?.click()}>
                {uploading ? 'جاري الرفع والضغط...' : '+ رفع صورة أو عدة صور'}
              </button>
            </div>
          )}
        </div>

        {currentItems.length === 0 ? (
          <div style={{ padding: '36px 16px', textAlign: 'center', borderRadius: 16, border: '1px dashed rgba(100,116,139,0.35)', opacity: 0.78, fontSize: '0.9rem' }}>
            لا توجد صور مخصصة لهذه الحالة بعد. التطبيق يعرض حالياً صوراً تلقائية من الشواطئ أو المعالم.
          </div>
        ) : (
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(220px, 1fr))', gap: 14 }}>
            {currentItems.map((img) => {
              const src = resolveMediaUrl(img.image_url);
              return (
                <div key={img.id} style={{ borderRadius: 16, overflow: 'hidden', border: '1px solid var(--border, rgba(15,23,42,0.10))', background: 'var(--surface, #fff)', display: 'flex', flexDirection: 'column' }}>
                  <div style={{ position: 'relative', aspectRatio: '16 / 10', background: '#0f172a' }}>
                    {src && <img src={src} alt={img.caption_ar || currentMeta.label} style={{ width: '100%', height: '100%', objectFit: 'cover', display: 'block' }} loading="lazy" />}
                    {canEdit && (
                      <button type="button" disabled={deletingId === img.id} onClick={() => handleDelete(img)} style={{ position: 'absolute', top: 8, left: 8, border: 'none', borderRadius: 999, padding: '5px 10px', background: 'rgba(220, 38, 38, 0.92)', color: '#fff', fontSize: '0.74rem', fontWeight: 700, cursor: 'pointer' }}>
                        {deletingId === img.id ? '...' : 'حذف'}
                      </button>
                    )}
                  </div>
                  {img.caption_ar && <div style={{ padding: '8px 12px', fontSize: '0.82rem', fontWeight: 600 }}>{img.caption_ar}</div>}
                </div>
              );
            })}
          </div>
        )}
      </div>
    </div>
  );
};
