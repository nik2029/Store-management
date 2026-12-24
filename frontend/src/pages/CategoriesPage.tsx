import { useState } from 'react';
import { FolderTree, Plus, Tag } from 'lucide-react';
import { usePlatform } from '../services/platformStore';
import { PageHeader } from '../components/ui/PageStates';
import { StatusBadge } from '../components/ui/StatusBadge';
import { ModalDialog } from '../components/ui/ModalDialog';

export function CategoriesPage() {
  const { categories, brands, addCategory, addBrand } = usePlatform();
  const [tab, setTab] = useState<'categories' | 'brands' | 'units'>('categories');
  const [catModalOpen, setCatModalOpen] = useState(false);
  const [brandModalOpen, setBrandModalOpen] = useState(false);

  const [catName, setCatName] = useState('');
  const [parentId, setParentId] = useState<string>('');
  const [hsnDefault, setHsnDefault] = useState('7318');
  const [gstRate, setGstRate] = useState('18');
  const [brandName, setBrandName] = useState('');
  const [brandOrigin, setBrandOrigin] = useState('India');

  const roots = categories.filter((c) => !c.parentId);

  const handleAddCategory = (e: React.FormEvent) => {
    e.preventDefault();
    if (!catName.trim()) return;
    addCategory({
      name: catName.trim(),
      slug: catName.trim().toLowerCase().replace(/\s+/g, '-'),
      parentId: parentId || null,
      hsnDefault: hsnDefault.trim(),
      gstRate: Number(gstRate) || 18,
      color: '#7c3aed',
      active: true,
    });
    setCatName('');
    setCatModalOpen(false);
  };

  const handleAddBrand = (e: React.FormEvent) => {
    e.preventDefault();
    if (!brandName.trim()) return;
    addBrand({ name: brandName.trim(), origin: brandOrigin.trim(), active: true });
    setBrandName('');
    setBrandModalOpen(false);
  };

  return (
    <div className="space-y-5">
      <PageHeader
        title="Categories, Brands & Units"
        subtitle="Manage multi-level category trees, default HSN/GST mappings, manufacturer brands & measurement units"
        actions={
          <button
            type="button"
            onClick={() => (tab === 'brands' ? setBrandModalOpen(true) : setCatModalOpen(true))}
            className="inline-flex items-center gap-2 rounded-xl bg-gradient-to-r from-[#7c3aed] to-[#6366f1] px-4 py-2 text-xs font-semibold text-white"
          >
            <Plus className="h-4 w-4" aria-hidden="true" />
            <span>{tab === 'brands' ? 'Add Brand' : 'Add Category'}</span>
          </button>
        }
      />

      <div className="inline-flex rounded-xl border border-[var(--border-subtle)] bg-[var(--bg-surface)] p-1 text-xs">
        {(['categories', 'brands', 'units'] as const).map((t) => (
          <button
            key={t}
            type="button"
            onClick={() => setTab(t)}
            className={`px-4 py-1.5 rounded-lg font-medium capitalize transition-colors ${
              tab === t ? 'bg-[#7c3aed] text-white' : 'text-[var(--text-secondary)] hover:text-white'
            }`}
          >
            {t}
          </button>
        ))}
      </div>

      {tab === 'categories' && (
        <section aria-label="Category Hierarchy" className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4">
          {roots.map((root) => {
            const children = categories.filter((c) => c.parentId === root.id);
            return (
              <article key={root.id} className="surface-card p-5 space-y-3">
                <div className="flex items-start justify-between gap-2">
                  <div className="flex items-center gap-2.5">
                    <div
                      className="h-9 w-9 rounded-lg flex items-center justify-center text-white"
                      style={{ backgroundColor: `${root.color}30`, border: `1px solid ${root.color}60` }}
                    >
                      <FolderTree className="h-4 w-4" aria-hidden="true" />
                    </div>
                    <div>
                      <h2 className="text-sm font-semibold text-white">{root.name}</h2>
                      <p className="text-xs text-[var(--text-muted)] font-mono">
                        HSN {root.hsnDefault} • GST {root.gstRate}%
                      </p>
                    </div>
                  </div>
                  <StatusBadge status={root.active ? 'ACTIVE' : 'ARCHIVED'} />
                </div>

                <div className="flex items-center justify-between text-xs text-[var(--text-secondary)] pt-1">
                  <span>{root.productCount} products</span>
                  <span className="tabular-nums">{root.stockSharePct}% of stock</span>
                </div>

                {children.length > 0 && (
                  <div className="pt-2 border-t border-[var(--border-subtle)] space-y-1.5">
                    <p className="text-[11px] font-semibold uppercase tracking-wider text-[var(--text-muted)]">
                      Subcategories
                    </p>
                    <ul className="space-y-1">
                      {children.map((sub) => (
                        <li
                          key={sub.id}
                          className="flex items-center justify-between text-xs rounded-lg bg-[var(--bg-canvas)]/60 px-3 py-1.5"
                        >
                          <span className="text-white">{sub.name}</span>
                          <span className="text-[var(--text-muted)]">{sub.productCount} SKUs</span>
                        </li>
                      ))}
                    </ul>
                  </div>
                )}
              </article>
            );
          })}
        </section>
      )}

      {tab === 'brands' && (
        <section aria-label="Brands Directory" className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
          {brands.map((b) => (
            <article key={b.id} className="surface-card p-5 flex items-center justify-between">
              <div className="flex items-center gap-3">
                <div className="h-10 w-10 rounded-xl bg-[#7c3aed]/20 flex items-center justify-center text-[#a78bfa]">
                  <Tag className="h-4 w-4" aria-hidden="true" />
                </div>
                <div>
                  <h2 className="text-sm font-semibold text-white">{b.name}</h2>
                  <p className="text-xs text-[var(--text-muted)]">
                    Origin: {b.origin} • {b.productCount} products
                  </p>
                </div>
              </div>
              <StatusBadge status={b.active ? 'ACTIVE' : 'ARCHIVED'} />
            </article>
          ))}
        </section>
      )}

      {tab === 'units' && (
        <section aria-label="Measurement Units" className="surface-card p-5">
          <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
            {[
              { code: 'PCS', name: 'Piece / Unit', fractional: 'No' },
              { code: 'BAG', name: '50kg Industrial Bag', fractional: 'No' },
              { code: 'KG', name: 'Kilogram', fractional: 'Yes (0.001)' },
              { code: 'LTR', name: 'Litre', fractional: 'Yes (0.001)' },
              { code: 'BOX', name: 'Carton / Box', fractional: 'No' },
              { code: 'MTR', name: 'Meter / Length', fractional: 'Yes (0.01)' },
              { code: 'SHT', name: 'Plywood / Metal Sheet', fractional: 'No' },
              { code: 'BKT', name: 'Paint Bucket', fractional: 'No' },
            ].map((u) => (
              <div key={u.code} className="rounded-xl border border-[var(--border-subtle)] bg-[var(--bg-canvas)]/70 p-3.5">
                <p className="font-mono text-xs font-bold text-[#c4b5fd]">{u.code}</p>
                <p className="text-sm font-medium text-white mt-0.5">{u.name}</p>
                <p className="text-[11px] text-[var(--text-muted)] mt-1">Fractional: {u.fractional}</p>
              </div>
            ))}
          </div>
        </section>
      )}

      <ModalDialog
        open={catModalOpen}
        onClose={() => setCatModalOpen(false)}
        title="Create Category / Subcategory"
        footer={
          <>
            <button type="button" onClick={() => setCatModalOpen(false)} className="rounded-lg border border-[var(--border-subtle)] px-4 py-2 text-xs">
              Cancel
            </button>
            <button type="submit" form="cat-form" className="rounded-lg bg-[var(--accent-primary)] px-4 py-2 text-xs font-semibold text-white">
              Save Category
            </button>
          </>
        }
      >
        <form id="cat-form" onSubmit={handleAddCategory} className="space-y-3.5">
          <div>
            <label htmlFor="cat-name" className="block text-xs text-[var(--text-secondary)] mb-1">Category Name *</label>
            <input id="cat-name" required value={catName} onChange={(e) => setCatName(e.target.value)} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white" />
          </div>
          <div>
            <label htmlFor="cat-parent" className="block text-xs text-[var(--text-secondary)] mb-1">Parent Category (optional)</label>
            <select id="cat-parent" value={parentId} onChange={(e) => setParentId(e.target.value)} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white">
              <option value="">Top-Level Category</option>
              {roots.map((r) => (
                <option key={r.id} value={r.id}>{r.name}</option>
              ))}
            </select>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label htmlFor="cat-hsn" className="block text-xs text-[var(--text-secondary)] mb-1">Default HSN</label>
              <input id="cat-hsn" value={hsnDefault} onChange={(e) => setHsnDefault(e.target.value)} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm font-mono text-white" />
            </div>
            <div>
              <label htmlFor="cat-gst" className="block text-xs text-[var(--text-secondary)] mb-1">Default GST (%)</label>
              <input id="cat-gst" type="number" value={gstRate} onChange={(e) => setGstRate(e.target.value)} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white" />
            </div>
          </div>
        </form>
      </ModalDialog>

      <ModalDialog
        open={brandModalOpen}
        onClose={() => setBrandModalOpen(false)}
        title="Register Brand"
        footer={
          <>
            <button type="button" onClick={() => setBrandModalOpen(false)} className="rounded-lg border border-[var(--border-subtle)] px-4 py-2 text-xs">Cancel</button>
            <button type="submit" form="brand-form" className="rounded-lg bg-[var(--accent-primary)] px-4 py-2 text-xs font-semibold text-white">Save Brand</button>
          </>
        }
      >
        <form id="brand-form" onSubmit={handleAddBrand} className="space-y-3.5">
          <div>
            <label htmlFor="b-name" className="block text-xs text-[var(--text-secondary)] mb-1">Brand Name *</label>
            <input id="b-name" required value={brandName} onChange={(e) => setBrandName(e.target.value)} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white" />
          </div>
          <div>
            <label htmlFor="b-origin" className="block text-xs text-[var(--text-secondary)] mb-1">Country of Origin</label>
            <input id="b-origin" value={brandOrigin} onChange={(e) => setBrandOrigin(e.target.value)} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white" />
          </div>
        </form>
      </ModalDialog>
    </div>
  );
}
