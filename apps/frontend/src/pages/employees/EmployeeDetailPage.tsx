import { useRef, useState } from 'react'
import { useParams, useNavigate, Link } from 'react-router-dom'
import {
  ArrowLeft, Edit, Mail, Phone, MapPin, Calendar, Building2,
  FileText, Upload, Download, Trash2, Loader2, UserRound, ScanFace,
  ShieldCheck, ShieldAlert,
} from 'lucide-react'
import { useEmployee, useUpdateEmployeeStatus } from '@/hooks/useEmployees'
import { useDocuments, useUploadDocument, useDeleteDocument, downloadDocument } from '@/hooks/useDocuments'
import { useFaceStatus, useDeleteFace, useMatchFace } from '@/hooks/useFaceRecognition'
import { FaceEnrollDialog } from '@/components/face/FaceEnrollDialog'
import { Button } from '@/components/ui/button'
import { Badge } from '@/components/ui/badge'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Avatar, AvatarFallback } from '@/components/ui/avatar'
import { PageLoader } from '@/components/common/LoadingSpinner'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import { motion } from 'motion/react'
import type { EmployeeStatus, FaceStatusResponse, FaceVerifyResponse } from '@/types'

const ALL_STATUSES: EmployeeStatus[] = ['ACTIVE', 'INACTIVE', 'ON_LEAVE', 'SUSPENDED', 'TERMINATED', 'RESIGNED']

const statusVariants: Record<string, 'default' | 'secondary' | 'destructive' | 'success' | 'warning'> = {
  ACTIVE: 'success',
  INACTIVE: 'secondary',
  ON_LEAVE: 'warning',
  SUSPENDED: 'destructive',
  TERMINATED: 'destructive',
  RESIGNED: 'destructive',
}

function formatBytes(bytes: number): string {
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`
}

export function EmployeeDetailPage() {
  const { id } = useParams<{ id: string }>()
  const navigate = useNavigate()
  const employeeId = id ? parseInt(id) : undefined

  const { data: employee, isLoading } = useEmployee(employeeId)
  const { data: documents, isLoading: documentsLoading } = useDocuments(employeeId)
  const uploadMutation = useUploadDocument()
  const deleteMutation = useDeleteDocument()
  const statusMutation = useUpdateEmployeeStatus()

  const { data: faceStatus, isLoading: faceStatusLoading } = useFaceStatus(employeeId)
  const deleteFaceMutation = useDeleteFace()
  const matchMutation = useMatchFace()

  const fileInputRef = useRef<HTMLInputElement>(null)
  const matchInputRef = useRef<HTMLInputElement>(null)
  const [uploadError, setUploadError] = useState<string | null>(null)
  const [activeTab, setActiveTab] = useState('overview')
  const [faceDialogOpen, setFaceDialogOpen] = useState(false)
  const [faceError, setFaceError] = useState<string | null>(null)
  const [matchResult, setMatchResult] = useState<FaceVerifyResponse | null>(null)

  if (isLoading) {
    return <PageLoader message="Loading employee..." />
  }

  if (!employee) {
    return (
      <div className="flex flex-col items-center justify-center min-h-[400px] gap-4">
        <p className="text-muted-foreground">Employee not found</p>
        <Button asChild variant="outline"><Link to="/employees">Back to List</Link></Button>
      </div>
    )
  }

  const handleStatusChange = (value: string) => {
    if (!employeeId || value === employee.status) return
    const newStatus = value as EmployeeStatus
    if (
      (employee.status === 'ACTIVE' && newStatus === 'INACTIVE') ||
      (employee.status !== 'ACTIVE' && newStatus === 'ACTIVE')
    ) {
      // non-destructive transitions happen immediately
    } else if (!window.confirm(`Change status to ${newStatus.replace('_', ' ')}?`)) {
      return
    }
    statusMutation.mutate(
      { id: employeeId, request: { status: newStatus } },
      { onError: (err: any) => window.alert(err.message || 'Failed to update status') }
    )
  }

  const handleUpload = (file: File | undefined) => {
    if (!file || !employeeId) return
    setUploadError(null)
    const type = file.type.includes('image')
      ? 'ID_PROOF'
      : file.type.includes('pdf')
        ? 'RESUME'
        : 'OTHER'
    uploadMutation.mutate(
      { employeeId, file, documentType: type, documentName: file.name },
      {
        onSuccess: () => { if (fileInputRef.current) fileInputRef.current.value = '' },
        onError: (err: any) => {
          setUploadError(err.message || 'Upload failed')
          if (fileInputRef.current) fileInputRef.current.value = ''
        },
      }
    )
  }

  const handleDownload = async (documentId: number) => {
    if (!employeeId) return
    try {
      const blob = await downloadDocument(employeeId, documentId)
      const doc = documents?.find((d) => d.id === documentId)
      const url = URL.createObjectURL(blob)
      const a = document.createElement('a')
      a.href = url
      a.download = doc?.originalFilename ?? `document-${documentId}`
      document.body.appendChild(a)
      a.click()
      a.remove()
      URL.revokeObjectURL(url)
    } catch (err: any) {
      window.alert(err.message || 'Download failed')
    }
  }

  const handleDeleteDoc = (documentId: number, name: string) => {
    if (!employeeId) return
    if (window.confirm(`Delete "${name}"? This cannot be undone.`)) {
      deleteMutation.mutate({ employeeId, documentId })
    }
  }

  const handleEnrolled = (_status: FaceStatusResponse) => {
    setFaceDialogOpen(false)
    setFaceError(null)
  }

  const handleDeleteFace = () => {
    if (!employeeId) return
    if (window.confirm('Remove this face registration? The biometric template will be deleted from the AI service and cannot be restored.')) {
      setFaceError(null)
      setMatchResult(null)
      deleteFaceMutation.mutate(employeeId, {
        onError: (err: any) => setFaceError(err.message || 'Failed to remove face registration'),
      })
    }
  }

  const handleMatch = (file: File | undefined) => {
    if (!file || !employeeId) return
    setFaceError(null)
    matchMutation.mutate(
      { file },
      {
        onSuccess: (result) => setMatchResult(result.data as FaceVerifyResponse),
        onError: (err: any) => setFaceError(err.message || 'Face match failed'),
      }
    )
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

      {/* Profile header */}
      <motion.div initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }}>
        <Card>
          <CardContent className="flex flex-col sm:flex-row items-start sm:items-center gap-4 pt-6">
            <Avatar className="h-20 w-20">
              <AvatarFallback className="text-2xl bg-primary text-primary-foreground">
                {employee.firstName[0]}{employee.lastName[0]}
              </AvatarFallback>
            </Avatar>
            <div className="flex-1">
              <h2 className="text-2xl font-bold">{employee.fullName}</h2>
              <p className="text-muted-foreground font-mono text-sm">{employee.employeeCode}</p>
              <div className="flex items-center gap-3 mt-2">
                <Badge variant={statusVariants[employee.status] || 'default'}>{employee.status}</Badge>
                <span className="text-sm text-muted-foreground">
                  {employee.departmentName} • {employee.designationName}
                </span>
              </div>
            </div>
            <div className="flex items-center gap-2">
              <span className="text-sm text-muted-foreground">Status:</span>
              <Select value={employee.status} onValueChange={handleStatusChange}>
                <SelectTrigger className="w-[160px]" disabled={statusMutation.isPending}>
                  <SelectValue />
                </SelectTrigger>
                <SelectContent>
                  {ALL_STATUSES.map((s) => (
                    <SelectItem key={s} value={s}>{s.replace('_', ' ')}</SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
          </CardContent>
        </Card>
      </motion.div>

      <Tabs value={activeTab} onValueChange={setActiveTab}>
        <TabsList>
          <TabsTrigger value="overview">Overview</TabsTrigger>
          <TabsTrigger value="documents">
            Documents
            {documents && documents.length > 0 ? ` (${documents.length})` : ''}
          </TabsTrigger>
          <TabsTrigger value="face">
            <ScanFace className="mr-2 h-4 w-4" />
            Face Recognition
          </TabsTrigger>
        </TabsList>

        <TabsContent value="overview">
          <div className="grid gap-6 md:grid-cols-2 lg:grid-cols-3">
            {/* Contact */}
            <Card className="lg:col-span-2">
              <CardHeader><CardTitle>Contact Information</CardTitle></CardHeader>
              <CardContent>
                <div className="grid gap-4 md:grid-cols-2">
                  <div className="flex items-center gap-2"><Mail className="h-4 w-4 text-muted-foreground" /><span className="text-sm">{employee.email}</span></div>
                  <div className="flex items-center gap-2"><Phone className="h-4 w-4 text-muted-foreground" /><span className="text-sm">{employee.phone || 'N/A'}</span></div>
                  <div className="flex items-center gap-2"><MapPin className="h-4 w-4 text-muted-foreground" /><span className="text-sm">{[employee.address, employee.city, employee.state].filter(Boolean).join(', ') || 'N/A'}</span></div>
                  <div className="flex items-center gap-2"><Calendar className="h-4 w-4 text-muted-foreground" /><span className="text-sm">Joined {new Date(employee.dateOfJoining).toLocaleDateString()}</span></div>
                  <div className="flex items-center gap-2"><Building2 className="h-4 w-4 text-muted-foreground" /><span className="text-sm">{employee.departmentName}</span></div>
                  <div className="flex items-center gap-2">
                    <UserRound className="h-4 w-4 text-muted-foreground" />
                    {employee.reportingManagerId ? (
                      <Link to={`/employees/${employee.reportingManagerId}`} className="text-sm text-primary hover:underline">
                        {employee.reportingManagerName || `Manager #${employee.reportingManagerId}`}
                      </Link>
                    ) : (
                      <span className="text-sm">No reporting manager</span>
                    )}
                  </div>
                </div>
              </CardContent>
            </Card>

            {/* Employment */}
            <Card>
              <CardHeader><CardTitle>Employment</CardTitle></CardHeader>
              <CardContent className="space-y-3">
                <div><p className="text-sm text-muted-foreground">Designation</p><p className="font-medium">{employee.designationName || 'N/A'}</p></div>
                <div><p className="text-sm text-muted-foreground">Employment Type</p><p className="font-medium">{employee.employmentType || 'N/A'}</p></div>
                <div><p className="text-sm text-muted-foreground">Basic Salary</p><p className="font-medium">{employee.basicSalary ? `₹${employee.basicSalary.toLocaleString()}` : 'N/A'}</p></div>
                <div><p className="text-sm text-muted-foreground">Date of Joining</p><p className="font-medium">{new Date(employee.dateOfJoining).toLocaleDateString()}</p></div>
                <div><p className="text-sm text-muted-foreground">Probation End</p><p className="font-medium">{employee.probationEndDate ? new Date(employee.probationEndDate).toLocaleDateString() : 'N/A'}</p></div>
              </CardContent>
            </Card>

            {/* Personal */}
            <Card className="lg:col-span-3">
              <CardHeader><CardTitle>Personal Information</CardTitle></CardHeader>
              <CardContent>
                <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-4">
                  <div><p className="text-sm text-muted-foreground">Date of Birth</p><p className="font-medium">{employee.dateOfBirth ? new Date(employee.dateOfBirth).toLocaleDateString() : 'N/A'}</p></div>
                  <div><p className="text-sm text-muted-foreground">Gender</p><p className="font-medium">{employee.gender}</p></div>
                  <div><p className="text-sm text-muted-foreground">PAN</p><p className="font-medium">{employee.panNumber || 'N/A'}</p></div>
                  <div><p className="text-sm text-muted-foreground">Aadhaar</p><p className="font-medium">{employee.aadhaarNumber ? '•••• •••• ' + employee.aadhaarNumber.slice(-4) : 'N/A'}</p></div>
                </div>
              </CardContent>
            </Card>
          </div>
        </TabsContent>

        <TabsContent value="documents">
          <Card>
            <CardHeader>
              <div className="flex items-center justify-between">
                <CardTitle>Employee Documents</CardTitle>
                <div>
                  <input
                    ref={fileInputRef}
                    type="file"
                    className="hidden"
                    onChange={(e) => handleUpload(e.target.files?.[0])}
                  />
                  <Button
                    onClick={() => fileInputRef.current?.click()}
                    disabled={uploadMutation.isPending}
                  >
                    {uploadMutation.isPending ? (
                      <><Loader2 className="mr-2 h-4 w-4 animate-spin" /> Uploading...</>
                    ) : (
                      <><Upload className="mr-2 h-4 w-4" /> Upload Document</>
                    )}
                  </Button>
                </div>
              </div>
            </CardHeader>
            <CardContent>
              {uploadError && (
                <p className="mb-4 rounded-md border border-destructive/30 bg-destructive/10 p-3 text-sm text-destructive">
                  {uploadError}
                </p>
              )}

              {documentsLoading ? (
                <PageLoader message="Loading documents..." />
              ) : documents && documents.length > 0 ? (
                <div className="rounded-md border">
                  <div className="divide-y">
                    {documents.map((doc) => (
                      <div key={doc.id} className="flex items-center gap-4 p-4 hover:bg-muted/50">
                        <div className="rounded-md bg-muted p-2">
                          <FileText className="h-5 w-5 text-muted-foreground" />
                        </div>
                        <div className="flex-1 min-w-0">
                          <p className="font-medium truncate">{doc.documentName || doc.originalFilename}</p>
                          <p className="text-sm text-muted-foreground">
                            {doc.documentType} • {formatBytes(doc.fileSize)} • uploaded {new Date(doc.uploadedAt).toLocaleDateString()}
                          </p>
                        </div>
                        <Button variant="ghost" size="icon" onClick={() => handleDownload(doc.id)} title="Download">
                          <Download className="h-4 w-4" />
                        </Button>
                        <Button
                          variant="ghost"
                          size="icon"
                          className="text-destructive"
                          onClick={() => handleDeleteDoc(doc.id, doc.documentName || doc.originalFilename)}
                          title="Delete"
                        >
                          <Trash2 className="h-4 w-4" />
                        </Button>
                      </div>
                    ))}
                  </div>
                </div>
              ) : (
                <div className="flex flex-col items-center justify-center py-16 gap-2 text-center">
                  <FileText className="h-10 w-10 text-muted-foreground" />
                  <p className="text-muted-foreground">No documents uploaded yet</p>
                  <p className="text-sm text-muted-foreground/70">
                    Upload resumes, ID proofs, offer letters, or other files for this employee.
                  </p>
                </div>
              )}
            </CardContent>
          </Card>
        </TabsContent>

        <TabsContent value="face">
          <Card>
            <CardHeader>
              <div className="flex items-center justify-between">
                <CardTitle className="flex items-center gap-2">
                  <ScanFace className="h-5 w-5" />
                  Face Recognition
                </CardTitle>
                {faceStatus?.faceRegistered && (
                  <div className="flex items-center gap-2">
                    <input
                      ref={matchInputRef}
                      type="file"
                      accept="image/*"
                      className="hidden"
                      onChange={(e) => {
                        handleMatch(e.target.files?.[0])
                        if (matchInputRef.current) matchInputRef.current.value = ''
                      }}
                    />
                    <Button
                      variant="outline"
                      onClick={() => matchInputRef.current?.click()}
                      disabled={matchMutation.isPending}
                    >
                      {matchMutation.isPending ? (
                        <><Loader2 className="mr-2 h-4 w-4 animate-spin" /> Matching...</>
                      ) : (
                        <><ShieldCheck className="mr-2 h-4 w-4" /> Test Match</>
                      )}
                    </Button>
                    <Button variant="destructive" onClick={handleDeleteFace} disabled={deleteFaceMutation.isPending}>
                      {deleteFaceMutation.isPending ? (
                        <><Loader2 className="mr-2 h-4 w-4 animate-spin" /> Removing...</>
                      ) : (
                        <><Trash2 className="mr-2 h-4 w-4" /> Remove Registration</>
                      )}
                    </Button>
                  </div>
                )}
              </div>
            </CardHeader>
            <CardContent>
              {faceError && (
                <p className="mb-4 rounded-md border border-destructive/30 bg-destructive/10 p-3 text-sm text-destructive">
                  {faceError}
                </p>
              )}

              {matchResult && (
                <div className="mb-4 rounded-md border p-4">
                  <div className="flex items-center gap-2">
                    {matchResult.matched ? (
                      <ShieldCheck className="h-5 w-5 text-emerald-500" />
                    ) : (
                      <ShieldAlert className="h-5 w-5 text-amber-500" />
                    )}
                    <p className="font-medium">
                      {matchResult.matched
                        ? `Match found: ${matchResult.matchedPersonId}`
                        : 'No match found'}
                    </p>
                  </div>
                  {matchResult.matchScore != null && (
                    <p className="mt-1 text-sm text-muted-foreground">
                      Score: {matchResult.matchScore.toFixed(4)} / threshold {matchResult.threshold?.toFixed(2) ?? 'N/A'}
                    </p>
                  )}
                </div>
              )}

              {faceStatusLoading ? (
                <PageLoader message="Loading face status..." />
              ) : faceStatus?.faceRegistered ? (
                <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
                  <div>
                    <p className="text-sm text-muted-foreground">Person ID</p>
                    <p className="font-mono font-medium">{faceStatus.personId}</p>
                  </div>
                  <div>
                    <p className="text-sm text-muted-foreground">Status</p>
                    <Badge variant={faceStatus.status === 'ACTIVE' ? 'success' : 'warning'}>{faceStatus.status ?? 'UNKNOWN'}</Badge>
                  </div>
                  <div>
                    <p className="text-sm text-muted-foreground">Enrolled On</p>
                    <p className="font-medium">{faceStatus.enrolledAt ? new Date(faceStatus.enrolledAt).toLocaleDateString() : 'N/A'}</p>
                  </div>
                  <div>
                    <p className="text-sm text-muted-foreground">Last Verified</p>
                    <p className="font-medium">{faceStatus.lastVerifiedAt ? new Date(faceStatus.lastVerifiedAt).toLocaleString() : 'Never'}</p>
                  </div>
                  {faceStatus.embeddingDim != null && (
                    <div>
                      <p className="text-sm text-muted-foreground">Embedding Dim</p>
                      <p className="font-medium">{faceStatus.embeddingDim}</p>
                    </div>
                  )}
                  {faceStatus.qualityScore != null && (
                    <div>
                      <p className="text-sm text-muted-foreground">Quality Score</p>
                      <p className="font-medium">{faceStatus.qualityScore.toFixed(3)}</p>
                    </div>
                  )}
                </div>
              ) : (
                <div className="flex flex-col items-center justify-center py-16 gap-3 text-center">
                  <div className="rounded-full bg-muted p-4">
                    <ScanFace className="h-10 w-10 text-muted-foreground" />
                  </div>
                  <p className="text-muted-foreground">No face registered for this employee</p>
                  <p className="text-sm text-muted-foreground/70 max-w-sm">
                    Enroll a face photo to enable AI-powered attendance check-in and identity verification.
                  </p>
                  <Button onClick={() => setFaceDialogOpen(true)} className="mt-2">
                    <ScanFace className="mr-2 h-4 w-4" /> Enroll Face
                  </Button>
                </div>
              )}
            </CardContent>
          </Card>
        </TabsContent>
      </Tabs>

      <FaceEnrollDialog
        employeeId={employee.id}
        open={faceDialogOpen}
        onOpenChange={setFaceDialogOpen}
        onEnrolled={handleEnrolled}
      />
    </div>
  )
}
