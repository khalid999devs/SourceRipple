import { flexRender, getCoreRowModel, useReactTable, type ColumnDef } from '@tanstack/react-table';
import { ChevronLeft, ChevronRight } from 'lucide-react';
import type { ReactNode } from 'react';

import { Button } from '@/components/ui/form/button';
import { cn } from '@/lib/utils';

type TableProps<T> = {
  rows: T[];
  columns: ColumnDef<T>[];
  rowId: (row: T) => string;
  page: number;
  size: number;
  totalItems: number;
  onPageChange: (page: number) => void;
  empty: ReactNode;
  label: string;
  selected?: string;
};

export function DataTable<T>({
  rows,
  columns,
  rowId,
  page,
  size,
  totalItems,
  onPageChange,
  empty,
  label,
  selected,
}: TableProps<T>) {
  const table = useReactTable({
    data: rows,
    columns,
    getRowId: rowId,
    getCoreRowModel: getCoreRowModel(),
    manualPagination: true,
    rowCount: totalItems,
    state: { pagination: { pageIndex: page, pageSize: size } },
  });
  const first = page * size + 1;
  const last = Math.min(first + size - 1, totalItems);
  if (rows.length === 0 && totalItems === 0) return empty;

  return (
    <div className="overflow-hidden rounded-xl border bg-card">
      <div className="overflow-x-auto">
        <table aria-label={label} className="w-full border-collapse text-left text-[13px]">
          <thead className="sticky top-0 bg-card">
            {table.getHeaderGroups().map((group) => (
              <tr
                key={group.id}
                className="h-9 border-b font-mono text-[11px] text-subtle uppercase"
              >
                {group.headers.map((header) => (
                  <th
                    key={header.id}
                    scope="col"
                    colSpan={header.colSpan}
                    className="px-4 font-normal"
                  >
                    {header.isPlaceholder
                      ? null
                      : flexRender(header.column.columnDef.header, header.getContext())}
                  </th>
                ))}
              </tr>
            ))}
          </thead>
          <tbody>
            {table.getRowModel().rows.map((row) => (
              <tr
                key={row.id}
                className={cn(
                  'h-12 border-b last:border-b-0 hover:bg-surface-2',
                  row.id === selected && 'bg-primary-soft',
                )}
              >
                {row.getVisibleCells().map((cell) => (
                  <td
                    key={cell.id}
                    className={cn(
                      'px-4',
                      row.id === selected && 'first:shadow-[inset_2px_0_var(--primary)]',
                    )}
                  >
                    {flexRender(cell.column.columnDef.cell, cell.getContext())}
                  </td>
                ))}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <nav
        aria-label="Pagination"
        className="flex items-center justify-end gap-2 border-t px-3 py-2 font-mono text-xs text-muted-foreground"
      >
        <Button
          type="button"
          size="icon"
          variant="secondary"
          className="size-[26px]"
          aria-label="Previous page"
          disabled={page === 0}
          onClick={() => onPageChange(page - 1)}
        >
          <ChevronLeft />
        </Button>
        <span>{first > totalItems ? '—' : `${first}–${last} of ${totalItems}`}</span>
        <Button
          type="button"
          size="icon"
          variant="secondary"
          className="size-[26px]"
          aria-label="Next page"
          disabled={last >= totalItems}
          onClick={() => onPageChange(page + 1)}
        >
          <ChevronRight />
        </Button>
      </nav>
    </div>
  );
}
