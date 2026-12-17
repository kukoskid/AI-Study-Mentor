
package com.aistudymentor.backend.repository;

import com.aistudymentor.backend.entity.Question;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface QuestionRepository
        extends JpaRepository<Question, UUID> {

    List<Question> findByQuizIdOrderByQuestionIndexAsc(
            UUID quizId
    );
}
