import { useState, useMemo, useEffect } from 'react';
import { motion } from 'framer-motion';
import { ChevronUp, ChevronDown, ChevronsUpDown, ChevronLeft, ChevronRight, Search } from 'lucide-react';
import { cn } from '@/lib/utils';
import { Button } from '@/components/shared/Button';

export interface Column<T> {
  key: keyof T | string;
  label: string;
  sortable?: boolean;
  width?: string;
  render?: (value: unknown, row: T, index: number) => React.ReactNode;
}

function matchesQuery(val: unknown, query: string, depth = 0): boolean {
  if (depth > 4 || val === null || val === undefined) return false;
  if (typeof val === 'string' || typeof val === 'number' || typeof val === 'boolean') {
    const s = String(val).toLowerCase();
    return s.includes(query) || s.replace(/_/g, ' ').includes(query);
  }
  if (Array.isArray(val)) {
    return val.some((item) => matchesQuery(item, query, depth + 1));
  }
  if (typeof val === 'object') {
    return Object.values(val as Record<string, unknown>).some((item) =>
      matchesQuery(item, query, depth + 1)
    );
  }
  return false;
}

interface DataTableProps<T extends Record<string, unknown>> {
  columns: Column<T>[];
  data: T[];
  pageSize?: number;
  searchable?: boolean;
  searchPlaceholder?: string;
  initialSearch?: string;
  selectable?: boolean;
  onRowClick?: (row: T) => void;
  emptyMessage?: string;
  className?: string;
  loading?: boolean;
  actions?: (row: T) => React.ReactNode;
  serverSide?: boolean;
  totalCount?: number;
  page?: number;
  onPageChange?: (page: number) => void;
  onSearch?: (query: string) => void;
  onBulkDelete?: (selectedItems: T[], clearSelection: () => void) => void;
  onBulkExport?: (selectedItems: T[], clearSelection: () => void) => void;
}

export function DataTable<T extends Record<string, unknown>>({
  columns,
  data,
  pageSize = 10,
  searchable = true,
  searchPlaceholder = 'Search...',
  initialSearch = '',
  selectable = false,
  onRowClick,
  emptyMessage = 'No data found',
  className,
  loading = false,
  actions,
  serverSide = false,
  totalCount = 0,
  page: externalPage,
  onPageChange,
  onSearch,
  onBulkDelete,
  onBulkExport,
}: DataTableProps<T>) {
  const [searchQuery, setSearchQuery] = useState(initialSearch);
  const [sortKey, setSortKey] = useState<string | null>(null);
  const [sortDir, setSortDir] = useState<'asc' | 'desc'>('asc');
  const [internalPage, setInternalPage] = useState(1);
  const [selectedRows, setSelectedRows] = useState<Set<number>>(new Set());

  useEffect(() => {
    if (initialSearch !== undefined) {
      setSearchQuery(initialSearch);
    }
  }, [initialSearch]);

  const currentPage = serverSide && externalPage !== undefined ? externalPage : internalPage;

  const handlePageChange = (newPage: number) => {
    if (!serverSide) setInternalPage(newPage);
    if (onPageChange) onPageChange(newPage);
  };

  const filtered = useMemo(() => {
    const trimmed = searchQuery.trim().toLowerCase();
    if (!trimmed) return data;
    return data.filter((row) => matchesQuery(row, trimmed));
  }, [data, searchQuery]);

  const sorted = useMemo(() => {
    if (!sortKey) return filtered;
    return [...filtered].sort((a, b) => {
      const aVal = String(a[sortKey] ?? '');
      const bVal = String(b[sortKey] ?? '');
      return sortDir === 'asc' ? aVal.localeCompare(bVal) : bVal.localeCompare(aVal);
    });
  }, [filtered, sortKey, sortDir]);

  const totalPages = serverSide ? Math.ceil(totalCount / pageSize) : Math.ceil(sorted.length / pageSize);
  const paginated = serverSide ? data : sorted.slice((currentPage - 1) * pageSize, currentPage * pageSize);

  const handleSort = (key: string) => {
    if (sortKey === key) setSortDir((d) => (d === 'asc' ? 'desc' : 'asc'));
    else { setSortKey(key); setSortDir('asc'); }
  };

  const toggleSelectAll = () => {
    if (selectedRows.size === paginated.length) setSelectedRows(new Set());
    else setSelectedRows(new Set(paginated.map((_, i) => (currentPage - 1) * pageSize + i)));
  };

  const toggleRow = (idx: number) => {
    const next = new Set(selectedRows);
    if (next.has(idx)) next.delete(idx); else next.add(idx);
    setSelectedRows(next);
  };

  const getSelectedItems = () => Array.from(selectedRows).map(idx => sorted[idx]);
  const clearSelection = () => setSelectedRows(new Set());

  return (
    <div className={cn('flex flex-col', className)}>
      {/* Toolbar */}
      {(searchable || selectedRows.size > 0) && (
        <div className='flex items-center justify-between mb-4 gap-4'>
          {searchable && (
            <div className='relative flex-1 max-w-xs'>
              <Search size={14} className='absolute left-3 top-1/2 -translate-y-1/2 text-on-surface-variant/60' />
              <input
                type='text'
                placeholder={searchPlaceholder}
                value={searchQuery}
                onChange={(e) => { 
                  setSearchQuery(e.target.value); 
                  if (!serverSide) setInternalPage(1); 
                  if (onSearch) onSearch(e.target.value);
                }}
                className='w-full bg-surface-container border border-outline-variant/40 rounded-lg pl-9 pr-3 py-2 text-sm focus:outline-none focus:ring-1 focus:ring-primary text-on-surface placeholder:text-on-surface-variant/50'
              />
            </div>
          )}
          {selectedRows.size > 0 && (
            <div className='flex items-center gap-2 ml-auto'>
              <span className='text-sm text-on-surface-variant'>{selectedRows.size} selected</span>
              {onBulkDelete && (
                <Button
                  type='button'
                  variant='danger'
                  size='sm'
                  onClick={() => onBulkDelete(getSelectedItems(), clearSelection)}
                >
                  Delete
                </Button>
              )}
              {onBulkExport && (
                <Button
                  type='button'
                  variant='outline'
                  size='sm'
                  onClick={() => onBulkExport(getSelectedItems(), clearSelection)}
                  className='text-primary border-primary/30 hover:bg-primary/10'
                >
                  Export
                </Button>
              )}
            </div>
          )}
        </div>
      )}

      {/* Table */}
      <div className='overflow-x-auto rounded-xl border border-outline-variant/20'>
        <table className='w-full text-sm'>
          <thead className='bg-surface-container-high'>
            <tr>
              {selectable && (
                <th className='w-10 p-4'>
                  <input
                    type='checkbox'
                    checked={selectedRows.size === paginated.length && paginated.length > 0}
                    onChange={toggleSelectAll}
                    className='w-4 h-4 rounded border-outline-variant bg-surface-container text-primary-container focus:ring-primary'
                  />
                </th>
              )}
              {columns.map((col) => (
                <th
                  key={String(col.key)}
                  className={cn(
                    'text-left px-4 py-3 text-[11px] font-bold uppercase tracking-widest text-on-surface-variant border-b border-outline-variant/20',
                    col.sortable && 'cursor-pointer hover:text-primary select-none',
                    col.width
                  )}
                  onClick={() => col.sortable && handleSort(String(col.key))}
                >
                  <div className='flex items-center gap-1.5'>
                    {col.label}
                    {col.sortable && (
                      <span className='text-on-surface-variant/40'>
                        {sortKey === col.key ? (
                          sortDir === 'asc' ? <ChevronUp size={12} /> : <ChevronDown size={12} />
                        ) : (
                          <ChevronsUpDown size={12} />
                        )}
                      </span>
                    )}
                  </div>
                </th>
              ))}
              {actions && <th className='px-4 py-3 text-right text-[11px] font-bold uppercase tracking-widest text-on-surface-variant border-b border-outline-variant/20'>Actions</th>}
            </tr>
          </thead>
          <tbody>
            {loading ? (
              Array.from({ length: 5 }).map((_, i) => (
                <tr key={i} className='border-b border-outline-variant/10'>
                  {Array.from({ length: columns.length + (selectable ? 1 : 0) }).map((_, j) => (
                    <td key={j} className='px-4 py-4'>
                      <div className='h-4 bg-surface-container-highest rounded shimmer relative overflow-hidden' />
                    </td>
                  ))}
                </tr>
              ))
            ) : paginated.length === 0 ? (
              <tr>
                <td colSpan={columns.length + (selectable ? 1 : 0) + (actions ? 1 : 0)} className='text-center py-16 text-on-surface-variant'>
                  {emptyMessage}
                </td>
              </tr>
            ) : (
              paginated.map((row, rowIdx) => {
                const globalIdx = (currentPage - 1) * pageSize + rowIdx;
                return (
                  <motion.tr
                    key={rowIdx}
                    initial={{ opacity: 0 }}
                    animate={{ opacity: 1 }}
                    transition={{ delay: rowIdx * 0.03 }}
                    onClick={() => onRowClick?.(row)}
                    className={cn(
                      'border-b border-outline-variant/10 transition-colors',
                      onRowClick && 'cursor-pointer',
                      selectedRows.has(globalIdx) ? 'bg-primary/5' : 'hover:bg-surface-container-high/50'
                    )}
                  >
                    {selectable && (
                      <td className='w-10 px-4 py-3.5' onClick={(e) => e.stopPropagation()}>
                        <input
                          type='checkbox'
                          checked={selectedRows.has(globalIdx)}
                          onChange={() => toggleRow(globalIdx)}
                          className='w-4 h-4 rounded border-outline-variant bg-surface-container text-primary-container focus:ring-primary'
                        />
                      </td>
                    )}
                    {columns.map((col) => (
                      <td key={String(col.key)} className='px-4 py-3.5 text-[13px] text-on-surface'>
                        {col.render
                          ? col.render(row[col.key as keyof T], row, rowIdx)
                          : String(row[col.key as keyof T] ?? '-')}
                      </td>
                    ))}
                    {actions && (
                      <td className='px-4 py-3.5 text-right' onClick={(e) => e.stopPropagation()}>
                        {actions(row)}
                      </td>
                    )}
                  </motion.tr>
                );
              })
            )}
          </tbody>
        </table>
      </div>

      {/* Pagination */}
      {totalPages > 1 && (
        <div className='flex items-center justify-between mt-4 text-sm'>
          <p className='text-[12px] text-on-surface-variant'>
            Showing {((currentPage - 1) * pageSize) + 1}–{serverSide ? Math.min(currentPage * pageSize, totalCount) : Math.min(currentPage * pageSize, sorted.length)} of {serverSide ? totalCount : sorted.length}
          </p>
          <div className='flex items-center gap-1'>
            <Button
              type='button'
              variant='ghost'
              size='icon'
              onClick={() => handlePageChange(Math.max(1, currentPage - 1))}
              disabled={currentPage === 1}
              aria-label='Previous page'
              className='w-8 h-8'
            >
              <ChevronLeft size={15} aria-hidden='true' />
            </Button>
            {Array.from({ length: Math.min(5, totalPages) }, (_, i) => {
              const page = i + Math.max(1, Math.min(currentPage - 2, totalPages - 4));
              return (
                <Button
                  key={page}
                  type='button'
                  variant={currentPage === page ? 'primary' : 'ghost'}
                  size='icon'
                  onClick={() => handlePageChange(page)}
                  aria-label={`Page ${page}`}
                  aria-current={currentPage === page ? 'page' : undefined}
                  className='w-8 h-8 text-xs font-bold'
                >
                  {page}
                </Button>
              );
            })}
            <Button
              type='button'
              variant='ghost'
              size='icon'
              onClick={() => handlePageChange(Math.min(totalPages, currentPage + 1))}
              disabled={currentPage === totalPages}
              aria-label='Next page'
              className='w-8 h-8'
            >
              <ChevronRight size={15} aria-hidden='true' />
            </Button>
          </div>
        </div>
      )}
    </div>
  );
}
