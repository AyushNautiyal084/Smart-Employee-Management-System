import { useMemo, useState } from 'react'
import type { ReactNode } from 'react'
import { ChevronDown, ChevronUp, ChevronsUpDown, Search } from 'lucide-react'
import { Input } from '@/components/ui/input'
import { cn } from '@/lib/utils'

export interface ReportColumn {
  header: string
  accessor: string
  className?: string
  /** Custom cell renderer — falls back to `String(row[accessor])`. */
  cell?: (row: any) => ReactNode
}

interface ReportDataTableProps {
  columns: ReportColumn[]
  data: any[]
  maxRows?: number
  emptyMessage?: string
  /** Show an inline search box that filters across all column values. */
  searchable?: boolean
  searchPlaceholder?: string
}

/**
 * Sortable data table for report tabs.
 * - Click a column header to toggle asc/desc (numeric-aware).
 * - Optional inline search that matches any column value.
 * - Optional `maxRows` truncation with a "showing X of Y" footer.
 */
export function ReportDataTable({
  columns,
  data,
  maxRows,
  emptyMessage = 'No records found',
  searchable = false,
  searchPlaceholder = 'Search...',
}: ReportDataTableProps) {
  const [sort, setSort] = useState<{ accessor: string; dir: 'asc' | 'desc' } | null>(null)
  const [query, setQuery] = useState('')

  const filtered = useMemo(() => {
    let rows = data

    if (searchable && query.trim()) {
      const lower = query.trim().toLowerCase()
      rows = rows.filter((row) =>
        columns.some((col) => String(row[col.accessor] ?? '').toLowerCase().includes(lower))
      )
    }

    if (sort) {
      rows = [...rows].sort((a, b) => {
        const av = String(a[sort.accessor] ?? '')
        const bv = String(b[sort.accessor] ?? '')
        const cmp = av.localeCompare(bv, undefined, { numeric: true })
        return sort.dir === 'asc' ? cmp : -cmp
      })
    }

    return rows
  }, [data, query, sort, columns])

  const visible = maxRows ? filtered.slice(0, maxRows) : filtered

  const toggleSort = (accessor: string) => {
    setSort((prev) =>
      prev?.accessor === accessor
        ? { accessor, dir: prev.dir === 'asc' ? 'desc' : 'asc' }
        : { accessor, dir: 'asc' }
    )
  }

  return (
    <div className="space-y-3">
      {searchable && (
        <div className="relative max-w-xs">
          <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
          <Input
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder={searchPlaceholder}
            className="pl-9"
          />
        </div>
      )}

      <div className="overflow-x-auto rounded-lg border">
        <table className="w-full text-sm">
          <thead>
            <tr className="border-b bg-muted/50">
              {columns.map((col) => (
                <th
                  key={col.accessor}
                  className={cn('px-4 py-3 text-left font-medium text-muted-foreground', col.className)}
                >
                  <button
                    type="button"
                    onClick={() => toggleSort(col.accessor)}
                    className="inline-flex items-center gap-1 hover:text-foreground transition-colors"
                  >
                    {col.header}
                    {sort?.accessor === col.accessor ? (
                      sort.dir === 'asc' ? (
                        <ChevronUp className="h-3.5 w-3.5" />
                      ) : (
                        <ChevronDown className="h-3.5 w-3.5" />
                      )
                    ) : (
                      <ChevronsUpDown className="h-3.5 w-3.5 opacity-40" />
                    )}
                  </button>
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {visible.length === 0 ? (
              <tr>
                <td
                  colSpan={columns.length}
                  className="px-4 py-10 text-center text-muted-foreground"
                >
                  {emptyMessage}
                </td>
              </tr>
            ) : (
              visible.map((row, i) => (
                <tr
                  key={i}
                  className="border-b last:border-0 transition-colors hover:bg-muted/50"
                >
                  {columns.map((col) => (
                    <td key={col.accessor} className={cn('px-4 py-3', col.className)}>
                      {col.cell ? col.cell(row) : String(row[col.accessor] ?? '—')}
                    </td>
                  ))}
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>

      {maxRows && filtered.length > maxRows && (
        <p className="text-xs text-muted-foreground">
          Showing {visible.length} of {filtered.length} records
        </p>
      )}
    </div>
  )
}
