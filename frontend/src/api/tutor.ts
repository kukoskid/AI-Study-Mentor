import { apiRequest } from './client'

export type TutorSource = {
  documentId: string
  documentTitle: string
  pageNumber: number
  similarity: number
}

export type TutorResponse = {
  answer: string
  sources: TutorSource[]
}

export type ChatSession = {
  id: string
  title: string
  createdAt: string
  updatedAt: string
}

export type ChatMessage = {
  id: string
  role: 'USER' | 'ASSISTANT'
  content: string
  sources: TutorSource[]
  createdAt: string
}

export type ChatSessionDetail = {
  session: ChatSession
  messages: ChatMessage[]
}

// Existing endpoint: AI Tutor without persistent chat history.
export function askTutor(
  courseId: string,
  question: string,
): Promise<TutorResponse> {
  return apiRequest<TutorResponse>(
    `/courses/${courseId}/tutor/ask`,
    {
      method: 'POST',
      csrf: true,
      body: JSON.stringify({ question }),
    },
  )
}

// Create a new conversation.
export function createChatSession(
  courseId: string,
): Promise<ChatSession> {
  return apiRequest<ChatSession>(
    `/courses/${courseId}/tutor/sessions`,
    {
      method: 'POST',
      csrf: true,
    },
  )
}

// Get all conversations for a course.
export function getChatSessions(
  courseId: string,
): Promise<ChatSession[]> {
  return apiRequest<ChatSession[]>(
    `/courses/${courseId}/tutor/sessions`,
  )
}

// Open a conversation and load its messages.
export function getChatSession(
  courseId: string,
  sessionId: string,
): Promise<ChatSessionDetail> {
  return apiRequest<ChatSessionDetail>(
    `/courses/${courseId}/tutor/sessions/${sessionId}`,
  )
}

// Send a question and persist both the question and AI answer.
export function sendChatMessage(
  courseId: string,
  sessionId: string,
  question: string,
): Promise<ChatMessage> {
  return apiRequest<ChatMessage>(
    `/courses/${courseId}/tutor/sessions/${sessionId}/messages`,
    {
      method: 'POST',
      csrf: true,
      body: JSON.stringify({ question }),
    },
  )
}

// Delete a conversation and its saved messages.
export function deleteChatSession(
  courseId: string,
  sessionId: string,
): Promise<void> {
  return apiRequest<void>(
    `/courses/${courseId}/tutor/sessions/${sessionId}`,
    {
      method: 'DELETE',
      csrf: true,
    },
  )
}
