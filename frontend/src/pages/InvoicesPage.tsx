import { useState } from 'react';
import { FileMinus2, FileText, Mail, Printer } from 'lucide-react';
import { usePlatform } from '../services/platformStore';
import { formatINR } from '../lib/formatters';
import { PageHeader } from '../components/ui/PageStates';
import { StatusBadge } from '../components/ui/StatusBadge';
import { DataTable, type ColumnDef } from '../components/ui/DataTable';
import { ModalDialog } from '../components/ui/ModalDialog';
import type { GstInvoice } from '../types/domain';

export function InvoicesPage() {
  const { invoices, issueCreditNote, notify } = usePlatform();
  const [previewInvoice, setPreviewInvoice] = useState<GstInvoice | null>(null);

  const columns: Array<ColumnDef<GstInvoice>> = [
    {
      key: 'invoiceNumber',
      header: 'Invoice / Note #',
      sortable: true,
      sortValue: (r) => r.invoiceNumber,
      csvValue: (r) => r.invoiceNumber,
      render: (r) => (
        <div className="flex items-center gap-3">
          <div className="h-9 w-9 rounded-lg bg-[#7c3aed]/15 flex items-center justify-center text-[#a78bfa] shrink-0">
            <FileText className="h-4 w-4" aria-hidden="true" />
          </div>
          <div>
            <p className="font-semibold text-white font-mono">{r.invoiceNumber}</p>
            <p className="text-xs text-[var(--text-muted)]">
              Order: {r.orderNumber} • {r.issuedAt}
            </p>
          </div>
        </div>
      ),
    },
    {
      key: 'party',
      header: 'Store & Customer GSTIN',
      csvValue: (r) => `${r.storeName} -> ${r.customerName}`,
      render: (r) => (
        <div className="text-xs">
          <p className="font-medium text-white">{r.customerName}</p>
          <p className="text-[var(--text-muted)] font-mono">
            Store: {r.storeGstin} {r.customerGstin ? `• Cust: ${r.customerGstin}` : ''}
          </p>
        </div>
      ),
    },
    {
      key: 'gst',
      header: 'CGST / SGST / IGST Breakdown',
      csvValue: (r) => `CGST:${r.cgst} SGST:${r.sgst} IGST:${r.igst}`,
      render: (r) => (
        <div className="text-xs tabular-nums">
          <StatusBadge status={r.noteType ?? r.supplyType} />
          <p className="text-[11px] text-[var(--text-secondary)] mt-1">
            {r.supplyType === 'INTRA_STATE'
              ? `CGST ${formatINR(r.cgst)} + SGST ${formatINR(r.sgst)}`
              : `IGST ${formatINR(r.igst)}`}
          </p>
        </div>
      ),
    },
    {
      key: 'total',
      header: 'Grand Total',
      sortable: true,
      align: 'end',
      sortValue: (r) => r.grandTotal,
      csvValue: (r) => r.grandTotal,
      render: (r) => (
        <span className="font-semibold text-white tabular-nums">{formatINR(r.grandTotal)}</span>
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
            onClick={() => setPreviewInvoice(r)}
            className="rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-surface-elevated)] px-2.5 py-1 text-xs font-medium hover:border-[var(--accent-light)]"
          >
            Preview PDF
          </button>
          {!r.noteType && (
            <button
              type="button"
              onClick={() => issueCreditNote(r.id)}
              title="Issue GST Credit Note"
              className="rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-surface-elevated)] px-2 py-1 text-xs text-amber-300 hover:border-amber-400"
            >
              <FileMinus2 className="h-3.5 w-3.5 inline me-1" aria-hidden="true" />
              Credit Note
            </button>
          )}
        </div>
      ),
    },
  ];

  return (
    <div className="space-y-5">
      <PageHeader
        title="Billing, Indian GST & Invoices"
        subtitle="Automated CGST/SGST intra-state & IGST inter-state tax engine, credit/debit notes & PDF/email delivery"
      />

      <DataTable
        caption="GST Invoices & Credit/Debit Notes"
        rows={invoices}
        columns={columns}
        getRowId={(r) => r.id}
        searchPlaceholder="Search invoice #, order #, customer, or GSTIN..."
        searchFilter={(r, q) =>
          `${r.invoiceNumber} ${r.orderNumber} ${r.customerName} ${r.storeGstin}`
            .toLowerCase()
            .includes(q)
        }
        exportFilename="storesphere-gst-invoices.csv"
      />

      <ModalDialog
        open={Boolean(previewInvoice)}
        onClose={() => setPreviewInvoice(null)}
        title={previewInvoice ? `Tax Invoice ${previewInvoice.invoiceNumber}` : 'Tax Invoice'}
        footer={
          previewInvoice && (
            <>
              <button
                type="button"
                onClick={() => notify('success', `Emailed PDF invoice ${previewInvoice.invoiceNumber} to customer.`)}
                className="inline-flex items-center gap-1.5 rounded-lg border border-[var(--border-subtle)] px-3.5 py-2 text-xs font-medium"
              >
                <Mail className="h-3.5 w-3.5" aria-hidden="true" />
                <span>Email Invoice</span>
              </button>
              <button
                type="button"
                onClick={() => window.print()}
                className="inline-flex items-center gap-1.5 rounded-lg bg-[var(--accent-primary)] px-4 py-2 text-xs font-semibold text-white"
              >
                <Printer className="h-3.5 w-3.5" aria-hidden="true" />
                <span>Download / Print PDF</span>
              </button>
            </>
          )
        }
      >
        {previewInvoice && (
          <div className="rounded-xl bg-white text-slate-900 p-6 space-y-4 text-xs">
            <div className="flex justify-between items-start border-b border-slate-200 pb-4">
              <div>
                <p className="text-base font-bold text-slate-900">TAX INVOICE</p>
                <p className="font-mono text-slate-600">{previewInvoice.invoiceNumber}</p>
                <p className="text-slate-600 mt-1">{previewInvoice.storeName}</p>
                <p className="font-mono text-slate-600">GSTIN: {previewInvoice.storeGstin}</p>
              </div>
              <div className="text-end">
                <p className="font-semibold">Date: {previewInvoice.issuedAt}</p>
                <p>Order: {previewInvoice.orderNumber}</p>
                <p className="mt-1 font-semibold">Bill To: {previewInvoice.customerName}</p>
                {previewInvoice.customerGstin && (
                  <p className="font-mono">Cust GSTIN: {previewInvoice.customerGstin}</p>
                )}
              </div>
            </div>

            <div className="space-y-1.5 tabular-nums">
              <div className="flex justify-between">
                <span>Taxable Value</span>
                <span>{formatINR(previewInvoice.taxableValue)}</span>
              </div>
              {previewInvoice.supplyType === 'INTRA_STATE' ? (
                <>
                  <div className="flex justify-between">
                    <span>CGST</span>
                    <span>{formatINR(previewInvoice.cgst)}</span>
                  </div>
                  <div className="flex justify-between">
                    <span>SGST</span>
                    <span>{formatINR(previewInvoice.sgst)}</span>
                  </div>
                </>
              ) : (
                <div className="flex justify-between">
                  <span>IGST</span>
                  <span>{formatINR(previewInvoice.igst)}</span>
                </div>
              )}
              <div className="flex justify-between pt-2 border-t border-slate-300 text-sm font-bold">
                <span>Grand Total</span>
                <span>{formatINR(previewInvoice.grandTotal)}</span>
              </div>
            </div>
          </div>
        )}
      </ModalDialog>
    </div>
  );
}
