import { useState } from 'react'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { Badge } from '@/components/ui/badge'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
  DialogTrigger,
} from '@/components/ui/dialog'
import {
  Shield,
  Plus,
  Loader2,
  CheckCircle2,
  XCircle,
  ChevronDown,
  ChevronUp,
} from 'lucide-react'
import { motion } from 'motion/react'
import {
  useRoles,
  usePermissions,
  useCreateRole,
  useUpdateRole,
} from '@/hooks/useRoles'

// ============================================
// Built-in role descriptions
// ============================================
const ROLE_DESCRIPTIONS: Record<string, string> = {
  SUPER_ADMIN: 'Full system access. Manages users, roles, system settings.',
  ADMIN: 'Manages employees, departments, leaves, reports.',
  HR: 'Manages employee lifecycle, leave approvals, compliance.',
  MANAGER: 'Manages team attendance, leave approvals, performance.',
  EMPLOYEE: 'Basic access. Own attendance, leave, and profile.',
}

// ============================================
// Permission group helpers
// ============================================
function groupPermissions(permissions: { name: string }[]) {
  const groups: Record<string, string[]> = {}
  for (const p of permissions) {
    const [resource] = p.name.split('.')
    if (!groups[resource]) groups[resource] = []
    groups[resource].push(p.name)
  }
  return Object.entries(groups).sort(([a], [b]) => a.localeCompare(b))
}

// ============================================
// Component
// ============================================
export function RolePermissionsPage() {
  const { data: roles = [], isLoading: rolesLoading } = useRoles()
  const { data: allPermissions = [], isLoading: permsLoading } = usePermissions()
  const createRole = useCreateRole()
  const updateRole = useUpdateRole()

  const [expandedRole, setExpandedRole] = useState<string | null>(null)
  const [showCreateDialog, setShowCreateDialog] = useState(false)
  const [newRoleName, setNewRoleName] = useState('')
  const [newRoleDesc, setNewRoleDesc] = useState('')
  const [selectedPerms, setSelectedPerms] = useState<Set<string>>(new Set())
  const [formError, setFormError] = useState<string | null>(null)

  const isLoading = rolesLoading || permsLoading

  const togglePerm = (perm: string) => {
    setSelectedPerms((prev) => {
      const next = new Set(prev)
      if (next.has(perm)) next.delete(perm)
      else next.add(perm)
      return next
    })
  }

  const handleCreateRole = async () => {
    setFormError(null)
    if (!newRoleName.trim()) {
      setFormError('Role name is required.')
      return
    }
    if (roles.some((r) => r.name === newRoleName.toUpperCase())) {
      setFormError('A role with this name already exists.')
      return
    }

    try {
      await createRole.mutateAsync({
        name: newRoleName.toUpperCase().replace(/\s+/g, '_'),
        description: newRoleDesc,
        permissionNames: Array.from(selectedPerms),
      })
      setShowCreateDialog(false)
      setNewRoleName('')
      setNewRoleDesc('')
      setSelectedPerms(new Set())
    } catch (err: any) {
      setFormError(err?.message || 'Failed to create role.')
    }
  }

  const handleToggleActive = async (roleName: string, currentActive: boolean) => {
    await updateRole.mutateAsync({ name: roleName, data: { active: !currentActive } })
  }

  const permGroups = groupPermissions(allPermissions)

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-3xl font-bold tracking-tight">Roles & Permissions</h1>
          <p className="text-muted-foreground">Manage roles and their access permissions</p>
        </div>
        <Dialog open={showCreateDialog} onOpenChange={setShowCreateDialog}>
          <DialogTrigger asChild>
            <Button>
              <Plus className="mr-2 h-4 w-4" />
              New Role
            </Button>
          </DialogTrigger>
          <DialogContent className="max-w-lg">
            <DialogHeader>
              <DialogTitle>Create Custom Role</DialogTitle>
              <DialogDescription>
                Define a new role and assign permissions. Built-in roles (ADMIN, HR, etc.) cannot be deleted.
              </DialogDescription>
            </DialogHeader>
            <div className="space-y-4 py-2">
              <div className="space-y-2">
                <Label htmlFor="roleName">Role Name</Label>
                <Input
                  id="roleName"
                  value={newRoleName}
                  onChange={(e) => setNewRoleName(e.target.value)}
                  placeholder="e.g. RECRUITER"
                />
              </div>
              <div className="space-y-2">
                <Label htmlFor="roleDesc">Description</Label>
                <Input
                  id="roleDesc"
                  value={newRoleDesc}
                  onChange={(e) => setNewRoleDesc(e.target.value)}
                  placeholder="Brief description of this role's access"
                />
              </div>
              <div className="space-y-2">
                <Label>Permissions</Label>
                <div className="max-h-56 overflow-y-auto border rounded-md p-3 space-y-3">
                  {permGroups.map(([resource, perms]) => (
                    <div key={resource}>
                      <p className="text-xs font-medium text-muted-foreground uppercase mb-1">
                        {resource}
                      </p>
                      <div className="flex flex-wrap gap-1.5">
                        {perms.map((perm) => (
                          <button
                            key={perm}
                            type="button"
                            onClick={() => togglePerm(perm)}
                            className={`text-xs px-2 py-0.5 rounded border transition-colors ${
                              selectedPerms.has(perm)
                                ? 'bg-amber-500/15 text-amber-700 border-amber-500/30'
                                : 'text-muted-foreground border-border hover:bg-muted'
                            }`}
                          >
                            {perm.split('.')[1]}
                          </button>
                        ))}
                      </div>
                    </div>
                  ))}
                  {permGroups.length === 0 && !isLoading && (
                    <p className="text-sm text-muted-foreground">No permissions found.</p>
                  )}
                </div>
              </div>
              {formError && (
                <p className="text-sm text-destructive">{formError}</p>
              )}
            </div>
            <DialogFooter>
              <Button variant="outline" onClick={() => setShowCreateDialog(false)}>Cancel</Button>
              <Button onClick={handleCreateRole} disabled={createRole.isPending}>
                {createRole.isPending ? <Loader2 className="mr-2 h-4 w-4 animate-spin" /> : null}
                Create Role
              </Button>
            </DialogFooter>
          </DialogContent>
        </Dialog>
      </div>

      {/* Built-in roles info */}
      <Card>
        <CardHeader>
          <CardTitle className="text-lg">Built-in Roles</CardTitle>
          <CardDescription>System roles that cannot be deleted</CardDescription>
        </CardHeader>
        <CardContent>
          {isLoading ? (
            <div className="flex justify-center py-8"><Loader2 className="h-6 w-6 animate-spin text-muted-foreground" /></div>
          ) : (
            <div className="space-y-2">
              {roles.map((role) => {
                const isExpanded = expandedRole === role.name
                const permCount = role.permissions?.length ?? 0
                const permGroups = groupPermissions(role.permissions ?? [])

                return (
                  <motion.div
                    key={role.id}
                    layout
                    initial={{ opacity: 0 }}
                    animate={{ opacity: 1 }}
                    className="border rounded-md overflow-hidden"
                  >
                    <button
                      type="button"
                      className="w-full flex items-center justify-between px-4 py-3 text-left hover:bg-muted/50 transition-colors"
                      onClick={() => setExpandedRole(isExpanded ? null : role.name)}
                    >
                      <div className="flex items-center gap-3">
                        <Shield className={`h-4 w-4 ${role.isActive ? 'text-amber-500' : 'text-muted-foreground'}`} />
                        <div>
                          <p className="font-medium text-sm">{role.name}</p>
                          <p className="text-xs text-muted-foreground">
                            {role.description || ROLE_DESCRIPTIONS[role.name] || '—'}
                          </p>
                        </div>
                      </div>
                      <div className="flex items-center gap-3">
                        <Badge variant={role.isActive ? 'default' : 'secondary'} className="text-xs">
                          {permCount} permissions
                        </Badge>
                        {!['SUPER_ADMIN', 'ADMIN', 'HR', 'MANAGER', 'EMPLOYEE'].includes(role.name) && (
                          <Button
                            variant="ghost"
                            size="sm"
                            onClick={(e) => { e.stopPropagation(); handleToggleActive(role.name, role.isActive) }}
                          >
                            {role.isActive ? <XCircle className="h-4 w-4 text-destructive" /> : <CheckCircle2 className="h-4 w-4 text-green-500" />}
                          </Button>
                        )}
                        {isExpanded ? <ChevronUp className="h-4 w-4" /> : <ChevronDown className="h-4 w-4" />}
                      </div>
                    </button>

                    {isExpanded && (
                      <motion.div
                        initial={{ height: 0, opacity: 0 }}
                        animate={{ height: 'auto', opacity: 1 }}
                        exit={{ height: 0, opacity: 0 }}
                        className="border-t"
                      >
                        <div className="p-4 space-y-3 bg-muted/30">
                          {permGroups.map(([resource, perms]) => (
                            <div key={resource}>
                              <p className="text-xs font-medium text-muted-foreground uppercase mb-1.5">
                                {resource}
                              </p>
                              <div className="flex flex-wrap gap-1.5">
                                {perms.map((perm) => (
                                  <Badge key={perm} variant="secondary" className="text-xs font-mono">
                                    {perm.split('.')[1]}
                                  </Badge>
                                ))}
                              </div>
                            </div>
                          ))}
                          {permGroups.length === 0 && (
                            <p className="text-sm text-muted-foreground">No permissions assigned.</p>
                          )}
                        </div>
                      </motion.div>
                    )}
                  </motion.div>
                )
              })}
              {roles.length === 0 && !isLoading && (
                <p className="text-center py-6 text-muted-foreground">No roles found.</p>
              )}
            </div>
          )}
        </CardContent>
      </Card>

      {/* All permissions reference */}
      <Card>
        <CardHeader>
          <CardTitle className="text-lg">All Permissions</CardTitle>
          <CardDescription>Complete list of available permissions in the system</CardDescription>
        </CardHeader>
        <CardContent>
          {isLoading ? (
            <div className="flex justify-center py-8"><Loader2 className="h-6 w-6 animate-spin text-muted-foreground" /></div>
          ) : permGroups.length === 0 ? (
            <p className="text-center py-6 text-muted-foreground">No permissions configured.</p>
          ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Resource</TableHead>
                  <TableHead>Action</TableHead>
                  <TableHead>Full Name</TableHead>
                  <TableHead>Description</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {allPermissions.map((perm) => (
                  <TableRow key={perm.id}>
                    <TableCell className="font-medium">{perm.resourceName || perm.name.split('.')[0]}</TableCell>
                    <TableCell>
                      <Badge variant="outline" className="text-xs font-mono">
                        {perm.action || perm.name.split('.')[1]}
                      </Badge>
                    </TableCell>
                    <TableCell className="font-mono text-xs text-muted-foreground">{perm.name}</TableCell>
                    <TableCell className="text-sm text-muted-foreground">{perm.description || '—'}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          )}
        </CardContent>
      </Card>
    </div>
  )
}
