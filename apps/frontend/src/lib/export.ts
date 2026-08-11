import * as XLSX from 'xlsx'
import { jsPDF } from 'jspdf'
import autoTable from 'jspdf-autotable'

export interface ExportColumn {
  header: string
  key: string
}

/** Trigger a browser download for the given Blob. */
function downloadBlob(blob: Blob, filename: string) {
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  URL.revokeObjectURL(url)
}

/**
 * Export rows to an `.xlsx` workbook and trigger a browser download.
 *
 * The caller maps its hook data into flat records; `columns` controls the
 * header text and the ordering/selection of fields written to the sheet.
 */
export function exportToExcel(
  rows: Record<string, unknown>[],
  columns: ExportColumn[],
  filename: string
) {
  const data = rows.map((row) => {
    const out: Record<string, unknown> = {}
    for (const col of columns) out[col.header] = row[col.key] ?? ''
    return out
  })

  const worksheet = XLSX.utils.json_to_sheet(data)
  const workbook = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(workbook, worksheet, 'Report')

  const out = XLSX.write(workbook, { bookType: 'xlsx', type: 'array' })
  const blob = new Blob([out], {
    type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
  })
  downloadBlob(blob, `${filename}.xlsx`)
}

/**
 * Export rows to a formatted PDF (title + auto-sized table) and trigger a download.
 *
 * Uses landscape A4 with a styled header row and alternating row shading so the
 * exported tables remain readable when printed or shared.
 */
export function exportToPdf(
  rows: Record<string, unknown>[],
  columns: ExportColumn[],
  title: string,
  filename: string
) {
  const doc = new jsPDF({ orientation: 'landscape', unit: 'pt', format: 'a4' })

  doc.setFontSize(14)
  doc.setFont('helvetica', 'bold')
  doc.setTextColor(30)
  doc.text(title, 40, 40)

  doc.setFontSize(9)
  doc.setFont('helvetica', 'normal')
  doc.setTextColor(120)
  doc.text(`Generated on ${new Date().toLocaleString()}`, 40, 56)

  autoTable(doc, {
    startY: 72,
    head: [columns.map((c) => c.header)],
    body: rows.map((row) => columns.map((c) => String(row[c.key] ?? ''))),
    styles: { fontSize: 8, cellPadding: 4, overflow: 'linebreak' },
    headStyles: { fillColor: [37, 99, 235], textColor: 255, fontStyle: 'bold' },
    alternateRowStyles: { fillColor: [243, 244, 246] },
    margin: { left: 40, right: 40 },
  })

  doc.save(`${filename}.pdf`)
}
