import { apiRequest } from './client'

export type QuizQuestion = {
  questionId: string
  question: string
  options: string[]
}

export type QuizResponse = {
  quizId: string
  materialId: string | null
  courseId: string
  title: string
  questions: QuizQuestion[]
}

export function generateQuiz(
  courseId: string,
  materialId: string,
): Promise<QuizResponse> {
  return apiRequest<QuizResponse>(
    `/courses/${courseId}/materials/${materialId}/quiz`,
    {
      method: 'POST',
      csrf: true,
    },
  )
}


export function generatePdfQuiz(
  courseId: string,
  documentId: string,
): Promise<QuizResponse> {
  return apiRequest<QuizResponse>(
    `/courses/${courseId}/documents/${documentId}/quiz`,
    {
      method: 'POST',
      csrf: true,
    },
  )
}

export type QuizSubmitAnswer = {
  questionId: string
  selectedAnswerIndex: number
}

export type QuizQuestionResult = {
  questionId: string
  question: string
  options: string[]
  selectedAnswerIndex: number
  correctAnswerIndex: number
  correct: boolean
  explanation: string
}

export type QuizResultResponse = {
  attemptId: string
  quizId: string
  score: number
  totalQuestions: number
  percentage: number
  questions: QuizQuestionResult[]
}

export function submitQuiz(
  quizId: string,
  answers: QuizSubmitAnswer[],
): Promise<QuizResultResponse> {
  return apiRequest<QuizResultResponse>(
    `/quizzes/${quizId}/submit`,
    {
      method: 'POST',
      csrf: true,
      body: JSON.stringify({ answers }),
    },
  )
}

export function generateFinalQuiz(
  courseId: string,
): Promise<QuizResponse> {
  return apiRequest<QuizResponse>(
    `/courses/${courseId}/final-quiz`,
    {
      method: 'POST',
      csrf: true,
    },
  )
}

export type QuizHistoryItem = {
  attemptId: string
  quizId: string
  quizTitle: string
  score: number
  totalQuestions: number
  percentage: number
  submittedAt: string
}

export function getQuizHistory(
  courseId: string,
): Promise<QuizHistoryItem[]> {
  return apiRequest<QuizHistoryItem[]>(
    `/courses/${courseId}/quiz-history`,
  )
}


export type AiWeakConcept = {
  concept: string
  reason: string
  priority: 'HIGH' | 'MEDIUM' | 'LOW'
}

export type AiMistakeAnalysisResponse = {
  attemptId: string
  summary: string
  weakConcepts: AiWeakConcept[]
  recommendations: string[]
}

export function analyzeQuizMistakes(
  attemptId: string,
): Promise<AiMistakeAnalysisResponse> {
  return apiRequest<AiMistakeAnalysisResponse>(
    `/quiz-attempts/${attemptId}/analysis`,
    {
      method: 'POST',
      csrf: true,
    },
  )
}

export type QuizReviewedQuestion = {
  questionId: string
  questionIndex: number
  question: string
  options: string[]
  selectedAnswerIndex: number
  correctAnswerIndex: number
  correct: boolean
  explanation: string
}

export type QuizReviewResponse = {
  attemptId: string
  quizId: string
  quizTitle: string
  score: number
  totalQuestions: number
  submittedAt: string
  questions: QuizReviewedQuestion[]
}

export function getQuizReview(
  attemptId: string,
): Promise<QuizReviewResponse> {
  return apiRequest<QuizReviewResponse>(
    `/quiz-attempts/${attemptId}/review`,
  )
}
