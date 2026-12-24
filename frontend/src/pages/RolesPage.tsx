import { useState } from 'react';
import { Shield } from 'lucide-react';
import { usePlatform } from '../services/platformStore';
import { PageHeader } from '../components/ui/PageStates';
import { StatusBadge } from '../components/ui/StatusBadge';
import type { RoleCode } from '../types/domain';

const ALL_PERMISSIONS = [
  'ORG_MANAGE',
  'USER_WRITE',
  'ROLE_MANAGE',
  'STORE_READ',
  'STORE_WRITE',
  'STORE_LIFECYCLE',
  'PRODUCT_READ',
  'PRODUCT_WRITE',
  'INVENTORY_READ',
  'INVENTORY_ADJUST',
  'INVENTORY_TRANSFER',
  'WAREHOUSE_MANAGE',
  'GRN_RECEIVE',
  'PURCHASE_CREATE',
  'PURCHASE_APPROVE',
  'ORDER_CREATE',
  'ORDER_READ',
  'ORDER_TRANSITION',
  'POS_BILLING',
  'POS_SHIFT_MANAGE',
  'PAYMENT_REFUND',
  'CUSTOMER_READ',
  'CUSTOMER_WRITE',
  'INVOICE_READ',
  'INVOICE_ADJUST',
  'REPORT_EXPORT',
  'AUDIT_READ',
];

export function RolesPage() {
  const { roles, toggleRolePermission, notify } = usePlatform();
  const [selectedCode, setSelectedCode] = useState<RoleCode>('STORE_MANAGER');

  const activeRole = roles.find((r) => r.code === selectedCode) ?? roles[0];

  return (
    <div className="space-y-5">
      <PageHeader
        title="Roles & Granular Permissions (RBAC)"
        subtitle="Configure the 11 enterprise roles & fine-grained permission claims propagated via RS256 JWT tokens"
        actions={
          <button
            type="button"
            onClick={() => notify('success', `Saved permission matrix for ${activeRole.name}.`)}
            className="rounded-xl bg-gradient-to-r from-[#7c3aed] to-[#6366f1] px-4 py-2 text-xs font-semibold text-white"
          >
            Sync RBAC Policy to Gateway
          </button>
        }
      />

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-5">
        {/* Left: 11 Roles List */}
        <section aria-label="Roles List" className="lg:col-span-4 space-y-2">
          {roles.map((r) => {
            const selected = r.code === activeRole.code;
            return (
              <button
                key={r.code}
                type="button"
                onClick={() => setSelectedCode(r.code)}
                className={`w-full text-start rounded-xl border p-3.5 transition-colors ${
                  selected
                    ? 'border-[#7c3aed] bg-[#7c3aed]/15'
                    : 'border-[var(--border-subtle)] bg-[var(--bg-surface)] hover:border-[var(--border-strong)]'
                }`}
              >
                <div className="flex items-center justify-between gap-2">
                  <span className="text-sm font-semibold text-white">{r.name}</span>
                  <span className="text-[11px] font-mono text-[var(--accent-light)] tabular-nums">
                    {r.permissions.length} perms
                  </span>
                </div>
                <p className="text-xs text-[var(--text-secondary)] mt-1">{r.description}</p>
              </button>
            );
          })}
        </section>

        {/* Right: Permission Matrix */}
        <section aria-label="Permission Checkboxes" className="lg:col-span-8 surface-card p-5 space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-3 border-b border-[var(--border-subtle)] pb-3">
            <div className="flex items-center gap-2.5">
              <div className="h-9 w-9 rounded-lg bg-[#7c3aed]/20 flex items-center justify-center text-[#a78bfa]">
                <Shield className="h-5 w-5" aria-hidden="true" />
              </div>
              <div>
                <h2 className="text-base font-semibold text-white">{activeRole.name}</h2>
                <p className="text-xs text-[var(--text-muted)] font-mono">{activeRole.code}</p>
              </div>
            </div>
            <StatusBadge status={`${activeRole.permissions.length} GRANTED`} tone="violet" />
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 gap-2.5">
            {ALL_PERMISSIONS.map((perm) => {
              const checked = activeRole.permissions.includes(perm);
              const isLocked = activeRole.code === 'SUPER_ADMIN';
              return (
                <label
                  key={perm}
                  className={`flex items-center gap-2.5 rounded-xl border px-3 py-2.5 text-xs cursor-pointer transition-colors ${
                    checked
                      ? 'border-[#7c3aed]/50 bg-[#7c3aed]/15 text-white'
                      : 'border-[var(--border-subtle)] bg-[var(--bg-canvas)]/70 text-[var(--text-secondary)]'
                  }`}
                >
                  <input
                    type="checkbox"
                    checked={checked}
                    disabled={isLocked}
                    onChange={() => toggleRolePermission(activeRole.code, perm)}
                  />
                  <span className="font-mono text-[11px]">{perm}</span>
                </label>
              );
            })}
          </div>
        </section>
      </div>
    </div>
  );
}
