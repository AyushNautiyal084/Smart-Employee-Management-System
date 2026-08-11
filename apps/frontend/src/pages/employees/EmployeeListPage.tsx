import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { Plus, Search, MoreHorizontal, Edit, Trash2, Eye, ChevronLeft, ChevronRight } from 'lucide-react'
import { useEmployees, useDeleteEmployee, useDeactivateEmployee, useReactivateEmployee } from '@/hooks/useEmployees'
import { useDepartments } from '@/hooks/useDepartments'
import { useDesignations } from '@/hooks/useDesignations'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Badge } from '@/components/ui/badge'
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { PageLoader } from '@/components/common/LoadingSpinner'
import { motion } from 'motion/react'
import type { EmployeeStatus, EmploymentType } from '@/types'

const EMPLOYEE_STATUSES: EmployeeStatus[] = ['ACTIVE', 'INACTIVE', 'ON_LEAVE', 'SUSPENDED', 'TERMINATED', 'RESIGNED']
const EMPLOYMENT_TYPES: EmploymentType[] = ['PERMANENT', 'CONTRACT', 'TEMPORARY', 'INTERN', 'CONSULTANT']

function useDebounce<T>(value: T, delay = 300): T {
  const [debounced, setDebounced] = useState(value)
  useEffect(() => {
    const t = setTimeout(() => setDebounced(value), delay)
    return () => clearTimeout(t)
  }, [value, delay])
  return debounced
}

const statusVariants: Record<string, 'default' | 'secondary' | 'destructive' | 'success' | 'warning'> = {
  ACTIVE: 'success',
  INACTIVE: 'secondary',
  ON_LEAVE: 'warning',
  SUSPENDED: 'destructive',
  TERMINATED: 'destructive',
  RESIGNED: 'destructive',
}

export function EmployeeListPage() {
  const navigate = useNavigate()

  // Server-side state
  const [page, setPage] = useState(0)
  const [size] = useState(10)
  const [search, setSearch] = useState('')
  const [departmentId, setDepartmentId] = useState<number | undefined>()
  const [designationId, setDesignationId] = useState<number | undefined>()
  const [status, setStatus] = useState<EmployeeStatus | undefined>()
  const [employmentType, setEmploymentType] = useState<EmploymentType | undefined>()

  const debouncedSearch = useDebounce(search)

  // Reset to first page whenever any filter changes
  useEffect(() => {
    setPage(0)
  }, [debouncedSearch, departmentId, designationId, status, employmentType])

  const filters = {
    page,
    size,
    search: debouncedSearch || undefined,
    departmentId,
    designationId,
    status,
    employmentType,
  }

  const { data, isLoading, isFetching } = useEmployees(filters)
  const { data: departments } = useDepartments({ size: 100 })
  const { data: designations } = useDesignations({ size: 100 })

  const deleteMutation = useDeleteEmployee()
  const deactivateMutation = useDeactivateEmployee()
  const reactivateMutation = useReactivateEmployee()

  const employees = data?.content ?? []
  const totalElements = data?.totalElements ?? 0
  const totalPages = data?.totalPages ?? 0

  const handleDelete = (id: number, name: string) => {
    if (window.confirm(`Delete ${name}? This will terminate the employee account.`)) {
      deleteMutation.mutate(id)
    }
  }

  const handleToggleActive = (id: number, current: EmployeeStatus) => {
    if (current === 'ACTIVE') {
      if (window.confirm('Deactivate this employee?')) deactivateMutation.mutate(id)
    } else {
      reactivateMutation.mutate(id)
    }
  }

  const handleStatusFilterChange = (value: string) => {
    setStatus(value === 'all' ? undefined : value as EmployeeStatus)
  }

  const handleEmploymentTypeChange = (value: string) => {
    setEmploymentType(value === 'all' ? undefined : value as EmploymentType)
  }

  if (isLoading && employees.length === 0) {
    return <PageLoader message="Loading employees..." />
  }

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-3xl font-bold tracking-tight">Employees</h1>
          <p className="text-muted-foreground">
            Manage your organization's workforce • {totalElements} employees
          </p>
        </div>
        <Button asChild>
          <Link to="/employees/new">
            <Plus className="mr-2 h-4 w-4" />
            Add Employee
          </Link>
        </Button>
      </div>

      <Card>
        <CardHeader>
          <CardTitle>Employee Directory</CardTitle>
          {/* Filter bar */}
          <div className="flex flex-wrap items-center gap-2 pt-2">
            <div className="relative flex-1 min-w-[240px]">
              <Search className="absolute left-3 top-1/2 transform -translate-y-1/2 h-4 w-4 text-muted-foreground" />
              <Input
                placeholder="Search by name, code, or email..."
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                className="pl-10"
              />
            </div>
            <Select value={departmentId ? String(departmentId) : 'all'} onValueChange={(v) => setDepartmentId(v === 'all' ? undefined : Number(v))}>
              <SelectTrigger className="w-[180px]"><SelectValue placeholder="Department" /></SelectTrigger>
              <SelectContent>
                <SelectItem value="all">All Departments</SelectItem>
                {departments?.content.map((d) => (
                  <SelectItem key={d.id} value={String(d.id)}>{d.name}</SelectItem>
                ))}
              </SelectContent>
            </Select>
            <Select value={designationId ? String(designationId) : 'all'} onValueChange={(v) => setDesignationId(v === 'all' ? undefined : Number(v))}>
              <SelectTrigger className="w-[180px]"><SelectValue placeholder="Designation" /></SelectTrigger>
              <SelectContent>
                <SelectItem value="all">All Designations</SelectItem>
                {designations?.content.map((d) => (
                  <SelectItem key={d.id} value={String(d.id)}>{d.name}</SelectItem>
                ))}
              </SelectContent>
            </Select>
            <Select value={status ?? 'all'} onValueChange={handleStatusFilterChange}>
              <SelectTrigger className="w-[160px]"><SelectValue placeholder="Status" /></SelectTrigger>
              <SelectContent>
                <SelectItem value="all">All Statuses</SelectItem>
                {EMPLOYEE_STATUSES.map((s) => (
                  <SelectItem key={s} value={s}>{s.replace('_', ' ')}</SelectItem>
                ))}
              </SelectContent>
            </Select>
            <Select value={employmentType ?? 'all'} onValueChange={handleEmploymentTypeChange}>
              <SelectTrigger className="w-[170px]"><SelectValue placeholder="Employment" /></SelectTrigger>
              <SelectContent>
                <SelectItem value="all">All Types</SelectItem>
                {EMPLOYMENT_TYPES.map((t) => (
                  <SelectItem key={t} value={t}>{t}</SelectItem>
                ))}
              </SelectContent>
            </Select>
          </div>
        </CardHeader>
        <CardContent>
          <div className="rounded-md border">
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Code</TableHead>
                  <TableHead>Name</TableHead>
                  <TableHead>Department</TableHead>
                  <TableHead>Designation</TableHead>
                  <TableHead>Status</TableHead>
                  <TableHead>Phone</TableHead>
                  <TableHead className="text-right">Actions</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {employees.map((employee, index) => (
                  <motion.tr
                    key={employee.id}
                    initial={{ opacity: 0 }}
                    animate={{ opacity: 1 }}
                    transition={{ duration: 0.2, delay: index * 0.02 }}
                    className="border-b transition-colors hover:bg-muted/50 cursor-pointer"
                    onClick={() => navigate(`/employees/${employee.id}`)}
                  >
                    <TableCell className="font-mono text-sm">{employee.employeeCode}</TableCell>
                    <TableCell>
                      <div>
                        <div className="font-medium">{employee.fullName}</div>
                        <div className="text-sm text-muted-foreground">{employee.email}</div>
                      </div>
                    </TableCell>
                    <TableCell>{employee.departmentName}</TableCell>
                    <TableCell className="text-sm">{employee.designationName}</TableCell>
                    <TableCell>
                      <Badge variant={statusVariants[employee.status] || 'default'}>
                        {employee.status}
                      </Badge>
                    </TableCell>
                    <TableCell className="text-sm">{employee.phone}</TableCell>
                    <TableCell className="text-right">
                      <DropdownMenu>
                        <DropdownMenuTrigger asChild onClick={(e) => e.stopPropagation()}>
                          <Button variant="ghost" size="icon">
                            <MoreHorizontal className="h-4 w-4" />
                          </Button>
                        </DropdownMenuTrigger>
                        <DropdownMenuContent align="end">
                          <DropdownMenuItem onClick={() => navigate(`/employees/${employee.id}`)}>
                            <Eye className="mr-2 h-4 w-4" />
                            View Details
                          </DropdownMenuItem>
                          <DropdownMenuItem onClick={() => navigate(`/employees/${employee.id}/edit`)}>
                            <Edit className="mr-2 h-4 w-4" />
                            Edit
                          </DropdownMenuItem>
                          <DropdownMenuSeparator />
                          <DropdownMenuItem onClick={(e) => { e.stopPropagation(); handleToggleActive(employee.id, employee.status) }}>
                            {employee.status === 'ACTIVE' ? 'Deactivate' : 'Reactivate'}
                          </DropdownMenuItem>
                          <DropdownMenuItem
                            className="text-destructive"
                            onClick={(e) => {
                              e.stopPropagation()
                              handleDelete(employee.id, employee.fullName)
                            }}
                          >
                            <Trash2 className="mr-2 h-4 w-4" />
                            Delete
                          </DropdownMenuItem>
                        </DropdownMenuContent>
                      </DropdownMenu>
                    </TableCell>
                  </motion.tr>
                ))}
                {employees.length === 0 && (
                  <TableRow>
                    <TableCell colSpan={7} className="text-center py-12">
                      <p className="text-muted-foreground">
                        {isFetching ? 'Searching...' : 'No employees found'}
                      </p>
                    </TableCell>
                  </TableRow>
                )}
              </TableBody>
            </Table>
          </div>

          {/* Pagination */}
          {totalPages > 1 && (
            <div className="flex items-center justify-between mt-4">
              <p className="text-sm text-muted-foreground">
                Showing {totalElements === 0 ? 0 : page * size + 1} to{' '}
                {Math.min((page + 1) * size, totalElements)} of {totalElements}
              </p>
              <div className="flex items-center gap-2">
                <Button
                  variant="outline"
                  size="sm"
                  disabled={page === 0}
                  onClick={() => setPage((p) => Math.max(0, p - 1))}
                >
                  <ChevronLeft className="h-4 w-4" />
                </Button>
                <span className="text-sm">
                  Page {page + 1} of {totalPages}
                </span>
                <Button
                  variant="outline"
                  size="sm"
                  disabled={page >= totalPages - 1}
                  onClick={() => setPage((p) => Math.min(totalPages - 1, p + 1))}
                >
                  <ChevronRight className="h-4 w-4" />
                </Button>
              </div>
            </div>
          )}
        </CardContent>
      </Card>
    </div>
  )
}
