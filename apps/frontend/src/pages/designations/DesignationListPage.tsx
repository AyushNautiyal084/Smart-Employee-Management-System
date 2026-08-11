import { useEffect, useState } from 'react'
import {
  Plus, Search, ChevronLeft, ChevronRight, Loader2, Edit2, Trash2, MoreHorizontal,
} from 'lucide-react'
import { useDesignations, useCreateDesignation, useUpdateDesignation, useDeleteDesignation } from '@/hooks/useDesignations'
import { useDepartments } from '@/hooks/useDepartments'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Badge } from '@/components/ui/badge'
import {
  Table, TableBody, TableCell, TableHead, TableHeader, TableRow,
} from '@/components/ui/table'
import {
  Dialog, DialogContent, DialogHeader, DialogTitle, DialogFooter, DialogClose,
} from '@/components/ui/dialog'
import {
  DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'
import {
  Select, SelectContent, SelectItem, SelectTrigger, SelectValue,
} from '@/components/ui/select'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { PageLoader } from '@/components/common/LoadingSpinner'
import { motion } from 'motion/react'
import type { Designation, DesignationCreateRequest } from '@/types'

function useDebounce<T>(value: T, delay = 300): T {
  const [debounced, setDebounced] = useState(value)
  useEffect(() => {
    const t = setTimeout(() => setDebounced(value), delay)
    return () => clearTimeout(t)
  }, [value, delay])
  return debounced
}

interface DesignationForm {
  designationCode: string
  name: string
  description: string
  departmentId: string
  grade: string
  level: string
  minSalary: string
  maxSalary: string
  isManagerial: boolean
}

const EMPTY_FORM: DesignationForm = {
  designationCode: '', name: '', description: '', departmentId: '',
  grade: '', level: '', minSalary: '', maxSalary: '', isManagerial: false,
}

export function DesignationListPage() {
  const [page, setPage] = useState(0)
  const [search, setSearch] = useState('')
  const debouncedSearch = useDebounce(search)
  const [showDialog, setShowDialog] = useState(false)
  const [editing, setEditing] = useState<Designation | null>(null)
  const [form, setForm] = useState<DesignationForm>(EMPTY_FORM)
  const [formError, setFormError] = useState<string | null>(null)

  useEffect(() => { setPage(0) }, [debouncedSearch])

  const { data, isLoading, isFetching } = useDesignations({ search: debouncedSearch, page, size: 10 })
  const { data: departments } = useDepartments({ size: 100 })
  const createMutation = useCreateDesignation()
  const updateMutation = useUpdateDesignation()
  const deleteMutation = useDeleteDesignation()

  const designations = data?.content ?? []
  const totalElements = data?.totalElements ?? 0
  const totalPages = data?.totalPages ?? 0

  const deptMap = new Map((departments?.content ?? []).map((d) => [d.id, d.name]))

  const setField = <K extends keyof DesignationForm>(key: K, value: DesignationForm[K]) =>
    setForm((prev) => ({ ...prev, [key]: value }))

  const openCreate = () => {
    setEditing(null)
    setForm(EMPTY_FORM)
    setFormError(null)
    setShowDialog(true)
  }

  const openEdit = (des: Designation) => {
    setEditing(des)
    setForm({
      designationCode: des.designationCode,
      name: des.name,
      description: des.description ?? '',
      departmentId: des.departmentId ? String(des.departmentId) : '',
      grade: des.grade ?? '',
      level: des.level != null ? String(des.level) : '',
      minSalary: des.minSalary != null ? String(des.minSalary) : '',
      maxSalary: des.maxSalary != null ? String(des.maxSalary) : '',
      isManagerial: des.isManagerial,
    })
    setFormError(null)
    setShowDialog(true)
  }

  const handleSubmit = () => {
    if (!form.designationCode.trim() || !form.name.trim()) {
      setFormError('Code and name are required.')
      return
    }
    const payload: DesignationCreateRequest = {
      designationCode: form.designationCode.trim(),
      name: form.name.trim(),
      description: form.description.trim() || undefined,
      departmentId: form.departmentId ? Number(form.departmentId) : undefined,
      grade: form.grade.trim() || undefined,
      level: form.level ? Number(form.level) : undefined,
      minSalary: form.minSalary ? Number(form.minSalary) : undefined,
      maxSalary: form.maxSalary ? Number(form.maxSalary) : undefined,
      isManagerial: form.isManagerial,
    }
    if (editing) {
      updateMutation.mutate(
        { id: editing.id, data: payload },
        { onSuccess: () => setShowDialog(false), onError: (err: any) => setFormError(err.message || 'Update failed') }
      )
    } else {
      createMutation.mutate(payload, {
        onSuccess: () => { setShowDialog(false); setPage(0) },
        onError: (err: any) => setFormError(err.message || 'Create failed'),
      })
    }
  }

  const handleDelete = (des: Designation) => {
    if (window.confirm(`Delete "${des.name}"?`)) {
      deleteMutation.mutate(des.id)
    }
  }

  const saving = createMutation.isPending || updateMutation.isPending

  if (isLoading) return <PageLoader message="Loading designations..." />

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-3xl font-bold tracking-tight">Designations</h1>
          <p className="text-muted-foreground">{totalElements} designations</p>
        </div>
        <Button onClick={openCreate}><Plus className="mr-2 h-4 w-4" /> Add Designation</Button>
      </div>

      <Card>
        <CardHeader>
          <CardTitle>Designation Directory</CardTitle>
          <div className="relative pt-2">
            <Search className="absolute left-3 top-1/2 transform -translate-y-1/2 h-4 w-4 text-muted-foreground" />
            <Input
              placeholder="Search by name or code..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              className="pl-10 max-w-sm"
            />
          </div>
        </CardHeader>
        <CardContent>
          <div className="rounded-md border">
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Code</TableHead>
                  <TableHead>Name</TableHead>
                  <TableHead>Grade</TableHead>
                  <TableHead>Level</TableHead>
                  <TableHead>Department</TableHead>
                  <TableHead>Salary Range</TableHead>
                  <TableHead>Managerial</TableHead>
                  <TableHead className="text-right">Actions</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {designations.map((des, i) => (
                  <motion.tr
                    key={des.id}
                    initial={{ opacity: 0 }}
                    animate={{ opacity: 1 }}
                    transition={{ delay: i * 0.02 }}
                    className="border-b hover:bg-muted/50"
                  >
                    <TableCell className="font-mono text-sm">{des.designationCode}</TableCell>
                    <TableCell className="font-medium">{des.name}</TableCell>
                    <TableCell>{des.grade || '—'}</TableCell>
                    <TableCell>{des.level ?? '—'}</TableCell>
                    <TableCell className="text-sm">{des.departmentId ? deptMap.get(des.departmentId) || `#${des.departmentId}` : '—'}</TableCell>
                    <TableCell className="text-sm">
                      {des.minSalary != null && des.maxSalary != null
                        ? `₹${des.minSalary.toLocaleString()} – ₹${des.maxSalary.toLocaleString()}`
                        : '—'}
                    </TableCell>
                    <TableCell>
                      {des.isManagerial
                        ? <Badge variant="success">Yes</Badge>
                        : <Badge variant="secondary">No</Badge>}
                    </TableCell>
                    <TableCell className="text-right">
                      <DropdownMenu>
                        <DropdownMenuTrigger asChild>
                          <Button variant="ghost" size="icon"><MoreHorizontal className="h-4 w-4" /></Button>
                        </DropdownMenuTrigger>
                        <DropdownMenuContent align="end">
                          <DropdownMenuItem onClick={() => openEdit(des)}>
                            <Edit2 className="mr-2 h-4 w-4" /> Edit
                          </DropdownMenuItem>
                          <DropdownMenuItem className="text-destructive" onClick={() => handleDelete(des)}>
                            <Trash2 className="mr-2 h-4 w-4" /> Delete
                          </DropdownMenuItem>
                        </DropdownMenuContent>
                      </DropdownMenu>
                    </TableCell>
                  </motion.tr>
                ))}
                {designations.length === 0 && (
                  <TableRow>
                    <TableCell colSpan={8} className="text-center py-12 text-muted-foreground">
                      {isFetching ? 'Searching...' : 'No designations found'}
                    </TableCell>
                  </TableRow>
                )}
              </TableBody>
            </Table>
          </div>

          {totalPages > 1 && (
            <div className="flex items-center justify-between mt-4">
              <p className="text-sm text-muted-foreground">
                Showing {totalElements === 0 ? 0 : page * 10 + 1} to {Math.min((page + 1) * 10, totalElements)} of {totalElements}
              </p>
              <div className="flex items-center gap-2">
                <Button variant="outline" size="sm" disabled={page === 0} onClick={() => setPage(p => Math.max(0, p - 1))}>
                  <ChevronLeft className="h-4 w-4" />
                </Button>
                <span className="text-sm">Page {page + 1} of {totalPages}</span>
                <Button variant="outline" size="sm" disabled={page >= totalPages - 1} onClick={() => setPage(p => Math.min(totalPages - 1, p + 1))}>
                  <ChevronRight className="h-4 w-4" />
                </Button>
              </div>
            </div>
          )}
        </CardContent>
      </Card>

      {/* Create / Edit Dialog */}
      <Dialog open={showDialog} onOpenChange={setShowDialog}>
        <DialogContent className="sm:max-w-lg">
          <DialogHeader>
            <DialogTitle>{editing ? 'Edit Designation' : 'Add Designation'}</DialogTitle>
          </DialogHeader>
          <div className="space-y-4 py-2 max-h-[70vh] overflow-y-auto pr-2">
            {formError && <p className="text-sm text-destructive bg-destructive/10 p-2 rounded">{formError}</p>}
            <div className="grid gap-4 grid-cols-2">
              <div className="space-y-2">
                <Label>Code *</Label>
                <Input value={form.designationCode} onChange={(e) => setField('designationCode', e.target.value)} placeholder="SE1" disabled={!!editing} />
              </div>
              <div className="space-y-2">
                <Label>Name *</Label>
                <Input value={form.name} onChange={(e) => setField('name', e.target.value)} placeholder="Software Engineer" />
              </div>
            </div>
            <div className="space-y-2">
              <Label>Description</Label>
              <Input value={form.description} onChange={(e) => setField('description', e.target.value)} placeholder="Role description" />
            </div>
            <div className="grid gap-4 grid-cols-2">
              <div className="space-y-2">
                <Label>Department</Label>
                <Select value={form.departmentId || 'none'} onValueChange={(v) => setField('departmentId', v === 'none' ? '' : v)}>
                  <SelectTrigger><SelectValue placeholder="None" /></SelectTrigger>
                  <SelectContent>
                    <SelectItem value="none">None</SelectItem>
                    {departments?.content.map((d) => (
                      <SelectItem key={d.id} value={String(d.id)}>{d.name}</SelectItem>
                    ))}
                  </SelectContent>
                </Select>
              </div>
              <div className="space-y-2">
                <Label>Grade</Label>
                <Input value={form.grade} onChange={(e) => setField('grade', e.target.value)} placeholder="A1" />
              </div>
            </div>
            <div className="grid gap-4 grid-cols-2">
              <div className="space-y-2">
                <Label>Level</Label>
                <Input type="number" value={form.level} onChange={(e) => setField('level', e.target.value)} placeholder="3" />
              </div>
              <div className="flex items-center gap-2 pt-6">
                <input
                  type="checkbox"
                  id="isManagerial"
                  checked={form.isManagerial}
                  onChange={(e) => setField('isManagerial', e.target.checked)}
                  className="h-4 w-4 rounded border-gray-300"
                />
                <Label htmlFor="isManagerial" className="cursor-pointer">Managerial role</Label>
              </div>
            </div>
            <div className="grid gap-4 grid-cols-2">
              <div className="space-y-2">
                <Label>Min Salary (₹)</Label>
                <Input type="number" value={form.minSalary} onChange={(e) => setField('minSalary', e.target.value)} placeholder="200000" />
              </div>
              <div className="space-y-2">
                <Label>Max Salary (₹)</Label>
                <Input type="number" value={form.maxSalary} onChange={(e) => setField('maxSalary', e.target.value)} placeholder="800000" />
              </div>
            </div>
          </div>
          <DialogFooter>
            <DialogClose asChild><Button variant="outline">Cancel</Button></DialogClose>
            <Button onClick={handleSubmit} disabled={saving}>
              {saving ? <Loader2 className="mr-2 h-4 w-4 animate-spin" /> : null}
              {editing ? 'Update' : 'Create'}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  )
}
