import { FileDown, FileSpreadsheet } from 'lucide-react'
import { Button } from '@/components/ui/button'

interface ExportButtonsProps {
  onExportExcel: () => void
  onExportPdf: () => void
  disabled?: boolean
}

/**
 * Excel + PDF export button group used in the Reports header.
 * Handlers are supplied by the parent, which knows how to map the
 * currently visible report data into the export format.
 */
export function ExportButtons({ onExportExcel, onExportPdf, disabled }: ExportButtonsProps) {
  return (
    <div className="flex items-center gap-2">
      <Button variant="outline" onClick={onExportExcel} disabled={disabled}>
        <FileSpreadsheet className="mr-2 h-4 w-4" />
        Excel
      </Button>
      <Button variant="outline" onClick={onExportPdf} disabled={disabled}>
        <FileDown className="mr-2 h-4 w-4" />
        PDF
      </Button>
    </div>
  )
}
