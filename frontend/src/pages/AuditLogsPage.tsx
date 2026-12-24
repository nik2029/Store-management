import { useState } from 'react';
import { Code2, ShieldAlert } from 'lucide-react';
import { usePlatform } from '../services/platformStore';
import { PageHeader } from '../components/ui/PageStates';
import { StatusBadge } from '../components/ui/StatusBadge';
import { DataTable, type ColumnDef } from '../components/ui/DataTable';
import { ModalDialog } from '../components/ui/ModalDialog';
import type { AuditLogEntry } from '../types/domain';

export function AuditLogsPage() {
  const { auditLogs } = usePlatform();
  const [selectedLog, setSelectedLog] = useState<AuditLogEntry | null>(null);

  const columns: Array<ColumnDef<AuditLogEntry>> = [
    {
      key: 'action',
      header: 'Event & Entity',
      sortable: true,
      sortValue: (r) => r.action,
      csvValue: (r) => `${r.action} (${r.entityType}:${r.entityId})`,
      render: (r) => (
        <div className="flex items-center gap-3">
          <div className="h-9 w-9 rounded-lg bg-[#7c3aed]/15 flex items-center justify-center text-[#a78bfa] shrink-0">
            <ShieldAlert className="h-4 w-4" aria-hidden="true" />
          </div>
          <div>
            <p className="font-semibold text-white font-mono text-xs">{r.action}</p>
            <p className="text-xs text-[var(--text-muted)]">
              {r.entityType} • {r.entityId}
            </p>
          </div>
        </div>
      ),
    },
    {
      key: 'actor',
      header: 'Actor (PII Masked) & Role',
      csvValue: (r) => `${r.actorEmailMasked} (${r.role})`,
      render: (r) => (
        <div className="text-xs">
          <p className="font-mono text-white">{r.actorEmailMasked}</p>
          <StatusBadge status={r.role} tone="violet" />
        </div>
      ),
    },
    {
      key: 'store',
      header: 'Store & IP Address',
      csvValue: (r) => `${r.storeName} (${r.ipAddress})`,
      render: (r) => (
        <div className="text-xs">
          <p className="text-[var(--text-primary)]">{r.storeName}</p>
          <p className="font-mono text-[var(--text-muted)]">IP: {r.ipAddress}</p>
        </div>
      ),
    },
    {
      key: 'timestamp',
      header: 'Timestamp & Correlation ID',
      sortable: true,
      sortValue: (r) => r.timestamp,
      csvValue: (r) => `${r.timestamp} | ${r.correlationId}`,
      render: (r) => (
        <div className="text-xs">
          <p className="text-white tabular-nums">{r.timestamp}</p>
          <p className="font-mono text-[11px] text-[var(--text-muted)] truncate max-w-[180px]">
            {r.correlationId}
          </p>
        </div>
      ),
    },
    {
      key: 'diff',
      header: 'Payload',
      align: 'end',
      render: (r) => (
        <button
          type="button"
          onClick={() => setSelectedLog(r)}
          className="inline-flex items-center gap-1 rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-surface-elevated)] px-2.5 py-1 text-xs font-medium hover:border-[var(--accent-light)]"
        >
          <Code2 className="h-3.5 w-3.5" aria-hidden="true" />
          <span>Inspect Diff</span>
        </button>
      ),
    },
  ];

  return (
    <div className="space-y-5">
      <PageHeader
        title="Immutable Audit Logs"
        subtitle="Tamper-evident compliance history with PII masking, X-Correlation-ID tracing & state-diff snapshots"
      />

      <DataTable
        caption="StoreSphere Security and Operations Audit Trail"
        rows={auditLogs}
        columns={columns}
        getRowId={(r) => r.id}
        searchPlaceholder="Search action, masked actor, entity ID, IP, or correlationId..."
        searchFilter={(r, q) =>
          `${r.action} ${r.actorEmailMasked} ${r.entityId} ${r.ipAddress} ${r.correlationId}`
            .toLowerCase()
            .includes(q)
        }
        exportFilename="storesphere-audit-logs.csv"
      />

      <ModalDialog
        open={Boolean(selectedLog)}
        onClose={() => setSelectedLog(null)}
        title="Audit Event Snapshot"
        subtitle={selectedLog ? `${selectedLog.action} • ${selectedLog.timestamp}` : ''}
      >
        {selectedLog && (
          <div className="space-y-3 text-xs">
            <div className="rounded-xl bg-[var(--bg-canvas)] p-3 border border-[var(--border-subtle)] font-mono space-y-1">
              <p>Actor: {selectedLog.actorEmailMasked} ({selectedLog.role})</p>
              <p>Correlation-ID: {selectedLog.correlationId}</p>
              <p>Source IP: {selectedLog.ipAddress}</p>
            </div>
            <pre className="rounded-xl bg-[#090b10] border border-[var(--border-subtle)] p-4 text-emerald-300 overflow-x-auto font-mono">
              {JSON.stringify(JSON.parse(selectedLog.diffPayload), null, 2)}
            </pre>
          </div>
        )}
      </ModalDialog>
    </div>
  );
}
