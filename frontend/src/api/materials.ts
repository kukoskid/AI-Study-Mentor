
import { apiRequest } from './client'

export type StudyMaterial = {
  id: string
  courseId: string
  title: string
  content: string
  createdAt: string
  updatedAt: string
}

export type DocumentUploadResponse = {
  documentId: string
  embeddedChunks: number
  status: string
}

export function getMaterials(
  courseId: string,
): Promise<StudyMaterial[]> {
  return apiRequest<StudyMaterial[]>(
    `/courses/${courseId}/materials`,
  )
}

export function uploadDocument(
  courseId: string,
  file: File,
): Promise<DocumentUploadResponse> {
  const formData = new FormData()
  formData.append('file', file)

  return apiRequest<DocumentUploadResponse>(
    `/courses/${courseId}/documents/upload`,
    {
      method: 'POST',
      csrf: true,
      body: formData,
    },
  )
}



export function createMaterial(
  courseId: string,
  title: string,
  content: string,
): Promise<StudyMaterial> {
  return apiRequest<StudyMaterial>(
    `/courses/${courseId}/materials`,
    {
      method: 'POST',
      csrf: true,
      body: JSON.stringify({
        title,
        content,
      }),
    },
  )
}

export async function deleteMaterial(
  courseId: string,
  materialId: string,
): Promise<void> {
  await apiRequest<void>(
    `/courses/${courseId}/materials/${materialId}`,
    {
      method: 'DELETE',
      csrf: true,
    },
  )
}
