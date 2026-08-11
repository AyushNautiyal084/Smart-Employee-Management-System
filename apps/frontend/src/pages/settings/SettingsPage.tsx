import { useState } from 'react'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Save, Bell, Shield, User as UserIcon, CheckCircle } from 'lucide-react'
import { useAuthStore } from '@/stores/authStore'
import { motion } from 'motion/react'
import { useNavigate } from 'react-router-dom'
import { apiClient } from '@/services/api'

type Tab = 'profile' | 'security' | 'notifications'

export function SettingsPage() {
  const { user, logout } = useAuthStore()
  const navigate = useNavigate()
  const [activeTab, setActiveTab] = useState<Tab>('profile')
  const [saved, setSaved] = useState(false)
  const [isSaving, setIsSaving] = useState(false)
  const [securityError, setSecurityError] = useState<string | null>(null)
  const [securitySuccess, setSecuritySuccess] = useState(false)

  // Profile form state
  const [firstName, setFirstName] = useState(user?.firstName || 'System')
  const [lastName, setLastName] = useState(user?.lastName || 'Admin')
  const [email, setEmail] = useState(user?.email || 'admin@thdc.co.in')
  const [phone, setPhone] = useState('+91 70000 10001')

  // Security form state
  const [currentPassword, setCurrentPassword] = useState('')
  const [newPassword, setNewPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')

  // Notification preferences
  const [emailNotifications, setEmailNotifications] = useState(true)
  const [pushNotifications, setPushNotifications] = useState(true)
  const [smsNotifications, setSmsNotifications] = useState(false)

  const handleSave = async () => {
    if (activeTab === 'security') {
      if (!currentPassword || newPassword.length < 8 || newPassword !== confirmPassword) {
        setSecurityError('Please fill in all fields correctly. New password must be at least 8 characters and passwords must match.')
        return
      }

      setSecurityError(null)
      setSecuritySuccess(false)
      setIsSaving(true)

      try {
        await apiClient.changePassword(currentPassword, newPassword)
        setSecuritySuccess(true)
        setCurrentPassword('')
        setNewPassword('')
        setConfirmPassword('')
        // Sessions are invalidated server-side on password change; force re-login
        setTimeout(() => {
          logout()
          navigate('/login')
        }, 1500)
      } catch (err: any) {
        setSecurityError(err?.message || 'Failed to change password. Please try again.')
      } finally {
        setIsSaving(false)
      }
    } else {
      setSaved(true)
      setTimeout(() => setSaved(false), 3000)
    }
  }

  const tabs: { id: Tab; label: string; icon: React.ElementType }[] = [
    { id: 'profile', label: 'Profile', icon: UserIcon },
    { id: 'security', label: 'Security', icon: Shield },
    { id: 'notifications', label: 'Notifications', icon: Bell },
  ]

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-3xl font-bold tracking-tight">Settings</h1>
        <p className="text-muted-foreground">Manage your account settings and preferences</p>
      </div>

      {saved && (
        <motion.div initial={{ opacity: 0, y: -10 }} animate={{ opacity: 1, y: 0 }} className="p-4 rounded-lg bg-green-500/10 text-green-600 flex items-center gap-2">
          <CheckCircle className="h-5 w-5" />
          Settings saved successfully!
        </motion.div>
      )}

      <div className="grid gap-6 md:grid-cols-[200px_1fr]">
        <nav className="space-y-1">
          {tabs.map((tab) => (
            <Button key={tab.id} variant={activeTab === tab.id ? 'secondary' : 'ghost'} className="w-full justify-start" onClick={() => { setSecurityError(null); setSecuritySuccess(false); setActiveTab(tab.id); }}>
              <tab.icon className="mr-2 h-4 w-4" />
              {tab.label}
            </Button>
          ))}
        </nav>

        <Card>
          <CardHeader>
            <CardTitle>{tabs.find(t => t.id === activeTab)?.label} Settings</CardTitle>
            <CardDescription>Update your {activeTab} information</CardDescription>
          </CardHeader>
          <CardContent className="space-y-6">
            {activeTab === 'profile' && (
              <>
                <div className="grid gap-4 md:grid-cols-2">
                  <div className="space-y-2">
                    <Label htmlFor="firstName">First Name</Label>
                    <Input id="firstName" value={firstName} onChange={(e) => setFirstName(e.target.value)} />
                  </div>
                  <div className="space-y-2">
                    <Label htmlFor="lastName">Last Name</Label>
                    <Input id="lastName" value={lastName} onChange={(e) => setLastName(e.target.value)} />
                  </div>
                </div>
                <div className="grid gap-4 md:grid-cols-2">
                  <div className="space-y-2">
                    <Label htmlFor="email">Email</Label>
                    <Input id="email" type="email" value={email} onChange={(e) => setEmail(e.target.value)} />
                  </div>
                  <div className="space-y-2">
                    <Label htmlFor="phone">Phone</Label>
                    <Input id="phone" value={phone} onChange={(e) => setPhone(e.target.value)} />
                  </div>
                </div>
              </>
            )}

            {activeTab === 'security' && (
              <>
                <div className="space-y-2">
                  <Label htmlFor="currentPassword">Current Password</Label>
                  <Input id="currentPassword" type="password" value={currentPassword} onChange={(e) => setCurrentPassword(e.target.value)} />
                </div>
                <div className="grid gap-4 md:grid-cols-2">
                  <div className="space-y-2">
                    <Label htmlFor="newPassword">New Password</Label>
                    <Input id="newPassword" type="password" value={newPassword} onChange={(e) => setNewPassword(e.target.value)} />
                  </div>
                  <div className="space-y-2">
                    <Label htmlFor="confirmPassword">Confirm Password</Label>
                    <Input id="confirmPassword" type="password" value={confirmPassword} onChange={(e) => setConfirmPassword(e.target.value)} />
                  </div>
                </div>
                {currentPassword === '' && newPassword.length > 0 && (
                  <p className="text-sm text-destructive">Current password is required</p>
                )}
                {newPassword && newPassword.length < 8 && (
                  <p className="text-sm text-destructive">Password must be at least 8 characters</p>
                )}
                {newPassword && newPassword !== confirmPassword && (
                  <p className="text-sm text-destructive">Passwords do not match</p>
                )}
                {securityError && (
                  <div className="p-3 rounded-md bg-destructive/10 text-destructive text-sm">
                    {securityError}
                  </div>
                )}
                {securitySuccess && (
                  <div className="p-3 rounded-md bg-green-500/10 text-green-600 text-sm">
                    Password changed successfully! Logging out...
                  </div>
                )}
              </>
            )}

            {activeTab === 'notifications' && (
              <div className="space-y-4">
                {[
                  { label: 'Email Notifications', desc: 'Receive email for important updates', checked: emailNotifications, onChange: setEmailNotifications },
                  { label: 'Push Notifications', desc: 'Receive push notifications in browser', checked: pushNotifications, onChange: setPushNotifications },
                  { label: 'SMS Notifications', desc: 'Receive SMS for critical alerts', checked: smsNotifications, onChange: setSmsNotifications },
                ].map((item) => (
                  <div key={item.label} className="flex items-center justify-between p-3 rounded-lg border">
                    <div>
                      <p className="font-medium">{item.label}</p>
                      <p className="text-sm text-muted-foreground">{item.desc}</p>
                    </div>
                    <input type="checkbox" className="h-5 w-5" checked={item.checked} onChange={(e) => item.onChange(e.target.checked)} />
                  </div>
                ))}
              </div>
            )}

            <div className="flex justify-end pt-4 border-t">
              <Button onClick={handleSave} disabled={isSaving}>
                <Save className="mr-2 h-4 w-4" />
                {isSaving ? 'Saving...' : 'Save Changes'}
              </Button>
            </div>
          </CardContent>
        </Card>
      </div>
    </div>
  )
}
