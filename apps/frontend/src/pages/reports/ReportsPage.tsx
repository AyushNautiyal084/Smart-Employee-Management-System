import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { BarChart, Bar, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer, PieChart, Pie, Cell, Legend, LineChart, Line } from 'recharts'
import { Download, Filter } from 'lucide-react'
import { motion } from 'motion/react'

const attendanceData = [
  { month: 'Jan', present: 95, absent: 5 },
  { month: 'Feb', present: 92, absent: 8 },
  { month: 'Mar', present: 98, absent: 2 },
  { month: 'Apr', present: 94, absent: 6 },
  { month: 'May', present: 96, absent: 4 },
  { month: 'Jun', present: 89, absent: 11 },
  { month: 'Jul', present: 93, absent: 7 },
]

const departmentData = [
  { name: 'Engineering', value: 35, color: '#3b82f6' },
  { name: 'HR', value: 10, color: '#10b981' },
  { name: 'Finance', value: 15, color: '#f59e0b' },
  { name: 'Operations', value: 25, color: '#8b5cf6' },
  { name: 'Marketing', value: 15, color: '#ec4899' },
]

const leaveData = [
  { month: 'Jan', casual: 12, sick: 5, privilege: 3 },
  { month: 'Feb', casual: 8, sick: 7, privilege: 2 },
  { month: 'Mar', casual: 15, sick: 4, privilege: 5 },
  { month: 'Apr', casual: 10, sick: 6, privilege: 4 },
  { month: 'May', casual: 18, sick: 3, privilege: 6 },
  { month: 'Jun', casual: 14, sick: 8, privilege: 3 },
  { month: 'Jul', casual: 11, sick: 5, privilege: 4 },
]

export function ReportsPage() {
  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-3xl font-bold tracking-tight">Reports</h1>
          <p className="text-muted-foreground">
            Analytics and insights for your organization
          </p>
        </div>
        <div className="flex items-center gap-2">
          <Button variant="outline">
            <Filter className="mr-2 h-4 w-4" />
            Filter
          </Button>
          <Button>
            <Download className="mr-2 h-4 w-4" />
            Export
          </Button>
        </div>
      </div>

      <div className="grid gap-6 md:grid-cols-2">
        {/* Attendance Trend */}
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.5 }}
        >
          <Card>
            <CardHeader>
              <CardTitle>Attendance Trend</CardTitle>
              <CardDescription>Monthly attendance overview</CardDescription>
            </CardHeader>
            <CardContent>
              <div className="h-[300px]">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={attendanceData}>
                    <CartesianGrid strokeDasharray="3 3" />
                    <XAxis dataKey="month" />
                    <YAxis />
                    <Tooltip />
                    <Legend />
                    <Bar dataKey="present" fill="#10b981" name="Present %" />
                    <Bar dataKey="absent" fill="#ef4444" name="Absent %" />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </CardContent>
          </Card>
        </motion.div>

        {/* Department Distribution */}
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.5, delay: 0.1 }}
        >
          <Card>
            <CardHeader>
              <CardTitle>Department Distribution</CardTitle>
              <CardDescription>Employee distribution by department</CardDescription>
            </CardHeader>
            <CardContent>
              <div className="h-[300px]">
                <ResponsiveContainer width="100%" height="100%">
                  <PieChart>
                    <Pie
                      data={departmentData}
                      cx="50%"
                      cy="50%"
                      labelLine={false}
                      label={({ name, percent }) => `${name} ${(percent * 100).toFixed(0)}%`}
                      outerRadius={80}
                      fill="#8884d8"
                      dataKey="value"
                    >
                      {departmentData.map((entry, index) => (
                        <Cell key={`cell-${index}`} fill={entry.color} />
                      ))}
                    </Pie>
                    <Tooltip />
                    <Legend />
                  </PieChart>
                </ResponsiveContainer>
              </div>
            </CardContent>
          </Card>
        </motion.div>

        {/* Leave Analysis */}
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.5, delay: 0.2 }}
          className="md:col-span-2"
        >
          <Card>
            <CardHeader>
              <CardTitle>Leave Analysis</CardTitle>
              <CardDescription>Monthly leave usage by type</CardDescription>
            </CardHeader>
            <CardContent>
              <div className="h-[300px]">
                <ResponsiveContainer width="100%" height="100%">
                  <LineChart data={leaveData}>
                    <CartesianGrid strokeDasharray="3 3" />
                    <XAxis dataKey="month" />
                    <YAxis />
                    <Tooltip />
                    <Legend />
                    <Line type="monotone" dataKey="casual" stroke="#3b82f6" name="Casual Leave" />
                    <Line type="monotone" dataKey="sick" stroke="#10b981" name="Sick Leave" />
                    <Line type="monotone" dataKey="privilege" stroke="#f59e0b" name="Privilege Leave" />
                  </LineChart>
                </ResponsiveContainer>
              </div>
            </CardContent>
          </Card>
        </motion.div>
      </div>
    </div>
  )
}
