import { useState } from 'react';
import { Plus, ShieldOff, UserCheck } from 'lucide-react';
import { usePlatform } from '../services/platformStore';
import { PageHeader } from '../components/ui/PageStates';
import { StatusBadge } from '../components/ui/StatusBadge';
import { DataTable, type ColumnDef } from '../components/ui/DataTable';
import { ModalDialog } from '../components/ui/ModalDialog';
import type { RoleCode, StaffMember } from '../types/domain';

export function StaffPage() {
  const { staff, stores, roles, addStaff, notify } = usePlatform();
  const [modalOpen, setModalOpen] = useState(false);

  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [employeeCode, setEmployeeCode] = useState('EMP-052');
  const [role, setRole] = useState<RoleCode>('STORE_MANAGER');
  const [assignedStore, setAssignedStore] = useState(stores[0]?.name ?? 'Mumbai Warehouse & Flagship Store');

  const columns: Array<ColumnDef<StaffMember>> = [
    {
      key: 'name',
      header: 'Staff Member',
      sortable: true,
      sortValue: (r) => r.fullName,
      csvValue: (r) => `${r.employeeCode} - ${r.fullName}`,
      render: (r) => (
        <div className="flex items-center gap-3">
          <div className="h-9 w-9 rounded-lg bg-[#7c3aed]/15 flex items-center justify-center text-[#a78bfa] shrink-0">
            <UserCheck className="h-4 w-4" aria-hidden="true" />
          </div>
          <div>
            <p className="font-semibold text-white">{r.fullName}</p>
            <p className="text-xs text-[var(--text-muted)]">
              {r.employeeCode} • {r.email}
            </p>
          </div>
        </div>
      ),
    },
    {
      key: 'role',
      header: 'Role',
      csvValue: (r) => r.role,
      render: (r) => <StatusBadge status={r.role} tone="violet" />,
    },
    {
      key: 'stores',
      header: 'Assigned Stores',
      csvValue: (r) => r.assignedStores.join('; '),
      render: (r) => (
        <span className="text-xs text-[var(--text-secondary)]">
          {r.assignedStores.join(', ')}
        </span>
      ),
    },
    {
      key: 'sessions',
      header: 'Active Sessions',
      align: 'end',
      csvValue: (r) => r.activeSessions,
      render: (r) => <span className="tabular-nums font-medium text-white">{r.activeSessions}</span>,
    },
    {
      key: 'status',
      header: 'Status',
      csvValue: (r) => r.status,
      render: (r) => <StatusBadge status={r.status} />,
    },
    {
      key: 'actions',
      header: 'Sessions',
      align: 'end',
      render: (r) => (
        <button
          type="button"
          onClick={() => notify('info', `Revoked all active refresh tokens for ${r.fullName}.`)}
          className="inline-flex items-center gap-1 rounded-lg border border-rose-500/30 bg-rose-500/10 px-2.5 py-1 text-xs text-rose-300 hover:bg-rose-500/20"
        >
          <ShieldOff className="h-3 w-3" aria-hidden="true" />
          <span>Revoke Tokens</span>
        </button>
      ),
    },
  ];

  const handleAdd = (e: React.FormEvent) => {
    e.preventDefault();
    if (!fullName.trim() || !email.trim()) return;
    addStaff({
      employeeCode: employeeCode.trim(),
      fullName: fullName.trim(),
      email: email.trim(),
      role,
      assignedStores: [assignedStore],
      status: 'ACTIVE',
    });
    setFullName('');
    setEmail('');
    setModalOpen(false);
  };

  return (
    <div className="space-y-5">
      <PageHeader
        title="Staff & Multi-Store User Management"
        subtitle="Assign employees across multiple stores, enforce store-level RBAC boundaries & revoke active JWT sessions"
        actions={
          <button
            type="button"
            onClick={() => setModalOpen(true)}
            className="inline-flex items-center gap-2 rounded-xl bg-gradient-to-r from-[#7c3aed] to-[#6366f1] px-4 py-2 text-xs font-semibold text-white"
          >
            <Plus className="h-4 w-4" aria-hidden="true" />
            <span>Assign Staff Member</span>
          </button>
        }
      />

      <DataTable
        caption="Organization Staff Directory"
        rows={staff}
        columns={columns}
        getRowId={(r) => r.id}
        searchPlaceholder="Search staff by name, email, employee code, or store..."
        searchFilter={(r, q) =>
          `${r.fullName} ${r.email} ${r.employeeCode} ${r.role} ${r.assignedStores.join(' ')}`
            .toLowerCase()
            .includes(q)
        }
        exportFilename="storesphere-staff.csv"
      />

      <ModalDialog
        open={modalOpen}
        onClose={() => setModalOpen(false)}
        title="Invite & Assign Staff Member"
        footer={
          <>
            <button type="button" onClick={() => setModalOpen(false)} className="rounded-lg border border-[var(--border-subtle)] px-4 py-2 text-xs">Cancel</button>
            <button type="submit" form="staff-form" className="rounded-lg bg-[var(--accent-primary)] px-4 py-2 text-xs font-semibold text-white">Invite Staff</button>
          </>
        }
      >
        <form id="staff-form" onSubmit={handleAdd} className="grid grid-cols-1 sm:grid-cols-2 gap-3.5">
          <div>
            <label htmlFor="stf-name" className="block text-xs text-[var(--text-secondary)] mb-1">Full Name *</label>
            <input id="stf-name" required value={fullName} onChange={(e) => setFullName(e.target.value)} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white" />
          </div>
          <div>
            <label htmlFor="stf-code" className="block text-xs text-[var(--text-secondary)] mb-1">Employee Code</label>
            <input id="stf-code" required value={employeeCode} onChange={(e) => setEmployeeCode(e.target.value)} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm font-mono text-white" />
          </div>
          <div className="sm:col-span-2">
            <label htmlFor="stf-email" className="block text-xs text-[var(--text-secondary)] mb-1">Work Email *</label>
            <input id="stf-email" type="email" required value={email} onChange={(e) => setEmail(e.target.value)} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white" />
          </div>
          <div>
            <label htmlFor="stf-role" className="block text-xs text-[var(--text-secondary)] mb-1">RBAC Role</label>
            <select id="stf-role" value={role} onChange={(e) => setRole(e.target.value as RoleCode)} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white">
              {roles.map((r) => <option key={r.code} value={r.code}>{r.name}</option>)}
            </select>
          </div>
          <div>
            <label htmlFor="stf-store" className="block text-xs text-[var(--text-secondary)] mb-1">Primary Store</label>
            <select id="stf-store" value={assignedStore} onChange={(e) => setAssignedStore(e.target.value)} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white">
              <option value="All Stores">All Stores (Org-Wide)</option>
              {stores.map((s) => <option key={s.id} value={s.name}>{s.name}</option>)}
            </select>
          </div>
        </form>
      </ModalDialog>
    </div>
  );
}
