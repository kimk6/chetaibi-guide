import { useState, type FormEvent } from 'react';
import { apiRequest, type DirectoryCategory, type DirectoryItem } from '../api/client';
import { Modal } from './Modal';

interface Props {
  canEdit: boolean;
  items: DirectoryItem[];
  onReload: () => Promise<void>;
  onNotify: (msg: string, isErr?: boolean) => void;
}

const CAT_META: Record<DirectoryCategory, { label: string; bg: string; color: string }> = {
  admin: { label: 'الإدارة والأمن', bg: '#e0f2fe', color: '#0369a1' },
  health: { label: 'الصحة والإسعاف', bg: '#fee2e2', color: '#b91c1c' },
  transport: { label: 'النقل والمواصلات', bg: '#fef3c7', color: '#b45309' },
  education: { label: 'التعليم والثقافة', bg: '#ede9fe', color: '#6d28d9' },
  religion: { label: 'المساجد والمرافق الدينية', bg: '#d1fae5', color: '#047857' },
  tourism: { label: 'الميناء والسياحة', bg: '#cffafe', color: '#0e7490' },
  commerce: { label: 'التجارة والخدمات', bg: '#ffedd5', color: '#c2410c' },
  other: { label: 'مرافق أخرى', bg: '#f1f5f9', color: '#475569' },
};

const emptyForm = () => ({
  name_ar: '',
  category: 'admin' as DirectoryCategory,
  description_ar: '',
  address_ar: '',
  phone: '',
  opening_hours_ar: '',
  latitude: '',
  longitude: '',
  sort_order: '10',
  is_published: true,
});

export function DirectoryTab({ canEdit, items, onReload, onNotify }: Props) {
  const [filter, setFilter] = useState<'all' | DirectoryCategory>('all');
  const [modalOpen, setModalOpen] = useState(false);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [form, setForm] = useState(emptyForm());
  const [saving, setSaving] = useState(false);

  const visible = filter === 'all' ? items : items.filter((x) => x.category === filter);

  function openCreate() {
    setEditingId(null);
    setForm(emptyForm());
    setModalOpen(true);
  }

  function openEdit(item: DirectoryItem) {
    setEditingId(item.id);
    setForm({
      name_ar: item.name_ar,
      category: item.category,
      description_ar: item.description_ar || '',
      address_ar: item.address_ar || '',
      phone: item.phone || '',
      opening_hours_ar: item.opening_hours_ar || '',
      latitude: item.latitude != null ? String(item.latitude) : '',
      longitude: item.longitude != null ? String(item.longitude) : '',
      sort_order: String(item.sort_order ?? 10),
      is_published: Boolean(item.is_published),
    });
    setModalOpen(true);
  }

  async function handleSave(e: FormEvent) {
    e.preventDefault();
    setSaving(true);
    try {
      const lat = form.latitude.trim() === '' ? null : Number(form.latitude.trim());
      const lng = form.longitude.trim() === '' ? null : Number(form.longitude.trim());
      const payload = {
        name_ar: form.name_ar.trim(),
        name_fr: form.name_ar.trim(),
        category: form.category,
        description_ar: form.description_ar.trim(),
        description_fr: form.description_ar.trim(),
        address_ar: form.address_ar.trim(),
        phone: form.phone.trim(),
        opening_hours_ar: form.opening_hours_ar.trim(),
        latitude: lat != null && Number.isFinite(lat) ? lat : null,
        longitude: lng != null && Number.isFinite(lng) ? lng : null,
        sort_order: Number(form.sort_order) || 10,
        is_published: form.is_published,
      };
      if (editingId) {
        await apiRequest(`/admin/directory/${editingId}`, { method: 'PUT', body: JSON.stringify(payload) });
        onNotify('تم تحديث بيانات المرفق بنجاح');
      } else {
        await apiRequest('/admin/directory', { method: 'POST', body: JSON.stringify(payload) });
        onNotify('تمت إضافة المرفق إلى دليل شطايبي');
      }
      setModalOpen(false);
      await onReload();
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'تعذّر حفظ بيانات المرفق', true);
    } finally {
      setSaving(false);
    }
  }

  async function handleDelete(item: DirectoryItem) {
    if (!window.confirm(`حذف «${item.name_ar}» من دليل شطايبي؟`)) return;
    try {
      await apiRequest(`/admin/directory/${item.id}`, { method: 'DELETE' });
      await onReload();
      onNotify('تم حذف المرفق');
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'تعذّر الحذف', true);
    }
  }

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
      <div className="panel" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12 }}>
        <div>
          <h2 style={{ margin: 0 }}>دليل شطايبي (المرافق والمؤسسات)</h2>
          <p className="muted" style={{ margin: '4px 0 0' }}>
            أضف المرافق الحقيقية لبلدية شطايبي (عيادات، صيدليات، مدارس، مساجد، حافلات، إدارات) لتظهر في تبويب «دليل شطايبي» داخل التطبيق.
          </p>
        </div>
        {canEdit && (
          <button type="button" className="btn btn-primary" onClick={openCreate}>
            + إضافة مرفق أو مؤسسة
          </button>
        )}
      </div>

      <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
        <button
          type="button"
          className={`btn btn-sm ${filter === 'all' ? 'btn-primary' : 'btn-outline'}`}
          onClick={() => setFilter('all')}
        >
          الكل ({items.length})
        </button>
        {(Object.keys(CAT_META) as DirectoryCategory[]).map((k) => {
          const count = items.filter((x) => x.category === k).length;
          return (
            <button
              key={k}
              type="button"
              className={`btn btn-sm ${filter === k ? 'btn-primary' : 'btn-outline'}`}
              onClick={() => setFilter(k)}
            >
              {CAT_META[k].label} ({count})
            </button>
          );
        })}
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(280px, 1fr))', gap: 14 }}>
        {visible.map((item) => {
          const meta = CAT_META[item.category] || CAT_META.other;
          return (
            <div key={item.id} className="panel" style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: 8 }}>
                <span style={{ background: meta.bg, color: meta.color, padding: '3px 10px', borderRadius: 999, fontSize: 12, fontWeight: 700 }}>
                  {meta.label}
                </span>
                <span className={`badge ${item.is_published ? 'badge-ok' : 'badge-warn'}`}>
                  {item.is_published ? 'ظاهر' : 'مخفي'}
                </span>
              </div>
              <strong style={{ fontSize: 16 }}>{item.name_ar}</strong>
              {item.description_ar && <p className="muted" style={{ margin: 0, fontSize: 13 }}>{item.description_ar}</p>}
              {item.address_ar && <div style={{ fontSize: 13 }}>العنوان: {item.address_ar}</div>}
              {item.opening_hours_ar && <div style={{ fontSize: 13 }}>التوقيت: {item.opening_hours_ar}</div>}
              {item.phone && <div style={{ fontSize: 13 }}>الهاتف: <span className="ltr">{item.phone}</span></div>}
              {canEdit && (
                <div style={{ display: 'flex', gap: 8, marginTop: 'auto', paddingTop: 6 }}>
                  <button type="button" className="btn btn-sm" onClick={() => openEdit(item)}>تعديل</button>
                  <button type="button" className="btn btn-sm btn-danger" onClick={() => handleDelete(item)}>حذف</button>
                </div>
              )}
            </div>
          );
        })}
      </div>

      <Modal open={modalOpen} title={editingId ? 'تعديل بيانات المرفق' : 'إضافة مرفق جديد'} onClose={() => setModalOpen(false)}>
        <form onSubmit={handleSave} style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
          <label className="field">
            <span>اسم المرفق أو المؤسسة</span>
            <input required minLength={2} value={form.name_ar} onChange={(e) => setForm({ ...form, name_ar: e.target.value })} />
          </label>
          <label className="field">
            <span>التصنيف</span>
            <select value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value as DirectoryCategory })}>
              {(Object.keys(CAT_META) as DirectoryCategory[]).map((k) => (
                <option key={k} value={k}>{CAT_META[k].label}</option>
              ))}
            </select>
          </label>
          <label className="field">
            <span>وصف مختصر (اختياري)</span>
            <textarea rows={2} value={form.description_ar} onChange={(e) => setForm({ ...form, description_ar: e.target.value })} />
          </label>
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10 }}>
            <label className="field">
              <span>العنوان</span>
              <input value={form.address_ar} onChange={(e) => setForm({ ...form, address_ar: e.target.value })} />
            </label>
            <label className="field">
              <span>رقم الهاتف</span>
              <input className="ltr" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} />
            </label>
          </div>
          <label className="field">
            <span>أوقات العمل (اختياري)</span>
            <input value={form.opening_hours_ar} onChange={(e) => setForm({ ...form, opening_hours_ar: e.target.value })} placeholder="مثال: الأحد – الخميس: 08:00 – 16:30" />
          </label>
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10 }}>
            <label className="field">
              <span>خط العرض (Latitude)</span>
              <input className="ltr" placeholder="37.06504" value={form.latitude} onChange={(e) => setForm({ ...form, latitude: e.target.value })} />
            </label>
            <label className="field">
              <span>خط الطول (Longitude)</span>
              <input className="ltr" placeholder="7.37998" value={form.longitude} onChange={(e) => setForm({ ...form, longitude: e.target.value })} />
            </label>
          </div>
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10, alignItems: 'center' }}>
            <label className="field">
              <span>ترتيب الظهور</span>
              <input type="number" min={0} max={500} value={form.sort_order} onChange={(e) => setForm({ ...form, sort_order: e.target.value })} />
            </label>
            <label style={{ display: 'flex', alignItems: 'center', gap: 8, fontWeight: 600, marginTop: 18 }}>
              <input type="checkbox" checked={form.is_published} onChange={(e) => setForm({ ...form, is_published: e.target.checked })} />
              ظاهر في التطبيق
            </label>
          </div>
          <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 8, marginTop: 6 }}>
            <button type="button" className="btn btn-outline" onClick={() => setModalOpen(false)}>إلغاء</button>
            <button type="submit" className="btn btn-primary" disabled={saving}>
              {saving ? 'جاري الحفظ...' : editingId ? 'حفظ التعديلات' : 'إضافة'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
