package com.aistudymentor.backend.service;

import com.aistudymentor.backend.entity.*;
import com.aistudymentor.backend.repository.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class TopicMasteryService {

    private final QuizAttemptRepository attemptRepository;
    private final QuizAnswerRepository answerRepository;
    private final TopicMasteryRepository masteryRepository;
    private final UserRepository userRepository;
    private final CourseRepository courseRepository;

    public TopicMasteryService(
            QuizAttemptRepository attemptRepository,
            QuizAnswerRepository answerRepository,
            TopicMasteryRepository masteryRepository,
            UserRepository userRepository,
            CourseRepository courseRepository
    ) {
        this.attemptRepository = attemptRepository;
        this.answerRepository = answerRepository;
        this.masteryRepository = masteryRepository;
        this.userRepository = userRepository;
        this.courseRepository = courseRepository;
    }

    @Transactional
    public void recalculate(UUID userId, UUID courseId) {

        User user = userRepository.findById(userId).orElseThrow();
        Course course = courseRepository.findLockedById(courseId).orElseThrow();

        Map<String, OffsetDateTime> latest = new HashMap<>();
        Map<String, int[]> statistics = new HashMap<>();

        for (QuizAttempt attempt : attemptRepository.findCourseHistory(
                userId, courseId, QuizAttemptStatus.COMPLETED)) {

            for (QuizAnswer answer : answerRepository.findByAttemptId(
                    attempt.getId())) {

                String topic = answer.getQuestion().getTopicName();

                if (topic == null || topic.isBlank()) {
                    continue;
                }

                topic = topic.trim();
                // History is ordered newest first.
                latest.putIfAbsent(topic, attempt.getSubmittedAt());

                int[] counts = statistics.computeIfAbsent(
                        topic, ignored -> new int[2]);

                counts[0]++;

                if (Boolean.TRUE.equals(answer.getCorrect())) {
                    counts[1]++;
                }
            }
        }

        for (Map.Entry<String, int[]> entry : statistics.entrySet()) {

            String topic = entry.getKey();
            int total = entry.getValue()[0];
            int correct = entry.getValue()[1];

            BigDecimal score = BigDecimal.valueOf(correct)
                    .multiply(BigDecimal.valueOf(100))
                    .divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);

            TopicMastery mastery = masteryRepository
                    .findByUserIdAndCourseIdAndTopicName(
                            userId, courseId, topic)
                    .orElseGet(() -> {
                        TopicMastery created = new TopicMastery();
                        created.setUser(user);
                        created.setCourse(course);
                        created.setTopicName(topic);
                        return created;
                    });

            mastery.setMasteryScore(score);
            mastery.setAssessmentCount(total);
            mastery.setLastAssessedAt(latest.get(topic) == null ? OffsetDateTime.now() : latest.get(topic));

            masteryRepository.save(mastery);
        }
    }
}
