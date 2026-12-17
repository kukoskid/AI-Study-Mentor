package com.aistudymentor.backend.service;

import com.aistudymentor.backend.dto.RagTutorResponse;
import com.aistudymentor.backend.dto.chat.ChatMessageResponse;
import com.aistudymentor.backend.dto.chat.ChatSessionDetailResponse;
import com.aistudymentor.backend.dto.chat.ChatSessionResponse;
import com.aistudymentor.backend.entity.ChatMessage;
import com.aistudymentor.backend.entity.ChatSession;
import com.aistudymentor.backend.entity.Course;
import com.aistudymentor.backend.repository.ChatMessageRepository;
import com.aistudymentor.backend.repository.ChatSessionRepository;
import com.aistudymentor.backend.repository.CourseRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class ChatHistoryService {

    private final ChatSessionRepository sessionRepository;
    private final ChatMessageRepository messageRepository;
    private final CourseRepository courseRepository;
    private final RagTutorService ragTutorService;

    public ChatHistoryService(
            ChatSessionRepository sessionRepository,
            ChatMessageRepository messageRepository,
            CourseRepository courseRepository,
            RagTutorService ragTutorService
    ) {
        this.sessionRepository = sessionRepository;
        this.messageRepository = messageRepository;
        this.courseRepository = courseRepository;
        this.ragTutorService = ragTutorService;
    }

    @Transactional
    public ChatSessionResponse createSession(
            UUID userId,
            UUID courseId
    ) {
        Course course = getOwnedCourse(userId, courseId);

        ChatSession session = new ChatSession();
        session.setUser(course.getUser());
        session.setCourse(course);
        session.setTitle("Нов разговор");

        ChatSession savedSession =
                sessionRepository.saveAndFlush(session);

        return toSessionResponse(savedSession);
    }

    @Transactional(readOnly = true)
    public List<ChatSessionResponse> listSessions(
            UUID userId,
            UUID courseId
    ) {
        getOwnedCourse(userId, courseId);

        return sessionRepository
                .findByUserIdAndCourseIdOrderByUpdatedAtDesc(
                        userId,
                        courseId
                )
                .stream()
                .map(this::toSessionResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ChatSessionDetailResponse getSession(
            UUID userId,
            UUID courseId,
            UUID sessionId
    ) {
        ChatSession session =
                getOwnedSession(userId, courseId, sessionId);

        List<ChatMessageResponse> messages =
                messageRepository
                        .findBySessionIdOrderByCreatedAtAscRoleDescIdAsc(sessionId)
                        .stream()
                        .map(this::toMessageResponse)
                        .toList();

        return new ChatSessionDetailResponse(
                toSessionResponse(session),
                messages
        );
    }

    @Transactional
    public void deleteSession(
            UUID userId,
            UUID courseId,
            UUID sessionId
    ) {
        ChatSession session =
                getOwnedSession(userId, courseId, sessionId);

        sessionRepository.delete(session);
    }

    @Transactional
    public ChatMessageResponse sendMessage(
            UUID userId,
            UUID courseId,
            UUID sessionId,
            String question
    ) {
        if (question == null || question.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Question cannot be empty"
            );
        }

        ChatSession session =
                getOwnedSession(userId, courseId, sessionId);

        String cleanQuestion = question.trim();

        // Load recent conversation history from this session only.
        List<ChatMessage> previousMessages =
                messageRepository.findBySessionIdOrderByCreatedAtAscRoleDescIdAsc(
                        sessionId
                );

        int start = Math.max(0, previousMessages.size() - 8);

        List<OpenAiRagService.ConversationTurn> history =
                new ArrayList<>();

        for (int i = start; i < previousMessages.size(); i++) {
            ChatMessage previous = previousMessages.get(i);

            history.add(new OpenAiRagService.ConversationTurn(
                    previous.getRole(),
                    previous.getContent()
            ));
        }

        // Generate an answer using RAG and conversation history.
        RagTutorResponse ragResponse =
                ragTutorService.ask(
                        userId,
                        courseId,
                        cleanQuestion,
                        history
                );

        // Save the student's question.
        ChatMessage userMessage = new ChatMessage();
        userMessage.setSession(session);
        userMessage.setRole("USER");
        userMessage.setContent(cleanQuestion);
        userMessage.setSources(new ArrayList<>());

        messageRepository.save(userMessage);

        // Save the AI Tutor's answer.
        ChatMessage assistantMessage = new ChatMessage();
        assistantMessage.setSession(session);
        assistantMessage.setRole("ASSISTANT");
        assistantMessage.setContent(ragResponse.answer());

        List<Map<String, Object>> sources =
                new ArrayList<>();

        for (RagTutorResponse.Source source : ragResponse.sources()) {
            Map<String, Object> sourceMap =
                    new LinkedHashMap<>();

            sourceMap.put(
                    "documentId",
                    source.documentId()
            );
            sourceMap.put(
                    "documentTitle",
                    source.documentTitle()
            );
            sourceMap.put(
                    "pageNumber",
                    source.pageNumber()
            );
            sourceMap.put(
                    "similarity",
                    source.similarity()
            );

            sources.add(sourceMap);
        }

        assistantMessage.setSources(sources);

        ChatMessage savedAnswer =
                messageRepository.saveAndFlush(assistantMessage);

        // Use the first question as the conversation title.
        if ("Нов разговор".equals(session.getTitle())) {
            String title = cleanQuestion.length() > 80
                    ? cleanQuestion.substring(0, 80)
                    : cleanQuestion;

            session.setTitle(title);
        }

        // Update the conversation's last activity time.
        session.setUpdatedAt(OffsetDateTime.now());
        sessionRepository.save(session);

        return toMessageResponse(savedAnswer);
    }

    private Course getOwnedCourse(
            UUID userId,
            UUID courseId
    ) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Course not found"
                ));

        if (!course.getUser().getId().equals(userId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Course not found"
            );
        }

        return course;
    }

    private ChatSession getOwnedSession(
            UUID userId,
            UUID courseId,
            UUID sessionId
    ) {
        getOwnedCourse(userId, courseId);

        return sessionRepository
                .findByIdAndUserIdAndCourseId(
                        sessionId,
                        userId,
                        courseId
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Chat session not found"
                ));
    }

    private ChatSessionResponse toSessionResponse(
            ChatSession session
    ) {
        return new ChatSessionResponse(
                session.getId(),
                session.getTitle(),
                session.getCreatedAt(),
                session.getUpdatedAt()
        );
    }

    private ChatMessageResponse toMessageResponse(
            ChatMessage message
    ) {
        return new ChatMessageResponse(
                message.getId(),
                message.getRole(),
                message.getContent(),
                message.getSources(),
                message.getCreatedAt()
        );
    }
}
