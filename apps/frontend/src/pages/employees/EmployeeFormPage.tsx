import { useEffect } from 'react'
import { useParams, useNavigate } from 'react-router-dom'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { ArrowLeft, Save, Loader2 } from 'lucide-react'
import { useAppStore } from '@/stores/employeeStore'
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
  const {
    departments,
    designations,
    employees,
    createEmployee,
    updateEmployee,
    isLoading,
  } = useAppStore()

  const isEditMode = Boolean(id)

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

  // Pre-fill form in edit mode
  useEffect(() => {
    if (isEditMode && id) {
      const emp = employees.find(e => e.id === parseInt(id))
      if (emp) {
        setValue('employeeCode', emp.employeeCode)
        setValue('firstName', emp.firstName)
        setValue('lastName', emp.lastName)
        setValue('middleName', '')
        setValue('email', emp.email)
        setValue('phone', emp.phone)
        setValue('dateOfBirth', emp.dateOfBirth)
        setValue('gender', emp.gender)
        setValue('address', emp.address)
        setValue('city', emp.city)
        setValue('state', emp.state)
        setValue('pincode', emp.pincode)
        setValue('departmentId', String(emp.departmentId))
        setValue('designationId', String(emp.designationId))
        setValue('reportingManagerId', emp.reportingManagerId ? String(emp.reportingManagerId) : '')
        setValue('dateOfJoining', emp.dateOfJoining)
        setValue('employmentType', emp.employmentType)
        setValue('basicSalary', String(emp.basicSalary))
      }
    }
  }, [isEditMode, id, employees, setValue])

  const onSubmit = (data: EmployeeFormData) => {
    const payload = {
      ...data,
      departmentId: parseInt(data.departmentId),
      designationId: parseInt(data.designationId),
      reportingManagerId: data.reportingManagerId ? parseInt(data.reportingManagerId) : null,
      basicSalary: data.basicSalary ? parseFloat(data.basicSalary) : 30000,
    }

    if (isEditMode && id) {
      updateEmployee(parseInt(id), payload)
    } else {
      createEmployee(payload)
    }
    navigate('/employees')
  }

  const watchedGender = watch('gender')
  const watchedEmploymentType = watch('employmentType')
  const watchedDepartmentId = watch('departmentId')
  const watchedDesignationId = watch('designationId')
  const watchedManagerId = watch('reportingManagerId')

  // Filter managers: only senior employees
  const potentialManagers = employees.filter(e =>
    e.status === 'ACTIVE' && e.designationLevel >= 7
  ).slice(0, 20)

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
                    <Input id="email" type="email" placeholder="john@thdc.co.in" {...register('email')} />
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
                      {departments.map((dept) => (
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
                      {designations.map((des) => (
                        <SelectItem key={des.id} value={String(des.id)}>
                          {des.name} ({des.grade})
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
                      {potentialManagers.map((emp) => (
                        <SelectItem key={emp.id} value={String(emp.id)}>
                          {emp.fullName} — {emp.designationName}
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
          <Button type="submit" disabled={isSubmitting}>
            {isSubmitting ? (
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
