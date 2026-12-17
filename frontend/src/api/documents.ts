import { apiRequest } from './client'

export type CourseDocument = {
  id: string
  title: string
  processingStatus: string
  chunkCount: number
}

export async function getCourseDocuments(
  courseId: string
): Promise<CourseDocument[]> {
  return apiRequest<CourseDocument[]>(
    `/courses/${encodeURIComponent(courseId)}/documents`
  )
}

export async function deleteDocument(
  courseId: string,
  documentId: string
): Promise<void> {
  return apiRequest<void>(
    `/courses/${encodeURIComponent(courseId)}/documents/${encodeURIComponent(documentId)}`,
    {
      method: 'DELETE',
      csrf: true,
    }
  )
}
