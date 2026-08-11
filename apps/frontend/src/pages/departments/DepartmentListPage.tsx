import { useEffect, useState } from 'react'
import {
  Plus, Search, ChevronLeft, ChevronRight, Loader2, Edit2, Trash2, MoreHorizontal,
} from 'lucide-react'
import { useDepartments, useCreateDepartment, useUpdateDepartment, useDeleteDepartment } from '@/hooks/useDepartments'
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
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { PageLoader } from '@/components/common/LoadingSpinner'
import { motion } from 'motion/react'
import type { Department, DepartmentCreateRequest } from '@/types'

function useDebounce<T>(value: T, delay = 300): T {
  const [debounced, setDebounced] = useState(value)
  useEffect(() => {
    const t = setTimeout(() => setDebounced(value), delay)
    return () => clearTimeout(t)
  }, [value, delay])
  return debounced
}

export function DepartmentListPage() {
  const [page, setPage] = useState(0)
  const [search, setSearch] = useState('')
  const debouncedSearch = useDebounce(search)
  const [showDialog, setShowDialog] = useState(false)
  const [editing, setEditing] = useState<Department | null>(null)

  // Form state
  const [formCode, setFormCode] = useState('')
  const [formName, setFormName] = useState('')
  const [formDesc, setFormDesc] = useState('')
  const [formLocation, setFormLocation] = useState('')
  const [formError, setFormError] = useState<string | null>(null)

  useEffect(() => { setPage(0) }, [debouncedSearch])

  const { data, isLoading, isFetching } = useDepartments({ search: debouncedSearch, page, size: 10 })
  const createMutation = useCreateDepartment()
  const updateMutation = useUpdateDepartment()
  const deleteMutation = useDeleteDepartment()

  const departments = data?.content ?? []
  const totalElements = data?.totalElements ?? 0
  const totalPages = data?.totalPages ?? 0

  const openCreate = () => {
    setEditing(null)
    setFormCode('')
    setFormName('')
    setFormDesc('')
    setFormLocation('')
    setFormError(null)
    setShowDialog(true)
  }

  const openEdit = (dept: Department) => {
    setEditing(dept)
    setFormCode(dept.departmentCode)
    setFormName(dept.name)
    setFormDesc(dept.description ?? '')
    setFormLocation(dept.location ?? '')
    setFormError(null)
    setShowDialog(true)
  }

  const handleSubmit = () => {
    if (!formCode.trim() || !formName.trim()) {
      setFormError('Code and name are required.')
      return
    }
    const payload: DepartmentCreateRequest = {
      departmentCode: formCode.trim(),
      name: formName.trim(),
      description: formDesc.trim() || undefined,
      location: formLocation.trim() || undefined,
    }
    if (editing) {
      updateMutation.mutate(
        { id: editing.id, data: payload },
        {
          onSuccess: () => setShowDialog(false),
          onError: (err: any) => setFormError(err.message || 'Update failed'),
        }
      )
    } else {
      createMutation.mutate(payload, {
        onSuccess: () => { setShowDialog(false); setPage(0) },
        onError: (err: any) => setFormError(err.message || 'Create failed'),
      })
    }
  }

  const handleDelete = (dept: Department) => {
    if (window.confirm(`Delete "${dept.name}"? Employees in this department may be affected.`)) {
      deleteMutation.mutate(dept.id)
    }
  }

  const saving = createMutation.isPending || updateMutation.isPending

  if (isLoading) return <PageLoader message="Loading departments..." />

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-3xl font-bold tracking-tight">Departments</h1>
          <p className="text-muted-foreground">{totalElements} departments</p>
        </div>
        <Button onClick={openCreate}><Plus className="mr-2 h-4 w-4" /> Add Department</Button>
      </div>

      <Card>
        <CardHeader>
          <CardTitle>Department Directory</CardTitle>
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
                  <TableHead>Description</TableHead>
                  <TableHead>Location</TableHead>
                  <TableHead>Employees</TableHead>
                  <TableHead className="text-right">Actions</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {departments.map((dept, i) => (
                  <motion.tr
                    key={dept.id}
                    initial={{ opacity: 0 }}
                    animate={{ opacity: 1 }}
                    transition={{ delay: i * 0.02 }}
                    className="border-b hover:bg-muted/50"
                  >
                    <TableCell className="font-mono text-sm">{dept.departmentCode}</TableCell>
                    <TableCell className="font-medium">{dept.name}</TableCell>
                    <TableCell className="text-sm text-muted-foreground max-w-[200px] truncate">{dept.description || '—'}</TableCell>
                    <TableCell className="text-sm">{dept.location || '—'}</TableCell>
                    <TableCell>
                      <Badge variant="secondary">{dept.employeeCount}</Badge>
                    </TableCell>
                    <TableCell className="text-right">
                      <DropdownMenu>
                        <DropdownMenuTrigger asChild>
                          <Button variant="ghost" size="icon"><MoreHorizontal className="h-4 w-4" /></Button>
                        </DropdownMenuTrigger>
                        <DropdownMenuContent align="end">
                          <DropdownMenuItem onClick={() => openEdit(dept)}>
                            <Edit2 className="mr-2 h-4 w-4" /> Edit
                          </DropdownMenuItem>
                          <DropdownMenuItem className="text-destructive" onClick={() => handleDelete(dept)}>
                            <Trash2 className="mr-2 h-4 w-4" /> Delete
                          </DropdownMenuItem>
                        </DropdownMenuContent>
                      </DropdownMenu>
                    </TableCell>
                  </motion.tr>
                ))}
                {departments.length === 0 && (
                  <TableRow>
                    <TableCell colSpan={6} className="text-center py-12 text-muted-foreground">
                      {isFetching ? 'Searching...' : 'No departments found'}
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
        <DialogContent className="sm:max-w-md">
          <DialogHeader>
            <DialogTitle>{editing ? 'Edit Department' : 'Add Department'}</DialogTitle>
          </DialogHeader>
          <div className="space-y-4 py-2">
            {formError && <p className="text-sm text-destructive bg-destructive/10 p-2 rounded">{formError}</p>}
            <div className="space-y-2">
              <Label>Code *</Label>
              <Input value={formCode} onChange={(e) => setFormCode(e.target.value)} placeholder="HR" disabled={!!editing} />
            </div>
            <div className="space-y-2">
              <Label>Name *</Label>
              <Input value={formName} onChange={(e) => setFormName(e.target.value)} placeholder="Human Resources" />
            </div>
            <div className="space-y-2">
              <Label>Description</Label>
              <Input value={formDesc} onChange={(e) => setFormDesc(e.target.value)} placeholder="Company description" />
            </div>
            <div className="space-y-2">
              <Label>Location</Label>
              <Input value={formLocation} onChange={(e) => setFormLocation(e.target.value)} placeholder="Head Office" />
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
