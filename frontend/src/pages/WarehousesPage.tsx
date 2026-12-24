import { useState } from 'react';
import { Grid3X3, Plus, Warehouse } from 'lucide-react';
import { usePlatform } from '../services/platformStore';
import { PageHeader } from '../components/ui/PageStates';
import { StatusBadge } from '../components/ui/StatusBadge';
import { ModalDialog } from '../components/ui/ModalDialog';

export function WarehousesPage() {
  const { warehouses, addWarehouse } = usePlatform();
  const [modalOpen, setModalOpen] = useState(false);
  const [code, setCode] = useState('WH-CHN-D');
  const [name, setName] = useState('');
  const [city, setCity] = useState('');
  const [stateCode, setStateCode] = useState('33');
  const [capacity, setCapacity] = useState('30000');
  const [zones, setZones] = useState('4');

  const handleAdd = (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim() || !city.trim()) return;
    addWarehouse({
      code: code.trim(),
      name: name.trim(),
      city: city.trim(),
      stateCode: stateCode.trim(),
      capacityUnits: Number(capacity) || 25000,
      zones: Number(zones) || 4,
      active: true,
    });
    setName('');
    setCity('');
    setModalOpen(false);
  };

  return (
    <div className="space-y-5">
      <PageHeader
        title="Warehouse Management"
        subtitle="Monitor regional fulfillment capacity, zone/aisle/bin allocations & store stock replenishment"
        actions={
          <button
            type="button"
            onClick={() => setModalOpen(true)}
            className="inline-flex items-center gap-2 rounded-xl bg-gradient-to-r from-[#7c3aed] to-[#6366f1] px-4 py-2 text-xs font-semibold text-white"
          >
            <Plus className="h-4 w-4" aria-hidden="true" />
            <span>Add Warehouse</span>
          </button>
        }
      />

      <section aria-label="Warehouse Network" className="grid grid-cols-1 lg:grid-cols-3 gap-4">
        {warehouses.map((wh) => {
          const pct = Math.round((wh.occupiedUnits / wh.capacityUnits) * 100);
          return (
            <article key={wh.id} className="surface-card p-5 space-y-4">
              <div className="flex items-start justify-between gap-2">
                <div className="flex items-center gap-3">
                  <div className="h-10 w-10 rounded-xl bg-[#7c3aed]/20 flex items-center justify-center text-[#a78bfa]">
                    <Warehouse className="h-5 w-5" aria-hidden="true" />
                  </div>
                  <div>
                    <h2 className="text-sm font-semibold text-white">{wh.name}</h2>
                    <p className="text-xs text-[var(--text-muted)] font-mono">
                      {wh.code} • {wh.city} ({wh.zones} zones)
                    </p>
                  </div>
                </div>
                <StatusBadge status={wh.active ? 'ACTIVE' : 'CLOSED'} />
              </div>

              <div className="space-y-1.5">
                <div className="flex items-center justify-between text-xs">
                  <span className="text-[var(--text-secondary)]">Capacity Utilization</span>
                  <span className="font-semibold text-white tabular-nums">
                    {wh.occupiedUnits.toLocaleString('en-IN')} / {wh.capacityUnits.toLocaleString('en-IN')} ({pct}%)
                  </span>
                </div>
                <div className="h-2 rounded-full bg-[#1e2336] overflow-hidden">
                  <div
                    className="h-full rounded-full bg-gradient-to-r from-[#7c3aed] to-[#6366f1]"
                    style={{ width: `${Math.min(100, pct)}%` }}
                  />
                </div>
              </div>

              <div className="space-y-2 pt-2 border-t border-[var(--border-subtle)]">
                <p className="text-[11px] font-semibold uppercase tracking-wider text-[var(--text-muted)] flex items-center gap-1.5">
                  <Grid3X3 className="h-3.5 w-3.5" aria-hidden="true" />
                  Active Bins &amp; Racks
                </p>
                {wh.bins.length === 0 ? (
                  <p className="text-xs text-[var(--text-muted)]">No bins allocated yet.</p>
                ) : (
                  <ul className="space-y-1.5">
                    {wh.bins.map((b) => (
                      <li
                        key={b.code}
                        className="flex items-center justify-between rounded-lg bg-[var(--bg-canvas)]/70 px-3 py-2 text-xs"
                      >
                        <div>
                          <span className="font-mono font-semibold text-[#c4b5fd]">{b.code}</span>
                          <span className="text-[var(--text-muted)] ms-2">
                            {b.zone} • {b.sku}
                          </span>
                        </div>
                        <span className="font-semibold text-white tabular-nums">{b.qty}</span>
                      </li>
                    ))}
                  </ul>
                )}
              </div>
            </article>
          );
        })}
      </section>

      <ModalDialog
        open={modalOpen}
        onClose={() => setModalOpen(false)}
        title="Register New Warehouse"
        footer={
          <>
            <button type="button" onClick={() => setModalOpen(false)} className="rounded-lg border border-[var(--border-subtle)] px-4 py-2 text-xs">Cancel</button>
            <button type="submit" form="wh-form" className="rounded-lg bg-[var(--accent-primary)] px-4 py-2 text-xs font-semibold text-white">Save Warehouse</button>
          </>
        }
      >
        <form id="wh-form" onSubmit={handleAdd} className="grid grid-cols-2 gap-3.5">
          <div className="col-span-2">
            <label htmlFor="wh-name" className="block text-xs text-[var(--text-secondary)] mb-1">Warehouse Name *</label>
            <input id="wh-name" required value={name} onChange={(e) => setName(e.target.value)} placeholder="Warehouse D (Sriperumbudur)" className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white" />
          </div>
          <div>
            <label htmlFor="wh-code" className="block text-xs text-[var(--text-secondary)] mb-1">Code</label>
            <input id="wh-code" required value={code} onChange={(e) => setCode(e.target.value)} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm font-mono text-white" />
          </div>
          <div>
            <label htmlFor="wh-city" className="block text-xs text-[var(--text-secondary)] mb-1">City *</label>
            <input id="wh-city" required value={city} onChange={(e) => setCity(e.target.value)} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white" />
          </div>
          <div>
            <label htmlFor="wh-cap" className="block text-xs text-[var(--text-secondary)] mb-1">Capacity (Units)</label>
            <input id="wh-cap" type="number" value={capacity} onChange={(e) => setCapacity(e.target.value)} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white" />
          </div>
          <div>
            <label htmlFor="wh-zones" className="block text-xs text-[var(--text-secondary)] mb-1">Zones</label>
            <input id="wh-zones" type="number" value={zones} onChange={(e) => setZones(e.target.value)} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white" />
          </div>
          <input type="hidden" value={stateCode} onChange={(e) => setStateCode(e.target.value)} />
        </form>
      </ModalDialog>
    </div>
  );
}
