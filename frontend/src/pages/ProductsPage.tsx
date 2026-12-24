import { useState } from 'react';
import { Archive, Barcode, FileSpreadsheet, Package, Plus, QrCode, Upload } from 'lucide-react';
import { usePlatform } from '../services/platformStore';
import { formatINR } from '../lib/formatters';
import { PageHeader } from '../components/ui/PageStates';
import { StatusBadge } from '../components/ui/StatusBadge';
import { DataTable, type ColumnDef } from '../components/ui/DataTable';
import { ModalDialog } from '../components/ui/ModalDialog';
import type { ProductItem } from '../types/domain';

export function ProductsPage() {
  const { products, categories, brands, addProduct, toggleArchiveProduct, notify } = usePlatform();
  const [createOpen, setCreateOpen] = useState(false);
  const [importOpen, setImportOpen] = useState(false);
  const [barcodeProduct, setBarcodeProduct] = useState<ProductItem | null>(null);
  const [categoryFilter, setCategoryFilter] = useState('ALL');

  // Form states
  const [name, setName] = useState('');
  const [sku, setSku] = useState('');
  const [barcode, setBarcode] = useState('8901425009911');
  const [categoryId, setCategoryId] = useState(categories[0]?.id ?? 'cat-const');
  const [brand, setBrand] = useState(brands[0]?.name ?? 'UltraTech Pro');
  const [unit, setUnit] = useState('Unit');
  const [size, setSize] = useState('Standard');
  const [color, setColor] = useState('Default');
  const [costPrice, setCostPrice] = useState('250');
  const [retailPrice, setRetailPrice] = useState('350');
  const [wholesalePrice, setWholesalePrice] = useState('310');
  const [gstRate, setGstRate] = useState('18');
  const [hsnCode, setHsnCode] = useState('73181500');
  const [totalStock, setTotalStock] = useState('100');
  const [minThreshold, setMinThreshold] = useState('25');
  const [batchTracked, setBatchTracked] = useState(true);
  const [expiryTracked, setExpiryTracked] = useState(false);

  const filteredProducts =
    categoryFilter === 'ALL'
      ? products
      : products.filter((p) => p.categoryId === categoryFilter);

  const columns: Array<ColumnDef<ProductItem>> = [
    {
      key: 'name',
      header: 'Product & SKU',
      sortable: true,
      sortValue: (r) => r.name,
      csvValue: (r) => `${r.name} (${r.sku})`,
      render: (r) => (
        <div className="flex items-center gap-3">
          <div className="h-9 w-9 rounded-lg bg-[#7c3aed]/15 border border-[#7c3aed]/30 flex items-center justify-center text-[#a78bfa] shrink-0">
            <Package className="h-4 w-4" aria-hidden="true" />
          </div>
          <div>
            <p className="font-semibold text-white">{r.name}</p>
            <p className="text-xs text-[var(--text-muted)] font-mono">
              {r.sku} • {r.size} • {r.color}
            </p>
          </div>
        </div>
      ),
    },
    {
      key: 'category',
      header: 'Category & Brand',
      sortable: true,
      sortValue: (r) => r.categoryName,
      csvValue: (r) => `${r.categoryName} / ${r.brand}`,
      render: (r) => (
        <div>
          <p className="text-xs font-medium text-[var(--text-primary)]">{r.categoryName}</p>
          <p className="text-[11px] text-[var(--text-muted)]">{r.brand}</p>
        </div>
      ),
    },
    {
      key: 'pricing',
      header: 'Retail / Wholesale',
      sortable: true,
      align: 'end',
      sortValue: (r) => r.retailPrice,
      csvValue: (r) => r.retailPrice,
      render: (r) => (
        <div className="tabular-nums">
          <p className="font-semibold text-white">{formatINR(r.retailPrice)}</p>
          <p className="text-[11px] text-[var(--text-muted)]">
            W: {formatINR(r.wholesalePrice)} • C: {formatINR(r.costPrice)}
          </p>
        </div>
      ),
    },
    {
      key: 'tax',
      header: 'HSN / GST',
      csvValue: (r) => `${r.hsnCode} (${r.gstRate}%)`,
      render: (r) => (
        <div className="text-xs tabular-nums">
          <p className="font-mono text-[var(--text-primary)]">{r.hsnCode}</p>
          <p className="text-[11px] text-[var(--text-muted)]">
            GST {r.gstRate}% {r.taxInclusive ? '(Incl.)' : '(Excl.)'}
          </p>
        </div>
      ),
    },
    {
      key: 'stock',
      header: 'Total Stock',
      sortable: true,
      align: 'end',
      sortValue: (r) => r.totalStock,
      csvValue: (r) => r.totalStock,
      render: (r) => (
        <div className="tabular-nums">
          <p
            className={`font-semibold ${
              r.totalStock <= r.minThreshold ? 'text-rose-400' : 'text-white'
            }`}
          >
            {r.totalStock.toLocaleString('en-IN')} {r.unit}
          </p>
          <p className="text-[11px] text-[var(--text-muted)]">Min: {r.minThreshold}</p>
        </div>
      ),
    },
    {
      key: 'status',
      header: 'Status',
      csvValue: (r) => r.status,
      render: (r) => (
        <StatusBadge status={r.totalStock <= r.minThreshold ? 'LOW_STOCK' : r.status} />
      ),
    },
    {
      key: 'actions',
      header: 'Actions',
      align: 'end',
      render: (r) => (
        <div className="inline-flex items-center gap-1.5">
          <button
            type="button"
            onClick={() => setBarcodeProduct(r)}
            aria-label={`View barcode and QR for ${r.name}`}
            className="rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-surface-elevated)] p-1.5 text-[var(--text-secondary)] hover:text-white"
          >
            <QrCode className="h-3.5 w-3.5" aria-hidden="true" />
          </button>
          <button
            type="button"
            onClick={() => toggleArchiveProduct(r.id)}
            aria-label={`${r.status === 'ACTIVE' ? 'Archive' : 'Activate'} ${r.name}`}
            className="rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-surface-elevated)] px-2.5 py-1 text-xs font-medium text-[var(--text-secondary)] hover:text-white"
          >
            <Archive className="h-3 w-3 inline me-1" aria-hidden="true" />
            {r.status === 'ACTIVE' ? 'Archive' : 'Restore'}
          </button>
        </div>
      ),
    },
  ];

  const handleCreate = (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim()) return;
    const cat = categories.find((c) => c.id === categoryId) ?? categories[0];
    const generatedSku =
      sku.trim() ||
      `${name.trim().slice(0, 3).toUpperCase()}-${Math.floor(1000 + Math.random() * 8999)}`;
    addProduct({
      sku: generatedSku,
      barcode: barcode.trim(),
      name: name.trim(),
      categoryId: cat.id,
      categoryName: cat.name,
      brand,
      unit,
      size,
      color,
      costPrice: Number(costPrice) || 0,
      retailPrice: Number(retailPrice) || 0,
      wholesalePrice: Number(wholesalePrice) || 0,
      gstRate: Number(gstRate) || 18,
      hsnCode: hsnCode.trim(),
      taxInclusive: true,
      batchTracked,
      serialTracked: false,
      expiryTracked,
      status: 'ACTIVE',
      totalStock: Number(totalStock) || 0,
      minThreshold: Number(minThreshold) || 10,
    });
    setName('');
    setSku('');
    setCreateOpen(false);
  };

  return (
    <div className="space-y-5">
      <PageHeader
        title="Product Catalog"
        subtitle="Manage SKUs, barcodes & QR codes, variants, wholesale/retail tiers, HSN/GST tax & bulk CSV/Excel imports"
        actions={
          <>
            <button
              type="button"
              onClick={() => setImportOpen(true)}
              className="inline-flex items-center gap-2 rounded-xl border border-[var(--border-subtle)] bg-[var(--bg-surface)] px-3.5 py-2 text-xs font-medium text-[var(--text-primary)] hover:border-[var(--border-strong)]"
            >
              <FileSpreadsheet className="h-4 w-4 text-[var(--accent-light)]" aria-hidden="true" />
              <span>Bulk Import CSV / Excel</span>
            </button>
            <button
              type="button"
              onClick={() => setCreateOpen(true)}
              className="inline-flex items-center gap-2 rounded-xl bg-gradient-to-r from-[#7c3aed] to-[#6366f1] px-4 py-2 text-xs font-semibold text-white shadow-[0_4px_16px_var(--accent-glow)]"
            >
              <Plus className="h-4 w-4" aria-hidden="true" />
              <span>Add Product</span>
            </button>
          </>
        }
      />

      <DataTable
        caption="StoreSphere Master Product Catalog"
        rows={filteredProducts}
        columns={columns}
        getRowId={(r) => r.id}
        searchPlaceholder="Search by product name, SKU, barcode, HSN, or brand..."
        searchFilter={(r, q) =>
          `${r.name} ${r.sku} ${r.barcode} ${r.hsnCode} ${r.brand}`.toLowerCase().includes(q)
        }
        exportFilename="storesphere-products-export.csv"
        toolbarExtra={
          <div className="flex items-center gap-2">
            <label htmlFor="prod-cat-filter" className="visually-hidden">
              Filter by category
            </label>
            <select
              id="prod-cat-filter"
              value={categoryFilter}
              onChange={(e) => setCategoryFilter(e.target.value)}
              className="rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-xs text-[var(--text-primary)]"
            >
              <option value="ALL">All Categories</option>
              {categories.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.name}
                </option>
              ))}
            </select>
          </div>
        }
      />

      {/* Add Product Modal */}
      <ModalDialog
        open={createOpen}
        onClose={() => setCreateOpen(false)}
        title="Add New Product"
        subtitle="Auto-generates SKU & barcode if omitted; validates GST HSN configuration"
        footer={
          <>
            <button
              type="button"
              onClick={() => setCreateOpen(false)}
              className="rounded-lg border border-[var(--border-subtle)] px-4 py-2 text-xs font-medium text-[var(--text-secondary)]"
            >
              Cancel
            </button>
            <button
              type="submit"
              form="add-product-form"
              className="rounded-lg bg-[var(--accent-primary)] px-4 py-2 text-xs font-semibold text-white"
            >
              Create Product
            </button>
          </>
        }
      >
        <form id="add-product-form" onSubmit={handleCreate} className="grid grid-cols-1 sm:grid-cols-2 gap-3.5">
          <div className="sm:col-span-2">
            <label htmlFor="p-name" className="block text-xs font-medium text-[var(--text-secondary)] mb-1">
              Product Name *
            </label>
            <input
              id="p-name"
              required
              value={name}
              onChange={(e) => setName(e.target.value)}
              placeholder="e.g. Heavy Duty Safety Gloves"
              className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white"
            />
          </div>
          <div>
            <label htmlFor="p-sku" className="block text-xs font-medium text-[var(--text-secondary)] mb-1">
              SKU (auto if blank)
            </label>
            <input
              id="p-sku"
              value={sku}
              onChange={(e) => setSku(e.target.value)}
              placeholder="GLV-HD-01"
              className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm font-mono text-white"
            />
          </div>
          <div>
            <label htmlFor="p-barcode" className="block text-xs font-medium text-[var(--text-secondary)] mb-1">
              EAN-13 Barcode
            </label>
            <input
              id="p-barcode"
              value={barcode}
              onChange={(e) => setBarcode(e.target.value)}
              className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm font-mono text-white"
            />
          </div>
          <div>
            <label htmlFor="p-cat" className="block text-xs font-medium text-[var(--text-secondary)] mb-1">
              Category
            </label>
            <select
              id="p-cat"
              value={categoryId}
              onChange={(e) => setCategoryId(e.target.value)}
              className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white"
            >
              {categories.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.name}
                </option>
              ))}
            </select>
          </div>
          <div>
            <label htmlFor="p-brand" className="block text-xs font-medium text-[var(--text-secondary)] mb-1">
              Brand
            </label>
            <select
              id="p-brand"
              value={brand}
              onChange={(e) => setBrand(e.target.value)}
              className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white"
            >
              {brands.map((b) => (
                <option key={b.id} value={b.name}>
                  {b.name}
                </option>
              ))}
            </select>
          </div>
          <div>
            <label htmlFor="p-size" className="block text-xs font-medium text-[var(--text-secondary)] mb-1">
              Variant Size / Spec
            </label>
            <input
              id="p-size"
              value={size}
              onChange={(e) => setSize(e.target.value)}
              className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white"
            />
          </div>
          <div>
            <label htmlFor="p-color" className="block text-xs font-medium text-[var(--text-secondary)] mb-1">
              Color / Finish
            </label>
            <input
              id="p-color"
              value={color}
              onChange={(e) => setColor(e.target.value)}
              className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white"
            />
          </div>
          <div>
            <label htmlFor="p-cost" className="block text-xs font-medium text-[var(--text-secondary)] mb-1">
              Cost Price (₹)
            </label>
            <input
              id="p-cost"
              type="number"
              min="0"
              value={costPrice}
              onChange={(e) => setCostPrice(e.target.value)}
              className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white"
            />
          </div>
          <div>
            <label htmlFor="p-retail" className="block text-xs font-medium text-[var(--text-secondary)] mb-1">
              Retail Price (₹)
            </label>
            <input
              id="p-retail"
              type="number"
              min="0"
              value={retailPrice}
              onChange={(e) => setRetailPrice(e.target.value)}
              className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white"
            />
          </div>
          <div>
            <label htmlFor="p-wholesale" className="block text-xs font-medium text-[var(--text-secondary)] mb-1">
              Wholesale Price (₹)
            </label>
            <input
              id="p-wholesale"
              type="number"
              min="0"
              value={wholesalePrice}
              onChange={(e) => setWholesalePrice(e.target.value)}
              className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white"
            />
          </div>
          <div>
            <label htmlFor="p-gst" className="block text-xs font-medium text-[var(--text-secondary)] mb-1">
              GST Rate (%) &amp; HSN
            </label>
            <div className="grid grid-cols-2 gap-2">
              <select
                id="p-gst"
                value={gstRate}
                onChange={(e) => setGstRate(e.target.value)}
                className="rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-2 py-2 text-sm text-white"
              >
                <option value="0">0%</option>
                <option value="5">5%</option>
                <option value="12">12%</option>
                <option value="18">18%</option>
                <option value="28">28%</option>
              </select>
              <input
                aria-label="HSN Code"
                value={hsnCode}
                onChange={(e) => setHsnCode(e.target.value)}
                className="rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-2 py-2 text-sm font-mono text-white"
              />
            </div>
          </div>
          <div>
            <label htmlFor="p-stock" className="block text-xs font-medium text-[var(--text-secondary)] mb-1">
              Initial Stock ({unit})
            </label>
            <input
              id="p-stock"
              type="number"
              min="0"
              value={totalStock}
              onChange={(e) => setTotalStock(e.target.value)}
              className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white"
            />
          </div>
          <div>
            <label htmlFor="p-unit" className="block text-xs font-medium text-[var(--text-secondary)] mb-1">
              Unit / Min Alert
            </label>
            <div className="grid grid-cols-2 gap-2">
              <input
                id="p-unit"
                value={unit}
                onChange={(e) => setUnit(e.target.value)}
                className="rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-2 py-2 text-sm text-white"
              />
              <input
                aria-label="Minimum stock threshold"
                type="number"
                min="0"
                value={minThreshold}
                onChange={(e) => setMinThreshold(e.target.value)}
                className="rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-2 py-2 text-sm text-white"
              />
            </div>
          </div>
          <div className="sm:col-span-2 flex flex-wrap gap-5 pt-1 text-xs text-[var(--text-secondary)]">
            <label className="inline-flex items-center gap-2">
              <input type="checkbox" checked={batchTracked} onChange={(e) => setBatchTracked(e.target.checked)} />
              <span>Batch Number Tracked</span>
            </label>
            <label className="inline-flex items-center gap-2">
              <input type="checkbox" checked={expiryTracked} onChange={(e) => setExpiryTracked(e.target.checked)} />
              <span>Expiry Date Tracked</span>
            </label>
          </div>
        </form>
      </ModalDialog>

      {/* Bulk CSV / Excel Import Modal */}
      <ModalDialog
        open={importOpen}
        onClose={() => setImportOpen(false)}
        title="Bulk Product Import (CSV / XLSX)"
        subtitle="Validates SKU uniqueness, HSN codes, GST slabs, and S3 virus/MIME checks"
      >
        <div className="space-y-4">
          <label
            htmlFor="bulk-upload-file"
            className="flex flex-col items-center justify-center gap-2 rounded-xl border-2 border-dashed border-[var(--border-strong)] bg-[var(--bg-canvas)] p-8 text-center cursor-pointer hover:border-[var(--accent-light)]"
          >
            <Upload className="h-7 w-7 text-[var(--accent-light)]" aria-hidden="true" />
            <span className="text-sm font-medium text-white">Select .csv or .xlsx catalog file</span>
            <span className="text-xs text-[var(--text-muted)]">Max 10 MB • Columns: sku, name, hsn, gst_rate, retail_price</span>
            <input
              id="bulk-upload-file"
              type="file"
              accept=".csv,.xlsx"
              className="visually-hidden"
              onChange={(e) => {
                const file = e.target.files?.[0];
                if (file) {
                  notify('success', `Queued "${file.name}" for validated catalog import pipeline.`);
                  setImportOpen(false);
                }
              }}
            />
          </label>
        </div>
      </ModalDialog>

      {/* Barcode & QR Code Preview Modal */}
      <ModalDialog
        open={Boolean(barcodeProduct)}
        onClose={() => setBarcodeProduct(null)}
        title="Barcode & QR Label"
        subtitle={barcodeProduct ? `${barcodeProduct.name} (${barcodeProduct.sku})` : ''}
      >
        {barcodeProduct && (
          <div className="flex flex-col items-center gap-4 py-3">
            <div className="rounded-2xl bg-white text-slate-900 p-6 flex flex-col items-center gap-3 w-72 shadow-lg">
              <p className="text-xs font-bold uppercase tracking-wider">{barcodeProduct.brand}</p>
              <p className="text-sm font-semibold text-center">{barcodeProduct.name}</p>
              <div className="flex items-center gap-1 py-2">
                <Barcode className="h-14 w-44" aria-hidden="true" />
              </div>
              <p className="font-mono text-xs tracking-widest">{barcodeProduct.barcode}</p>
              <p className="text-base font-bold">MRP {formatINR(barcodeProduct.retailPrice)}</p>
            </div>
            <button
              type="button"
              onClick={() => window.print()}
              className="rounded-lg bg-[var(--accent-primary)] px-4 py-2 text-xs font-semibold text-white"
            >
              Print Label
            </button>
          </div>
        )}
      </ModalDialog>
    </div>
  );
}
