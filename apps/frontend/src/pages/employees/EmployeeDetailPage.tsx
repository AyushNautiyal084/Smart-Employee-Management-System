import { useEffect } from 'react'
import { useParams, useNavigate, Link } from 'react-router-dom'
import { ArrowLeft, Edit, Mail, Phone, MapPin, Calendar, Building2 } from 'lucide-react'
import { useAppStore } from '@/stores/employeeStore'
import { Button } from '@/components/ui/button'
import { Badge } from '@/components/ui/badge'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Avatar, AvatarFallback } from '@/components/ui/avatar'
import { PageLoader } from '@/components/common/LoadingSpinner'
import { motion } from 'motion/react'

export function EmployeeDetailPage() {
  const { id } = useParams<{ id: string }>()
  const navigate = useNavigate()
  const { employees, getDepartmentName, getDesignationName } = useAppStore()

  const employee = employees.find(e => e.id === parseInt(id || '0'))

  if (!employee) {
    return (
      <div className="flex flex-col items-center justify-center min-h-[400px] gap-4">
        <p className="text-muted-foreground">Employee not found</p>
        <Button asChild variant="outline"><Link to="/employees">Back to List</Link></Button>
      </div>
    )
  }

  const getStatusBadge = (status: string) => {
    const variants: Record<string, 'default' | 'secondary' | 'destructive' | 'success' | 'warning'> = {
      ACTIVE: 'success', INACTIVE: 'secondary', ON_LEAVE: 'warning',
      SUSPENDED: 'destructive', TERMINATED: 'destructive', RESIGNED: 'destructive',
    }
    return variants[status] || 'default'
  }

  return (
    <div className="space-y-6">
      <div className="flex items-center gap-4">
        <Button variant="ghost" size="icon" onClick={() => navigate(-1)}>
          <ArrowLeft className="h-5 w-5" />
        </Button>
        <div className="flex-1">
          <h1 className="text-3xl font-bold tracking-tight">Employee Details</h1>
          <p className="text-muted-foreground">View and manage employee information</p>
        </div>
        <Button asChild>
          <Link to={`/employees/${employee.id}/edit`}>
            <Edit className="mr-2 h-4 w-4" />
            Edit Employee
          </Link>
        </Button>
      </div>

      <div className="grid gap-6 md:grid-cols-2 lg:grid-cols-3">
        {/* Profile */}
        <motion.div initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }} className="lg:col-span-2">
          <Card>
            <CardHeader>
              <div className="flex items-center gap-4">
                <Avatar className="h-20 w-20">
                  <AvatarFallback className="text-2xl bg-primary text-primary-foreground">
                    {employee.firstName[0]}{employee.lastName[0]}
                  </AvatarFallback>
                </Avatar>
                <div>
                  <CardTitle className="text-2xl">{employee.fullName}</CardTitle>
                  <p className="text-muted-foreground">{employee.employeeCode}</p>
                  <Badge variant={getStatusBadge(employee.status)} className="mt-2">{employee.status}</Badge>
                </div>
              </div>
            </CardHeader>
            <CardContent>
              <div className="grid gap-4 md:grid-cols-2">
                <div className="flex items-center gap-2"><Mail className="h-4 w-4 text-muted-foreground" /><span className="text-sm">{employee.email}</span></div>
                <div className="flex items-center gap-2"><Phone className="h-4 w-4 text-muted-foreground" /><span className="text-sm">{employee.phone}</span></div>
                <div className="flex items-center gap-2"><MapPin className="h-4 w-4 text-muted-foreground" /><span className="text-sm">{employee.address}, {employee.city}, {employee.state}</span></div>
                <div className="flex items-center gap-2"><Calendar className="h-4 w-4 text-muted-foreground" /><span className="text-sm">Joined {new Date(employee.dateOfJoining).toLocaleDateString()}</span></div>
                <div className="flex items-center gap-2"><Building2 className="h-4 w-4 text-muted-foreground" /><span className="text-sm">{employee.departmentName}</span></div>
              </div>
            </CardContent>
          </Card>
        </motion.div>

        {/* Employment Details */}
        <motion.div initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }} transition={{ delay: 0.1 }}>
          <Card>
            <CardHeader><CardTitle>Employment Details</CardTitle></CardHeader>
            <CardContent className="space-y-4">
              <div><p className="text-sm text-muted-foreground">Designation</p><p className="font-medium">{employee.designationName}</p></div>
              <div><p className="text-sm text-muted-foreground">Employment Type</p><p className="font-medium">{employee.employmentType}</p></div>
              <div><p className="text-sm text-muted-foreground">Reporting Manager</p><p className="font-medium">{employee.reportingManagerName || 'N/A'}</p></div>
              <div><p className="text-sm text-muted-foreground">Date of Joining</p><p className="font-medium">{new Date(employee.dateOfJoining).toLocaleDateString()}</p></div>
              <div><p className="text-sm text-muted-foreground">Salary</p><p className="font-medium">₹{employee.basicSalary.toLocaleString()}</p></div>
            </CardContent>
          </Card>
        </motion.div>

        {/* Personal */}
        <motion.div initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }} transition={{ delay: 0.2 }} className="lg:col-span-2">
          <Card>
            <CardHeader><CardTitle>Personal Information</CardTitle></CardHeader>
            <CardContent>
              <div className="grid gap-4 md:grid-cols-2">
                <div><p className="text-sm text-muted-foreground">Date of Birth</p><p className="font-medium">{employee.dateOfBirth ? new Date(employee.dateOfBirth).toLocaleDateString() : 'N/A'}</p></div>
                <div><p className="text-sm text-muted-foreground">Gender</p><p className="font-medium">{employee.gender}</p></div>
              </div>
            </CardContent>
          </Card>
        </motion.div>

        {/* Address */}
        <motion.div initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }} transition={{ delay: 0.3 }}>
          <Card>
            <CardHeader><CardTitle>Address</CardTitle></CardHeader>
            <CardContent className="space-y-2">
              <p className="font-medium">{employee.address}</p>
              <p className="text-sm text-muted-foreground">{employee.city}, {employee.state} {employee.pincode}</p>
            </CardContent>
          </Card>
        </motion.div>
      </div>
    </div>
  )
}
