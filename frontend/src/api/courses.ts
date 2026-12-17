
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

export function createCourse(
  data: CreateCourseRequest,
): Promise<Course> {
  return apiRequest<Course>('/courses', {
    method: 'POST',
    csrf: true,
    body: JSON.stringify(data),
  })
}

