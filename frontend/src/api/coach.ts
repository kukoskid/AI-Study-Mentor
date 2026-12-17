import { apiRequest } from './client'

export type TopicMastery = {
  topicName: string
  masteryScore: number
  assessmentCount: number
}

export type CoachRecommendation = {
  topicName: string
  priority: string
  reason: string
  suggestedAction: string
}

export type CoachResponse = {
  summary: string
  recommendations: CoachRecommendation[]
}

export type StudyTask = {
  day: number
  topicName: string
  activity: string
  durationMinutes: number
  expectedOutcome: string
}

export type StudyPlan = {
  title: string
  goal: string
  tasks: StudyTask[]
}

export function getTopicMastery(
  courseId: string,
): Promise<TopicMastery[]> {
  return apiRequest<TopicMastery[]>(
    `/courses/${courseId}/coach/mastery`,
  )
}

export function getCoachRecommendations(
  courseId: string,
): Promise<CoachResponse> {
  return apiRequest<CoachResponse>(
    `/courses/${courseId}/coach/recommendations`,
  )
}

export function getStudyPlan(
  courseId: string,
): Promise<StudyPlan> {
  return apiRequest<StudyPlan>(
    `/courses/${courseId}/coach/study-plan`,
  )
}
