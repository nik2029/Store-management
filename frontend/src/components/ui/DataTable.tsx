import React, { useId, useMemo, useState } from 'react';
import { ArrowDown, ArrowUp, ArrowUpDown, Download, Search } from 'lucide-react';
import { EmptyState, LoadingSkeleton } from './PageStates';
import { downloadCsv } from '../../lib/formatters';

export interface ColumnDef<T> {
  key: string;
  header: string;
  sortable?: boolean;
  sortValue?: (row: T) => string | number;
  csvValue?: (row: T) => string | number;
  render: (row: T) => React.ReactNode;
  align?: 'start' | 'end';
}

interface DataTableProps<T> {
  caption: string;
  rows: T[];
  columns: Array<ColumnDef<T>>;
  getRowId: (row: T) => string;
  searchPlaceholder?: string;
  searchFilter?: (row: T, query: string) => boolean;
  pageSize?: number;
  isLoading?: boolean;
  exportFilename?: string;
  toolbarExtra?: React.ReactNode;
}

const collator = new Intl.Collator(undefined, { numeric: true, sensitivity: 'base' });

export function DataTable<T>({
  caption,
  rows,
  columns,
  getRowId,
  searchPlaceholder = 'Search records...',
  searchFilter,
  pageSize = 8,
  isLoading = false,
  exportFilename,
  toolbarExtra,
}: DataTableProps<T>) {
  const captionId = useId();
  const searchId = useId();
  const [query, setQuery] = useState('');
  const [sortCol, setSortCol] = useState<string | null>(null);
  const [sortDir, setSortDir] = useState<'ascending' | 'descending'>('ascending');
  const [page, setPage] = useState(0);

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    if (!q || !searchFilter) return rows;
    return rows.filter((r) => searchFilter(r, q));
  }, [rows, query, searchFilter]);

  const sorted = useMemo(() => {
    if (!sortCol) return filtered;
    const colDef = columns.find((c) => c.key === sortCol);
    if (!colDef?.sortValue) return filtered;
    const factor = sortDir === 'ascending' ? 1 : -1;
    const getter = colDef.sortValue;
    return [...filtered].sort((a, b) => {
      const av = getter(a);
      const bv = getter(b);
      if (typeof av === 'number' && typeof bv === 'number') {
        return factor * (av - bv);
      }
      return factor * collator.compare(String(av), String(bv));
    });
  }, [columns, filtered, sortCol, sortDir]);

  const totalPages = Math.max(1, Math.ceil(sorted.length / pageSize));
  const safePage = Math.min(page, totalPages - 1);
  const paged = sorted.slice(safePage * pageSize, safePage * pageSize + pageSize);

  const handleSort = (colKey: string) => {
    if (sortCol === colKey) {
      setSortDir((prev) => (prev === 'ascending' ? 'descending' : 'ascending'));
    } else {
      setSortCol(colKey);
      setSortDir('ascending');
    }
    setPage(0);
  };

  if (isLoading) {
    return <LoadingSkeleton rows={6} />;
  }

  return (
    <div className="surface-card overflow-hidden">
      <div className="p-4 border-b border-[var(--border-subtle)] flex flex-wrap items-center justify-between gap-3">
        <div className="flex flex-wrap items-center gap-3 flex-1 min-w-[220px]">
          {searchFilter && (
            <search className="relative flex-1 max-w-sm">
              <label htmlFor={searchId} className="visually-hidden">
                {searchPlaceholder}
              </label>
              <Search
                className="h-4 w-4 text-[var(--text-muted)] absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none"
                aria-hidden="true"
              />
              <input
                id={searchId}
                type="search"
                value={query}
                onChange={(e) => {
                  setQuery(e.target.value);
                  setPage(0);
                }}
                placeholder={searchPlaceholder}
                className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] pl-9 pr-3 py-2 text-sm text-[var(--text-primary)] placeholder:text-[var(--text-muted)]"
              />
            </search>
          )}
          {toolbarExtra}
        </div>

        <div className="flex items-center gap-2">
          <span className="text-xs text-[var(--text-muted)] tabular-nums" role="status">
            {sorted.length} {sorted.length === 1 ? 'record' : 'records'}
          </span>
          {exportFilename && (
            <button
              type="button"
              onClick={() => {
                const exportCols = columns.filter((c) => c.csvValue);
                downloadCsv(
                  exportFilename,
                  exportCols.map((c) => c.header),
                  sorted.map((row) => exportCols.map((c) => c.csvValue!(row)))
                );
              }}
              className="inline-flex items-center gap-1.5 rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-surface-elevated)] px-3 py-1.5 text-xs font-medium text-[var(--text-secondary)] hover:text-white hover:border-[var(--border-strong)]"
            >
              <Download className="h-3.5 w-3.5" aria-hidden="true" />
              <span>Export CSV</span>
            </button>
          )}
        </div>
      </div>

      {paged.length === 0 ? (
        <EmptyState
          title="No matching records"
          description={
            query
              ? `No results found for "${query}". Adjust your search or filters.`
              : 'No data available in this view yet.'
          }
          actionLabel={query ? 'Clear search' : undefined}
          onAction={
            query
              ? () => {
                  setQuery('');
                  setPage(0);
                }
              : undefined
          }
        />
      ) : (
        <>
          <div tabIndex={0} role="region" aria-labelledby={captionId} className="table-wrapper">
            <table className="w-full text-sm text-start border-collapse min-w-[680px]">
              <caption id={captionId} className="visually-hidden">
                {caption}
              </caption>
              <thead>
                <tr className="border-b border-[var(--border-subtle)] text-xs uppercase tracking-wider text-[var(--text-muted)]">
                  {columns.map((col) => {
                    const isSorted = sortCol === col.key;
                    return (
                      <th
                        key={col.key}
                        scope="col"
                        aria-sort={col.sortable && isSorted ? sortDir : undefined}
                        className={`font-medium ${col.sortable ? 'p-0' : 'px-4 py-3'} ${
                          col.align === 'end' ? 'text-end' : 'text-start'
                        }`}
                      >
                        {col.sortable ? (
                          <button
                            type="button"
                            onClick={() => handleSort(col.key)}
                            aria-description="Sortable"
                            className={`w-full px-4 py-3 flex items-center gap-1.5 hover:text-white ${
                              col.align === 'end' ? 'justify-end' : 'justify-start'
                            }`}
                          >
                            <span>{col.header}</span>
                            {isSorted ? (
                              sortDir === 'ascending' ? (
                                <ArrowUp className="h-3.5 w-3.5 text-[var(--accent-light)]" aria-hidden="true" />
                              ) : (
                                <ArrowDown className="h-3.5 w-3.5 text-[var(--accent-light)]" aria-hidden="true" />
                              )
                            ) : (
                              <ArrowUpDown className="h-3 w-3 opacity-50" aria-hidden="true" />
                            )}
                          </button>
                        ) : (
                          col.header
                        )}
                      </th>
                    );
                  })}
                </tr>
              </thead>
              <tbody className="divide-y divide-[var(--border-subtle)]">
                {paged.map((row) => (
                  <tr
                    key={getRowId(row)}
                    className="hover:bg-[var(--bg-surface-hover)]/60 transition-colors"
                  >
                    {columns.map((col) => (
                      <td
                        key={col.key}
                        className={`px-4 py-3 ${col.align === 'end' ? 'text-end' : 'text-start'}`}
                      >
                        {col.render(row)}
                      </td>
                    ))}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          {totalPages > 1 && (
            <div className="px-4 py-3 border-t border-[var(--border-subtle)] flex items-center justify-between text-xs text-[var(--text-secondary)]">
              <span className="tabular-nums">
                Page {safePage + 1} of {totalPages}
              </span>
              <div className="flex items-center gap-2">
                <button
                  type="button"
                  disabled={safePage === 0}
                  onClick={() => setPage((p) => Math.max(0, p - 1))}
                  className="rounded-lg border border-[var(--border-subtle)] px-3 py-1.5 disabled:opacity-40 hover:border-[var(--border-strong)]"
                >
                  Previous
                </button>
                <button
                  type="button"
                  disabled={safePage >= totalPages - 1}
                  onClick={() => setPage((p) => Math.min(totalPages - 1, p + 1))}
                  className="rounded-lg border border-[var(--border-subtle)] px-3 py-1.5 disabled:opacity-40 hover:border-[var(--border-strong)]"
                >
                  Next
                </button>
              </div>
            </div>
          )}
        </>
      )}
    </div>
  );
}
