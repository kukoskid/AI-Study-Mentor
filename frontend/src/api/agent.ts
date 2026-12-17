import { apiRequest } from './client'
import type { TutorResponse } from './tutor'
import type { CoachResponse, StudyPlan } from './coach'

export type AgentTaskType =
  | 'TUTOR_QUESTION'
  | 'GENERATE_QUIZ'
  | 'COACH_RECOMMENDATIONS'
  | 'GENERATE_STUDY_PLAN'

export type AgentQuizResponse = import('./quiz').QuizResponse

export type AgentTaskResponse = {
  taskType: AgentTaskType
  agentName: string
  tutorResponse: TutorResponse | null
  quizResponse: AgentQuizResponse | null
  coachResponse: CoachResponse | null
  studyPlanResponse: StudyPlan | null
}

export function executeAgentTask(
  courseId: string,
  taskType: AgentTaskType,
  question?: string,
  topicName?: string,
): Promise<AgentTaskResponse> {
  return apiRequest<AgentTaskResponse>(
    `/courses/${courseId}/agent/tasks`,
    {
      method: 'POST',
      csrf: true,
      body: JSON.stringify({
        taskType,
        question,
        topicName,
      }),
    },
  )
}

export function sendAgentMessage(
  courseId: string,
  message: string,
): Promise<AgentTaskResponse> {
  return apiRequest<AgentTaskResponse>(
    `/courses/${courseId}/agent/message`,
    {
      method: 'POST',
      csrf: true,
      body: JSON.stringify({ message }),
    },
  )
}
