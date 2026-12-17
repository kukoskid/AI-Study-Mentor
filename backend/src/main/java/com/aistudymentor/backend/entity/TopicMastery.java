
package com.aistudymentor.backend.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "topic_mastery",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_topic_mastery",
                columnNames = {
                        "user_id",
                        "course_id",
                        "topic_name"
                }
        )
)
public class TopicMastery {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @Column(name = "topic_name", nullable = false, length = 255)
    private String topicName;

    @Column(
            name = "mastery_score",
            nullable = false,
            precision = 5,
            scale = 2
    )
    private BigDecimal masteryScore = BigDecimal.ZERO;

    @Column(name = "assessment_count", nullable = false)
    private Integer assessmentCount = 0;

    @Column(name = "last_assessed_at")
    private OffsetDateTime lastAssessedAt;

    @Column(
            name = "created_at",
            insertable = false,
            updatable = false
    )
    private OffsetDateTime createdAt;

    @Column(
            name = "updated_at",
            insertable = false,
            updatable = false
    )
    private OffsetDateTime updatedAt;

    public UUID getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public Course getCourse() {
        return course;
    }

    public void setCourse(Course course) {
        this.course = course;
    }

    public String getTopicName() {
        return topicName;
    }

    public void setTopicName(String topicName) {
        this.topicName = topicName;
    }

    public BigDecimal getMasteryScore() {
        return masteryScore;
    }

    public void setMasteryScore(BigDecimal masteryScore) {
        this.masteryScore = masteryScore;
    }

    public Integer getAssessmentCount() {
        return assessmentCount;
    }

    public void setAssessmentCount(Integer assessmentCount) {
        this.assessmentCount = assessmentCount;
    }

    public OffsetDateTime getLastAssessedAt() {
        return lastAssessedAt;
    }

    public void setLastAssessedAt(
            OffsetDateTime lastAssessedAt
    ) {
        this.lastAssessedAt = lastAssessedAt;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }
}
