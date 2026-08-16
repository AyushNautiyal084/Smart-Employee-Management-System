import { useRef, useState } from 'react'
import { Camera, ImagePlus, Loader2, ScanFace, Trash2 } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import { useEnrollFace } from '@/hooks/useFaceRecognition'
import type { FaceStatusResponse } from '@/types'

interface FaceEnrollDialogProps {
  employeeId: number
  open: boolean
  onOpenChange: (open: boolean) => void
  onEnrolled: (status: FaceStatusResponse) => void
}

/**
 * Dialog that captures or uploads a face image and enrolls it with the
 * AI face-recognition service for the given employee.
 */
export function FaceEnrollDialog({ employeeId, open, onOpenChange, onEnrolled }: FaceEnrollDialogProps) {
  const enrollMutation = useEnrollFace()
  const fileInputRef = useRef<HTMLInputElement>(null)
  const [previewUrl, setPreviewUrl] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)

  const handleFile = (file: File | undefined) => {
    if (!file) return
    setError(null)
    if (!file.type.startsWith('image/')) {
      setError('Please select an image file (JPG, PNG, or similar).')
      return
    }
    // Tear down any previous preview object URL
    if (previewUrl) URL.revokeObjectURL(previewUrl)
    setPreviewUrl(URL.createObjectURL(file))
  }

  const handleCapture = () => {
    fileInputRef.current?.click()
  }

  const handleRemove = () => {
    if (previewUrl) URL.revokeObjectURL(previewUrl)
    setPreviewUrl(null)
    if (fileInputRef.current) fileInputRef.current.value = ''
  }

  const handleEnroll = () => {
    const file = fileInputRef.current?.files?.[0]
    if (!file) return
    setError(null)
    enrollMutation.mutate(
      { employeeId, file, registrationSource: 'ENROLLMENT' },
      {
        onSuccess: (res) => {
          const status = res.data as FaceStatusResponse
          onEnrolled(status)
        },
        onError: (err: any) => {
          setError(err.message || 'Face enrollment failed')
        },
      }
    )
  }

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-md">
        <DialogHeader>
          <DialogTitle className="flex items-center gap-2">
            <ScanFace className="h-5 w-5" />
            Enroll Face
          </DialogTitle>
          <DialogDescription>
            Upload a clear, front-facing photo of the employee. The image is sent to the AI
            face-recognition service to generate a biometric template.
          </DialogDescription>
        </DialogHeader>

        <input
          ref={fileInputRef}
          type="file"
          accept="image/*"
          className="hidden"
          onChange={(e) => handleFile(e.target.files?.[0])}
        />

        {previewUrl ? (
          <div className="relative mx-auto aspect-square w-full max-w-[240px] overflow-hidden rounded-lg border">
            <img src={previewUrl} alt="Face preview" className="h-full w-full object-cover" />
            <Button
              variant="secondary"
              size="icon"
              className="absolute right-2 top-2"
              onClick={handleRemove}
              title="Remove image"
            >
              <Trash2 className="h-4 w-4" />
            </Button>
          </div>
        ) : (
          <button
            type="button"
            onClick={handleCapture}
            className="mx-auto flex aspect-square w-full max-w-[240px] flex-col items-center justify-center gap-2 rounded-lg border border-dashed text-muted-foreground hover:border-primary hover:text-primary transition-colors"
          >
            <Camera className="h-8 w-8" />
            <span className="text-sm">Click to choose a photo</span>
          </button>
        )}

        <div className="space-y-2">
          <Label htmlFor="face-upload">Photo</Label>
          <Input
            id="face-upload"
            type="file"
            accept="image/*"
            onChange={(e) => handleFile(e.target.files?.[0])}
          />
        </div>

        {error && (
          <p className="rounded-md border border-destructive/30 bg-destructive/10 p-3 text-sm text-destructive">
            {error}
          </p>
        )}

        <div className="flex justify-end gap-2">
          <Button variant="outline" onClick={() => onOpenChange(false)} disabled={enrollMutation.isPending}>
            Cancel
          </Button>
          <Button onClick={handleEnroll} disabled={!previewUrl || enrollMutation.isPending}>
            {enrollMutation.isPending ? (
              <>
                <Loader2 className="mr-2 h-4 w-4 animate-spin" /> Enrolling...
              </>
            ) : (
              <>
                <ImagePlus className="mr-2 h-4 w-4" /> Register Face
              </>
            )}
          </Button>
        </div>
      </DialogContent>
    </Dialog>
  )
}
