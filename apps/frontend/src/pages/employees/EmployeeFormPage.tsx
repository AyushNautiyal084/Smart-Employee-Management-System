import { useEffect, useState } from 'react'
import { useParams, useNavigate } from 'react-router-dom'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { ArrowLeft, Save, Loader2, Copy, Check, KeyRound, AlertCircle } from 'lucide-react'
import { useCreateEmployee, useUpdateEmployee, useEmployee, useManagers } from '@/hooks/useEmployees'
import { useDepartments } from '@/hooks/useDepartments'
import { useDesignations } from '@/hooks/useDesignations'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { PageLoader } from '@/components/common/LoadingSpinner'
import { motion } from 'motion/react'

const employeeSchema = z.object({
  employeeCode: z.string().min(1, 'Employee code is required'),
  firstName: z.string().min(1, 'First name is required'),
  lastName: z.string().min(1, 'Last name is required'),
  middleName: z.string().optional(),
  email: z.string().email('Invalid email address'),
  phone: z.string().optional(),
  dateOfBirth: z.string().optional(),
  gender: z.string().min(1, 'Gender is required'),
  address: z.string().optional(),
  city: z.string().optional(),
  state: z.string().optional(),
  pincode: z.string().optional(),
  departmentId: z.string().min(1, 'Department is required'),
  designationId: z.string().min(1, 'Designation is required'),
  reportingManagerId: z.string().optional(),
  dateOfJoining: z.string().min(1, 'Date of joining is required'),
  employmentType: z.string().min(1, 'Employment type is required'),
  basicSalary: z.string().optional(),
})

type EmployeeFormData = z.infer<typeof employeeSchema>

export function EmployeeFormPage() {
  const { id } = useParams<{ id: string }>()
  const navigate = useNavigate()
  const isEditMode = Boolean(id)
  const employeeId = id ? parseInt(id) : undefined

  const { data: employee, isLoading: employeeLoading } = useEmployee(employeeId)
  const { data: departments } = useDepartments({ size: 100 })
  const { data: designations } = useDesignations({ size: 100 })
  const { data: managers } = useManagers()

  const createMutation = useCreateEmployee()
  const updateMutation = useUpdateEmployee()

  const [createdPassword, setCreatedPassword] = useState<string | null>(null)
  const [copied, setCopied] = useState(false)

  const {
    register,
    handleSubmit,
    setValue,
    watch,
    formState: { errors, isSubmitting },
  } = useForm<EmployeeFormData>({
    resolver: zodResolver(employeeSchema),
    defaultValues: {
      gender: 'MALE',
      employmentType: 'PERMANENT',
      departmentId: '',
      designationId: '',
    },
  })

  // Pre-fill form in edit mode once the employee loads
  useEffect(() => {
    if (isEditMode && employee) {
      setValue('employeeCode', employee.employeeCode)
      setValue('firstName', employee.firstName)
      setValue('lastName', employee.lastName)
      setValue('middleName', employee.middleName ?? '')
      setValue('email', employee.email)
      setValue('phone', employee.phone ?? '')
      setValue('dateOfBirth', employee.dateOfBirth ?? '')
      setValue('gender', employee.gender)
      setValue('address', employee.address ?? '')
      setValue('city', employee.city ?? '')
      setValue('state', employee.state ?? '')
      setValue('pincode', employee.pincode ?? '')
      setValue('departmentId', employee.departmentId ? String(employee.departmentId) : '')
      setValue('designationId', employee.designationId ? String(employee.designationId) : '')
      setValue('reportingManagerId', employee.reportingManagerId ? String(employee.reportingManagerId) : '')
      setValue('dateOfJoining', employee.dateOfJoining)
      setValue('employmentType', employee.employmentType ?? 'PERMANENT')
      setValue('basicSalary', employee.basicSalary ? String(employee.basicSalary) : '')
    }
  }, [isEditMode, employee, setValue])

  const handleCopyPassword = async () => {
    if (!createdPassword) return
    try {
      await navigator.clipboard.writeText(createdPassword)
      setCopied(true)
      setTimeout(() => setCopied(false), 2000)
    } catch {
      // clipboard unavailable — ignore
    }
  }

  const onSubmit = (data: EmployeeFormData) => {
    const payload = {
      ...data,
      departmentId: parseInt(data.departmentId),
      designationId: parseInt(data.designationId),
      reportingManagerId: data.reportingManagerId ? parseInt(data.reportingManagerId) : undefined,
      basicSalary: data.basicSalary ? parseFloat(data.basicSalary) : undefined,
    }

    if (isEditMode && employeeId) {
      updateMutation.mutate(
        { id: employeeId, data: payload },
        {
          onSuccess: () => navigate('/employees'),
          onError: (err: any) => window.alert(err.message || 'Failed to update employee'),
        }
      )
    } else {
      createMutation.mutate(payload, {
        onSuccess: (res) => {
          setCreatedPassword(res.data.tempPassword)
        },
        onError: (err: any) => window.alert(err.message || 'Failed to create employee'),
      })
    }
  }

  const watchedGender = watch('gender')
  const watchedEmploymentType = watch('employmentType')
  const watchedDepartmentId = watch('departmentId')
  const watchedDesignationId = watch('designationId')
  const watchedManagerId = watch('reportingManagerId')

  if (isEditMode && employeeLoading) {
    return <PageLoader message="Loading employee..." />
  }

  // After a successful create, show the temp password before leaving
  if (createdPassword) {
    return (
      <div className="flex items-start justify-center min-h-[60vh]">
        <Card className="w-full max-w-md">
          <CardHeader>
            <CardTitle className="flex items-center gap-2">
              <KeyRound className="h-5 w-5 text-primary" />
              Employee Created
            </CardTitle>
            <CardDescription>
              A login account has been provisioned for this employee.
            </CardDescription>
          </CardHeader>
          <CardContent className="space-y-4">
            <div className="rounded-md border border-amber-300 bg-amber-50 p-4">
              <p className="flex items-start gap-2 text-sm font-medium text-amber-900">
                <AlertCircle className="h-4 w-4 mt-0.5 shrink-0" />
                Save this temporary password now — it is shown only once.
              </p>
              <div className="mt-3 flex items-center gap-2">
                <code className="flex-1 rounded bg-white px-3 py-2 text-sm font-mono border">
                  {createdPassword}
                </code>
                <Button type="button" variant="outline" size="icon" onClick={handleCopyPassword}>
                  {copied ? <Check className="h-4 w-4 text-green-600" /> : <Copy className="h-4 w-4" />}
                </Button>
              </div>
              <p className="mt-2 text-xs text-amber-700">
                The employee must change this password on their first login.
              </p>
            </div>
            <div className="flex justify-end gap-2">
              <Button type="button" variant="outline" onClick={() => navigate('/employees')}>
                Back to List
              </Button>
            </div>
          </CardContent>
        </Card>
      </div>
    )
  }

  return (
    <div className="space-y-6">
      <div className="flex items-center gap-4">
        <Button variant="ghost" size="icon" onClick={() => navigate(-1)}>
          <ArrowLeft className="h-5 w-5" />
        </Button>
        <div>
          <h1 className="text-3xl font-bold tracking-tight">
            {isEditMode ? 'Edit Employee' : 'Add New Employee'}
          </h1>
          <p className="text-muted-foreground">
            {isEditMode ? 'Update employee information' : 'Fill in the details to create a new employee'}
          </p>
        </div>
      </div>

      <form onSubmit={handleSubmit(onSubmit)}>
        <div className="grid gap-6 md:grid-cols-2">
          {/* Basic Information */}
          <motion.div initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 0.4 }}>
            <Card>
              <CardHeader>
                <CardTitle>Basic Information</CardTitle>
                <CardDescription>Personal details</CardDescription>
              </CardHeader>
              <CardContent className="space-y-4">
                <div className="grid gap-4 md:grid-cols-2">
                  <div className="space-y-2">
                    <Label htmlFor="employeeCode">Employee Code *</Label>
                    <Input id="employeeCode" placeholder="THDC0051" {...register('employeeCode')} disabled={isEditMode} />
                    {errors.employeeCode && <p className="text-sm text-destructive">{errors.employeeCode.message}</p>}
                  </div>
                  <div className="space-y-2">
                    <Label htmlFor="gender">Gender *</Label>
                    <Select value={watchedGender} onValueChange={(v) => setValue('gender', v)}>
                      <SelectTrigger><SelectValue placeholder="Select" /></SelectTrigger>
                      <SelectContent>
                        <SelectItem value="MALE">Male</SelectItem>
                        <SelectItem value="FEMALE">Female</SelectItem>
                        <SelectItem value="OTHER">Other</SelectItem>
                      </SelectContent>
                    </Select>
                    {errors.gender && <p className="text-sm text-destructive">{errors.gender.message}</p>}
                  </div>
                </div>

                <div className="grid gap-4 md:grid-cols-2">
                  <div className="space-y-2">
                    <Label htmlFor="firstName">First Name *</Label>
                    <Input id="firstName" placeholder="John" {...register('firstName')} />
                    {errors.firstName && <p className="text-sm text-destructive">{errors.firstName.message}</p>}
                  </div>
                  <div className="space-y-2">
                    <Label htmlFor="lastName">Last Name *</Label>
                    <Input id="lastName" placeholder="Doe" {...register('lastName')} />
                    {errors.lastName && <p className="text-sm text-destructive">{errors.lastName.message}</p>}
                  </div>
                </div>

                <div className="grid gap-4 md:grid-cols-2">
                  <div className="space-y-2">
                    <Label htmlFor="email">Email *</Label>
                    <Input id="email" type="email" placeholder="john@thdc.co.in" {...register('email')} disabled={isEditMode} />
                    {errors.email && <p className="text-sm text-destructive">{errors.email.message}</p>}
                  </div>
                  <div className="space-y-2">
                    <Label htmlFor="phone">Phone</Label>
                    <Input id="phone" placeholder="+91 70000 10001" {...register('phone')} />
                  </div>
                </div>

                <div className="space-y-2">
                  <Label htmlFor="dateOfBirth">Date of Birth</Label>
                  <Input id="dateOfBirth" type="date" {...register('dateOfBirth')} />
                </div>
              </CardContent>
            </Card>
          </motion.div>

          {/* Employment Details */}
          <motion.div initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 0.4, delay: 0.1 }}>
            <Card>
              <CardHeader>
                <CardTitle>Employment Details</CardTitle>
                <CardDescription>Work-related information</CardDescription>
              </CardHeader>
              <CardContent className="space-y-4">
                <div className="space-y-2">
                  <Label htmlFor="departmentId">Department *</Label>
                  <Select value={watchedDepartmentId} onValueChange={(v) => setValue('departmentId', v)}>
                    <SelectTrigger><SelectValue placeholder="Select department" /></SelectTrigger>
                    <SelectContent>
                      {departments?.content.map((dept) => (
                        <SelectItem key={dept.id} value={String(dept.id)}>
                          {dept.name}
                        </SelectItem>
                      ))}
                    </SelectContent>
                  </Select>
                  {errors.departmentId && <p className="text-sm text-destructive">{errors.departmentId.message}</p>}
                </div>

                <div className="space-y-2">
                  <Label htmlFor="designationId">Designation *</Label>
                  <Select value={watchedDesignationId} onValueChange={(v) => setValue('designationId', v)}>
                    <SelectTrigger><SelectValue placeholder="Select designation" /></SelectTrigger>
                    <SelectContent>
                      {designations?.content.map((des) => (
                        <SelectItem key={des.id} value={String(des.id)}>
                          {des.name}{des.grade ? ` (${des.grade})` : ''}
                        </SelectItem>
                      ))}
                    </SelectContent>
                  </Select>
                  {errors.designationId && <p className="text-sm text-destructive">{errors.designationId.message}</p>}
                </div>

                <div className="space-y-2">
                  <Label htmlFor="reportingManagerId">Reporting Manager</Label>
                  <Select value={watchedManagerId || ''} onValueChange={(v) => setValue('reportingManagerId', v)}>
                    <SelectTrigger><SelectValue placeholder="Select manager" /></SelectTrigger>
                    <SelectContent>
                      {managers?.map((emp) => (
                        <SelectItem key={emp.id} value={String(emp.id)}>
                          {emp.fullName}{emp.designationName ? ` — ${emp.designationName}` : ''}
                        </SelectItem>
                      ))}
                    </SelectContent>
                  </Select>
                </div>

                <div className="grid gap-4 md:grid-cols-2">
                  <div className="space-y-2">
                    <Label htmlFor="dateOfJoining">Date of Joining *</Label>
                    <Input id="dateOfJoining" type="date" {...register('dateOfJoining')} />
                    {errors.dateOfJoining && <p className="text-sm text-destructive">{errors.dateOfJoining.message}</p>}
                  </div>
                  <div className="space-y-2">
                    <Label htmlFor="employmentType">Employment Type *</Label>
                    <Select value={watchedEmploymentType} onValueChange={(v) => setValue('employmentType', v)}>
                      <SelectTrigger><SelectValue placeholder="Select type" /></SelectTrigger>
                      <SelectContent>
                        <SelectItem value="PERMANENT">Permanent</SelectItem>
                        <SelectItem value="CONTRACT">Contract</SelectItem>
                        <SelectItem value="TEMPORARY">Temporary</SelectItem>
                        <SelectItem value="INTERN">Intern</SelectItem>
                        <SelectItem value="CONSULTANT">Consultant</SelectItem>
                      </SelectContent>
                    </Select>
                  </div>
                </div>

                <div className="space-y-2">
                  <Label htmlFor="basicSalary">Basic Salary (₹)</Label>
                  <Input id="basicSalary" type="number" placeholder="30000" {...register('basicSalary')} />
                </div>
              </CardContent>
            </Card>
          </motion.div>

          {/* Address */}
          <motion.div initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 0.4, delay: 0.2 }} className="md:col-span-2">
            <Card>
              <CardHeader>
                <CardTitle>Address</CardTitle>
              </CardHeader>
              <CardContent className="space-y-4">
                <div className="space-y-2">
                  <Label htmlFor="address">Address</Label>
                  <Input id="address" placeholder="100 Sector 15" {...register('address')} />
                </div>
                <div className="grid gap-4 md:grid-cols-3">
                  <div className="space-y-2">
                    <Label htmlFor="city">City</Label>
                    <Input id="city" placeholder="Tehri Garhwal" {...register('city')} />
                  </div>
                  <div className="space-y-2">
                    <Label htmlFor="state">State</Label>
                    <Input id="state" placeholder="Uttarakhand" {...register('state')} />
                  </div>
                  <div className="space-y-2">
                    <Label htmlFor="pincode">Pincode</Label>
                    <Input id="pincode" placeholder="249193" {...register('pincode')} />
                  </div>
                </div>
              </CardContent>
            </Card>
          </motion.div>
        </div>

        <div className="flex justify-end gap-4 mt-6">
          <Button type="button" variant="outline" onClick={() => navigate(-1)}>Cancel</Button>
          <Button type="submit" disabled={isSubmitting || createMutation.isPending || updateMutation.isPending}>
            {(isSubmitting || createMutation.isPending || updateMutation.isPending) ? (
              <><Loader2 className="mr-2 h-4 w-4 animate-spin" /> Saving...</>
            ) : (
              <><Save className="mr-2 h-4 w-4" /> {isEditMode ? 'Update Employee' : 'Create Employee'}</>
            )}
          </Button>
        </div>
      </form>
    </div>
  )
}
