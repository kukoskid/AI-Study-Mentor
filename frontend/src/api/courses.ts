import { apiRequest } from './client'

export type Course = {
  id: string
  title: string
  description: string | null
  createdAt: string
}

export type CreateCourseRequest = {
  title: string
  description: string
}

export function getCourses(): Promise<Course[]> {
  return apiRequest<Course[]>('/courses')
}

export function createCourse(data: CreateCourseRequest): Promise<Course> {
  return apiRequest<Course>('/courses', {
    method: 'POST',
    csrf: true,
    body: JSON.stringify(data),
  })
}

export function updateCourse(id: string, data: CreateCourseRequest) {
  return apiRequest<Course>('/courses/' + id, {
    method: 'PUT',
    csrf: true,
    body: JSON.stringify(data),
  })
}
export type Progress = {
  courseId: string
  attempts: number
  average: number
  lastActivity: string
  lastQuiz: string
}
export function getProgress() {
  return apiRequest<Progress[]>('/dashboard')
}
