package com.aistudymentor.backend.controller;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {
    private final JdbcTemplate jdbc;

    public DashboardController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record Progress(UUID courseId, long attempts, double average,
                           OffsetDateTime lastActivity, String lastQuiz) {}

    @GetMapping
    public List<Progress> progress(@AuthenticationPrincipal UUID userId) {
        return jdbc.query("""
                WITH attempts AS (
                    SELECT c.id, q.title, a.submitted_at, 100.0 * a.score / nullif(a.total_questions,0) AS pct,
                           row_number() OVER (PARTITION BY c.id ORDER BY a.submitted_at DESC, a.id) AS rn
                    FROM quiz_attempts a JOIN quizzes q ON q.id = a.quiz_id
                    LEFT JOIN study_materials m ON q.material_id = m.id
                    LEFT JOIN documents d ON q.document_id = d.id
                    JOIN courses c ON c.id = coalesce(q.course_id, m.course_id, d.course_id)
                    WHERE a.user_id = ? AND c.user_id = ? AND a.status = 'COMPLETED'
                )
                SELECT id, count(*), avg(pct), max(submitted_at), max(title) FILTER (WHERE rn = 1)
                FROM attempts GROUP BY id ORDER BY max(submitted_at) DESC
                """, (row, n) -> new Progress(row.getObject(1, UUID.class), row.getLong(2),
                row.getDouble(3), row.getObject(4, OffsetDateTime.class), row.getString(5)), userId, userId);
    }
}
