
package com.aistudymentor.backend.service;

import com.aistudymentor.backend.dto.quiz.QuizQuestionResponse;
import com.aistudymentor.backend.dto.quiz.QuizResponse;
import com.aistudymentor.backend.dto.quiz.QuizPublicQuestionResponse;
import com.aistudymentor.backend.entity.Document;
import com.aistudymentor.backend.entity.DocumentChunk;
import com.aistudymentor.backend.repository.DocumentRepository;
import com.aistudymentor.backend.repository.DocumentChunkRepository;
import com.aistudymentor.backend.entity.Course;
import com.aistudymentor.backend.entity.Quiz;
import com.aistudymentor.backend.entity.Question;
import com.aistudymentor.backend.repository.QuizRepository;
import com.aistudymentor.backend.repository.QuestionRepository;
import com.aistudymentor.backend.entity.StudyMaterial;
import com.aistudymentor.backend.repository.CourseRepository;
import com.aistudymentor.backend.repository.StudyMaterialRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
public class QuizService {

    private final DocumentRepository documentRepository;
    private final DocumentChunkRepository documentChunkRepository;
    private final CourseRepository courseRepository;
    private final StudyMaterialRepository materialRepository;
    private final OpenAiQuizService openAiQuizService;
    private final TransactionTemplate transactionTemplate;
    private final QuizRepository quizRepository;
    private final QuestionRepository questionRepository;
    private final TransactionTemplate writeTransactionTemplate;

    public QuizService(
            CourseRepository courseRepository,
            StudyMaterialRepository materialRepository,
            DocumentRepository documentRepository,
            DocumentChunkRepository documentChunkRepository,
            OpenAiQuizService openAiQuizService,
            QuizRepository quizRepository,
            QuestionRepository questionRepository,
            PlatformTransactionManager transactionManager
    ) {
        this.documentRepository = documentRepository;
        this.documentChunkRepository = documentChunkRepository;
        this.courseRepository = courseRepository;
        this.materialRepository = materialRepository;
        this.openAiQuizService = openAiQuizService;
        this.quizRepository = quizRepository;
        this.questionRepository = questionRepository;
        this.writeTransactionTemplate =
                new TransactionTemplate(transactionManager);

        this.transactionTemplate =
                new TransactionTemplate(transactionManager);

        this.transactionTemplate.setReadOnly(true);
    }

    public QuizResponse generateQuiz(
            UUID userId,
            UUID courseId,
            UUID materialId
    ) {
        MaterialData material = transactionTemplate.execute(
                status -> loadAuthorizedMaterial(
                        userId,
                        courseId,
                        materialId
                )
        );

        if (material == null) {
            throw notFound();
        }

        List<QuizQuestionResponse> questions =
                openAiQuizService.generateQuiz(
                        material.title(),
                        material.content()
                );

        QuizResponse response = writeTransactionTemplate.execute(status -> {
            // Recheck ownership inside the write transaction.
            loadAuthorizedMaterial(userId, courseId, materialId);

            StudyMaterial studyMaterial = materialRepository
                    .findById(materialId)
                    .orElseThrow(this::notFound);

            Quiz quiz = new Quiz();
            quiz.setMaterial(studyMaterial);
            quiz.setTitle(material.title());

            quizRepository.save(quiz);

            for (int i = 0; i < questions.size(); i++) {
                QuizQuestionResponse generated = questions.get(i);

                Question question = new Question();
                question.setQuiz(quiz);
                question.setQuestionIndex(i);
                question.setQuestionText(generated.question());
                question.setOptions(generated.options());
                question.setCorrectAnswerIndex(
                        generated.correctAnswerIndex()
                );
                question.setExplanation(generated.explanation());
                question.setTopicName(generated.topicName());

                questionRepository.save(question);
            }

            List<QuizPublicQuestionResponse> publicQuestions =
                    questionRepository
                            .findByQuizIdOrderByQuestionIndexAsc(quiz.getId())
                            .stream()
                            .map(question -> new QuizPublicQuestionResponse(
                                    question.getId(),
                                    question.getQuestionText(),
                                    List.copyOf(question.getOptions())
                            ))
                            .toList();

            return new QuizResponse(
                    quiz.getId(),
                    materialId,
                    courseId,
                    material.title(),
                    publicQuestions
            );
        });

        if (response == null) {
            throw new IllegalStateException("Quiz transaction returned null");
        }

        return response;
    }


    public QuizResponse generatePdfQuiz(
            UUID userId,
            UUID courseId,
            UUID documentId
    ) {
        MaterialData pdf = transactionTemplate.execute(status -> {
            Course course = courseRepository.findById(courseId)
                    .orElseThrow(this::notFound);

            if (!course.getUser().getId().equals(userId)) {
                throw notFound();
            }

            Document document = documentRepository.findById(documentId)
                    .orElseThrow(this::notFound);

            if (!document.getCourse().getId().equals(courseId)) {
                throw notFound();
            }

            List<DocumentChunk> chunks = documentChunkRepository
                    .findByDocumentIdOrderByChunkIndexAsc(documentId);

            List<String> validChunks = chunks.stream()
                    .map(DocumentChunk::getContent)
                    .filter(text -> text != null && !text.isBlank())
                    .toList();

            StringBuilder content = new StringBuilder();
            int maxCharacters = 20000;

            // Select complete chunks distributed across the PDF.
            for (int i = 0; i < validChunks.size(); i++) {
                String text = validChunks.get(i);

                if (content.length() + text.length() + 1 > maxCharacters) {
                    continue;
                }

                content.append(text).append("\\n");
            }

            if (content.toString().isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "PDF document has no indexed text"
                );
            }

            return new MaterialData(document.getTitle(), content.toString());
        });

        if (pdf == null) {
            throw notFound();
        }

        List<QuizQuestionResponse> questions =
                openAiQuizService.generateQuiz(pdf.title(), pdf.content());

        QuizResponse response = writeTransactionTemplate.execute(status -> {
            Course course = courseRepository.findById(courseId)
                    .orElseThrow(this::notFound);

            if (!course.getUser().getId().equals(userId)) {
                throw notFound();
            }

            Document document = documentRepository.findById(documentId)
                    .orElseThrow(this::notFound);

            if (!document.getCourse().getId().equals(courseId)) {
                throw notFound();
            }

            Quiz quiz = new Quiz();
            quiz.setDocument(document);
            quiz.setTitle(pdf.title());
            quizRepository.save(quiz);

            for (int i = 0; i < questions.size(); i++) {
                QuizQuestionResponse generated = questions.get(i);

                Question question = new Question();
                question.setQuiz(quiz);
                question.setQuestionIndex(i);
                question.setQuestionText(generated.question());
                question.setOptions(generated.options());
                question.setCorrectAnswerIndex(generated.correctAnswerIndex());
                question.setExplanation(generated.explanation());
                question.setTopicName(generated.topicName());

                questionRepository.save(question);
            }

            List<QuizPublicQuestionResponse> publicQuestions =
                    questionRepository
                            .findByQuizIdOrderByQuestionIndexAsc(quiz.getId())
                            .stream()
                            .map(question -> new QuizPublicQuestionResponse(
                                    question.getId(),
                                    question.getQuestionText(),
                                    List.copyOf(question.getOptions())
                            ))
                            .toList();

            return new QuizResponse(
                    quiz.getId(),
                    null,
                    courseId,
                    pdf.title(),
                    publicQuestions
            );
        });

        if (response == null) {
            throw new IllegalStateException("PDF quiz transaction returned null");
        }

        return response;
    }


    public QuizResponse generateCourseQuiz(
            UUID userId,
            UUID courseId
    ) {
        return generateCourseQuizInternal(userId, courseId, null);
    }

    public QuizResponse generateTopicQuiz(
            UUID userId,
            UUID courseId,
            String topicName
    ) {
        if (topicName == null || topicName.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Topic name cannot be empty"
            );
        }

        return generateCourseQuizInternal(
                userId,
                courseId,
                topicName.trim()
        );
    }

    private QuizResponse generateCourseQuizInternal(
            UUID userId,
            UUID courseId,
            String topicName
    ) {
        MaterialData courseData = transactionTemplate.execute(status -> {
            Course course = courseRepository.findById(courseId)
                    .orElseThrow(this::notFound);

            if (!course.getUser().getId().equals(userId)) {
                throw notFound();
            }

            List<Document> documents = documentRepository
                    .findByCourseIdOrderByCreatedAtDesc(courseId);

            java.util.Map<UUID, String> documentTexts =
                    new java.util.LinkedHashMap<>();

            for (Document document : documents) {
                List<DocumentChunk> chunks = documentChunkRepository
                        .findByDocumentIdOrderByChunkIndexAsc(document.getId());

                StringBuilder text = new StringBuilder();

                for (DocumentChunk chunk : chunks) {
                    if (chunk.getContent() != null
                            && !chunk.getContent().isBlank()) {
                        text.append(chunk.getContent()).append("\\n");
                    }
                }

                if (!text.toString().isBlank()) {
                    documentTexts.put(document.getId(), text.toString());
                }
            }

            if (documentTexts.isEmpty()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Course has no indexed PDF content"
                );
            }

            int maxCharacters = 20000;
            int perDocument = Math.max(
                    1,
                    maxCharacters / documentTexts.size()
            );

            StringBuilder combined = new StringBuilder();

            for (Document document : documents) {
                String text = documentTexts.get(document.getId());

                if (text == null) {
                    continue;
                }

                int remaining = maxCharacters - combined.length();

                if (remaining <= 0) {
                    break;
                }

                String header = "\\nPDF: " + document.getTitle() + "\\n";

                if (header.length() >= remaining) {
                    break;
                }

                combined.append(header);

                int limit = Math.min(
                        text.length(),
                        Math.min(perDocument, maxCharacters - combined.length())
                );

                combined.append(text, 0, limit);
            }

            return new MaterialData(
                    "Финален квиз - " + course.getTitle(),
                    combined.toString()
            );
        });

        if (courseData == null) {
            throw notFound();
        }

        List<QuizQuestionResponse> questions =
                topicName == null
                        ? openAiQuizService.generateQuiz(
                                courseData.title(),
                                courseData.content()
                        )
                        : openAiQuizService.generateTopicQuiz(
                                courseData.title(),
                                courseData.content(),
                                topicName
                        );

        QuizResponse response = writeTransactionTemplate.execute(status -> {
            Course course = courseRepository.findById(courseId)
                    .orElseThrow(this::notFound);

            if (!course.getUser().getId().equals(userId)) {
                throw notFound();
            }

            Quiz quiz = new Quiz();
            quiz.setCourse(course);
            quiz.setTitle(courseData.title());
            quizRepository.save(quiz);

            for (int i = 0; i < questions.size(); i++) {
                QuizQuestionResponse generated = questions.get(i);

                Question question = new Question();
                question.setQuiz(quiz);
                question.setQuestionIndex(i);
                question.setQuestionText(generated.question());
                question.setOptions(generated.options());
                question.setCorrectAnswerIndex(
                        generated.correctAnswerIndex()
                );
                question.setExplanation(generated.explanation());
                question.setTopicName(generated.topicName());

                questionRepository.save(question);
            }

            List<QuizPublicQuestionResponse> publicQuestions =
                    questionRepository
                            .findByQuizIdOrderByQuestionIndexAsc(quiz.getId())
                            .stream()
                            .map(question -> new QuizPublicQuestionResponse(
                                    question.getId(),
                                    question.getQuestionText(),
                                    List.copyOf(question.getOptions())
                            ))
                            .toList();

            return new QuizResponse(
                    quiz.getId(),
                    null,
                    courseId,
                    courseData.title(),
                    publicQuestions
            );
        });

        if (response == null) {
            throw new IllegalStateException(
                    "Course quiz transaction returned null"
            );
        }

        return response;
    }

    private MaterialData loadAuthorizedMaterial(
            UUID userId,
            UUID courseId,
            UUID materialId
    ) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(this::notFound);

        if (!course.getUser().getId().equals(userId)) {
            throw notFound();
        }

        StudyMaterial material =
                materialRepository.findById(materialId)
                        .orElseThrow(this::notFound);

        if (!material.getCourse().getId().equals(courseId)) {
            throw notFound();
        }

        return new MaterialData(
                material.getTitle(),
                material.getContent()
        );
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Material not found"
        );
    }

    private record MaterialData(
            String title,
            String content
    ) {
    }
}
