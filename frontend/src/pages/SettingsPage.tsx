import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { Save } from 'lucide-react';
import { usePlatform } from '../services/platformStore';
import { PageHeader } from '../components/ui/PageStates';

type SettingsTab = 'general' | 'automation' | 'payments' | 'security';

export function SettingsPage() {
  const [searchParams] = useSearchParams();
  const { settings, updateSettings } = usePlatform();
  const initial = (searchParams.get('tab') as SettingsTab) || 'general';
  const [tab, setTab] = useState<SettingsTab>(
    ['general', 'automation', 'payments', 'security'].includes(initial) ? initial : 'general'
  );

  useEffect(() => {
    const p = searchParams.get('tab') as SettingsTab | null;
    if (p && ['general', 'automation', 'payments', 'security'].includes(p)) {
      setTab(p);
    }
  }, [searchParams]);

  const [form, setForm] = useState(settings);

  const handleSave = (e: React.FormEvent) => {
    e.preventDefault();
    updateSettings(form);
  };

  return (
    <div className="space-y-5">
      <PageHeader
        title="Platform Settings & Automation"
        subtitle="Configure organization tax rules, automated stock reordering, payment gateways & session security"
      />

      <div className="inline-flex flex-wrap rounded-xl border border-[var(--border-subtle)] bg-[var(--bg-surface)] p-1 text-xs gap-1">
        {[
          { id: 'general', label: 'Organization & GST' },
          { id: 'automation', label: 'Reorder Automation' },
          { id: 'payments', label: 'Payment Gateways' },
          { id: 'security', label: 'Security & Sessions' },
        ].map((t) => (
          <button
            key={t.id}
            type="button"
            onClick={() => setTab(t.id as SettingsTab)}
            className={`px-3.5 py-1.5 rounded-lg font-medium ${
              tab === t.id ? 'bg-[#7c3aed] text-white' : 'text-[var(--text-secondary)] hover:text-white'
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>

      <form onSubmit={handleSave} className="surface-card p-6 max-w-3xl space-y-5">
        {tab === 'general' && (
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div className="sm:col-span-2">
              <label htmlFor="set-org" className="block text-xs text-[var(--text-secondary)] mb-1">Organization Legal Name</label>
              <input
                id="set-org"
                value={form.organizationName}
                onChange={(e) => setForm({ ...form, organizationName: e.target.value })}
                className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white"
              />
            </div>
            <div>
              <label htmlFor="set-curr" className="block text-xs text-[var(--text-secondary)] mb-1">Primary Currency</label>
              <input
                id="set-curr"
                value={form.defaultCurrency}
                onChange={(e) => setForm({ ...form, defaultCurrency: e.target.value })}
                className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm font-mono text-white"
              />
            </div>
            <div>
              <label htmlFor="set-gst" className="block text-xs text-[var(--text-secondary)] mb-1">Default GST Home State</label>
              <input
                id="set-gst"
                value={form.defaultGstState}
                onChange={(e) => setForm({ ...form, defaultGstState: e.target.value })}
                className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white"
              />
            </div>
          </div>
        )}

        {tab === 'automation' && (
          <div className="space-y-4 text-sm">
            <label className="flex items-center gap-3">
              <input
                type="checkbox"
                checked={form.autoReorderEnabled}
                onChange={(e) => setForm({ ...form, autoReorderEnabled: e.target.checked })}
              />
              <span>Enable automated PO draft creation when stock drops below min threshold</span>
            </label>
            <label className="flex items-center gap-3">
              <input
                type="checkbox"
                checked={form.lowStockEmailAlerts}
                onChange={(e) => setForm({ ...form, lowStockEmailAlerts: e.target.checked })}
              />
              <span>Dispatch low-stock WebSocket &amp; email alerts to Store/Inventory Managers</span>
            </label>
            <label className="flex items-center gap-3">
              <input
                type="checkbox"
                checked={form.allowNegativeStockGlobal}
                onChange={(e) => setForm({ ...form, allowNegativeStockGlobal: e.target.checked })}
              />
              <span>Allow negative stock globally (not recommended — keep unchecked to prevent overselling)</span>
            </label>
            <div className="max-w-xs">
              <label htmlFor="set-lead" className="block text-xs text-[var(--text-secondary)] mb-1">Default Supplier Lead Days</label>
              <input
                id="set-lead"
                type="number"
                min="1"
                value={form.reorderLeadDays}
                onChange={(e) => setForm({ ...form, reorderLeadDays: Number(e.target.value) || 1 })}
                className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white"
              />
            </div>
          </div>
        )}

        {tab === 'payments' && (
          <div className="space-y-4 text-sm">
            <div className="rounded-xl bg-[var(--bg-canvas)]/70 border border-[var(--border-subtle)] p-4 space-y-2">
              <label className="flex items-center gap-2.5 font-semibold text-white">
                <input
                  type="checkbox"
                  checked={form.razorpayEnabled}
                  onChange={(e) => setForm({ ...form, razorpayEnabled: e.target.checked })}
                />
                <span>Razorpay India (UPI / Cards / NetBanking)</span>
              </label>
              <p className="text-xs text-[var(--text-muted)] font-mono">
                Key ID: {form.razorpayKeyMasked} • Webhook Signature: HMAC-SHA256 Verified Server-Side
              </p>
            </div>
            <div className="rounded-xl bg-[var(--bg-canvas)]/70 border border-[var(--border-subtle)] p-4 space-y-2">
              <label className="flex items-center gap-2.5 font-semibold text-white">
                <input
                  type="checkbox"
                  checked={form.stripeEnabled}
                  onChange={(e) => setForm({ ...form, stripeEnabled: e.target.checked })}
                />
                <span>Stripe International Cards</span>
              </label>
              <p className="text-xs text-[var(--text-muted)] font-mono">
                Publishable Key: {form.stripeKeyMasked} • Secret keys stored exclusively in Vault/K8s Secrets
              </p>
            </div>
          </div>
        )}

        {tab === 'security' && (
          <div className="space-y-4 text-sm">
            <label className="flex items-center gap-3">
              <input
                type="checkbox"
                checked={form.enforceMfaForAdmins}
                onChange={(e) => setForm({ ...form, enforceMfaForAdmins: e.target.checked })}
              />
              <span>Enforce MFA / Email OTP verification for Admin &amp; Accountant logins</span>
            </label>
            <div className="max-w-xs">
              <label htmlFor="set-timeout" className="block text-xs text-[var(--text-secondary)] mb-1">Access Token TTL / Idle Timeout (minutes)</label>
              <input
                id="set-timeout"
                type="number"
                min="5"
                value={form.sessionTimeoutMinutes}
                onChange={(e) => setForm({ ...form, sessionTimeoutMinutes: Number(e.target.value) || 15 })}
                className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white"
              />
            </div>
          </div>
        )}

        <div className="pt-3 border-t border-[var(--border-subtle)]">
          <button
            type="submit"
            className="inline-flex items-center gap-2 rounded-xl bg-gradient-to-r from-[#7c3aed] to-[#6366f1] px-5 py-2.5 text-xs font-semibold text-white"
          >
            <Save className="h-4 w-4" aria-hidden="true" />
            <span>Save Configuration</span>
          </button>
        </div>
      </form>
    </div>
  );
}
