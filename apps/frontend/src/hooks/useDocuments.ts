import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { apiClient } from '@/services/api'
import type { Document, DocumentType } from '@/types'

export const documentKeys = {
  all: ['documents'] as const,
  list: (employeeId: number) => [...documentKeys.all, employeeId] as const,
}

// ============================================
// Queries
// ============================================

/** Fetch all documents uploaded for an employee. */
export function useDocuments(employeeId: number | undefined) {
  return useQuery({
    queryKey: documentKeys.list(employeeId as number),
    queryFn: () => apiClient.getDocuments(employeeId as number),
    enabled: employeeId != null,
    select: (res) => res.data as Document[],
  })
}

// ============================================
// Mutations
// ============================================

interface UploadParams {
  employeeId: number
  file: File
  documentType: DocumentType | string
  documentName?: string
  description?: string
}

/** Upload a document for an employee (multipart). */
export function useUploadDocument() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ employeeId, file, documentType, documentName, description }: UploadParams) =>
      apiClient.uploadDocument(employeeId, file, documentType, documentName, description),
    onSuccess: (_res, { employeeId }) => {
      queryClient.invalidateQueries({ queryKey: documentKeys.list(employeeId) })
    },
  })
}

/** Delete a document (removes file from disk + metadata row). */
export function useDeleteDocument() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ employeeId, documentId }: { employeeId: number; documentId: number }) =>
      apiClient.deleteDocument(employeeId, documentId),
    onSuccess: (_res, { employeeId }) => {
      queryClient.invalidateQueries({ queryKey: documentKeys.list(employeeId) })
    },
  })
}

/** Download a document as a Blob (for direct browser download). */
export function downloadDocument(employeeId: number, documentId: number): Promise<Blob> {
  return fetch(apiClient.getDownloadUrl(employeeId, documentId))
    .then((res) => {
      if (!res.ok) throw new Error('Download failed')
      return res.blob()
    })
}
