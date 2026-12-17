
-- V6: Quiz persistence and assessment attempts

CREATE TABLE quizzes (
                         id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

                         material_id UUID NOT NULL
                             REFERENCES study_materials(id)
                                 ON DELETE CASCADE,

                         title VARCHAR(255) NOT NULL,

                         difficulty VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',

                         created_at TIMESTAMPTZ NOT NULL
                             DEFAULT CURRENT_TIMESTAMP,

                         CONSTRAINT chk_quiz_difficulty
                             CHECK (difficulty IN ('EASY', 'MEDIUM', 'HARD'))
);

CREATE INDEX idx_quizzes_material_id
    ON quizzes(material_id);


CREATE TABLE questions (
                           id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

                           quiz_id UUID NOT NULL
                               REFERENCES quizzes(id)
                                   ON DELETE CASCADE,

                           question_index INTEGER NOT NULL,

                           question_text TEXT NOT NULL,

                           options JSONB NOT NULL,

                           correct_answer_index INTEGER NOT NULL,

                           explanation TEXT NOT NULL,

                           created_at TIMESTAMPTZ NOT NULL
                                               DEFAULT CURRENT_TIMESTAMP,

                           CONSTRAINT uq_question_index
                               UNIQUE (quiz_id, question_index),

                           CONSTRAINT chk_question_index
                               CHECK (question_index >= 0),

                           CONSTRAINT chk_correct_answer_index
                               CHECK (correct_answer_index BETWEEN 0 AND 3),

                           CONSTRAINT chk_question_options
                               CHECK (
                                           jsonb_typeof(options) = 'array'
                                       AND jsonb_array_length(options) = 4
                                   ),

                           CONSTRAINT uq_question_quiz_pair
                               UNIQUE (id, quiz_id)
);

CREATE INDEX idx_questions_quiz_id
    ON questions(quiz_id);


CREATE TABLE quiz_attempts (
                               id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

                               quiz_id UUID NOT NULL
                                   REFERENCES quizzes(id)
                                       ON DELETE CASCADE,

                               user_id UUID NOT NULL
                                   REFERENCES users(id)
                                       ON DELETE CASCADE,

                               status VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS',

                               score INTEGER,

                               total_questions INTEGER,

                               started_at TIMESTAMPTZ NOT NULL
                                   DEFAULT CURRENT_TIMESTAMP,

                               submitted_at TIMESTAMPTZ,

                               CONSTRAINT chk_attempt_status
                                   CHECK (status IN ('IN_PROGRESS', 'COMPLETED')),

                               CONSTRAINT chk_attempt_score
                                   CHECK (
                                           score IS NULL
                                           OR (
                                                   total_questions IS NOT NULL
                                                   AND score >= 0
                                                   AND score <= total_questions
                                               )
                                       ),

                               CONSTRAINT chk_attempt_total
                                   CHECK (
                                           total_questions IS NULL
                                           OR total_questions > 0
                                       ),

                               CONSTRAINT chk_attempt_completion
                                   CHECK (
                                           (
                                                       status = 'IN_PROGRESS'
                                                   AND submitted_at IS NULL
                                                   AND score IS NULL
                                                   AND total_questions IS NULL
                                               )
                                           OR
                                           (
                                                       status = 'COMPLETED'
                                                   AND submitted_at IS NOT NULL
                                                   AND score IS NOT NULL
                                                   AND total_questions IS NOT NULL
                                               )
                                       ),

                               CONSTRAINT uq_attempt_quiz_pair
                                   UNIQUE (id, quiz_id)
);

CREATE INDEX idx_quiz_attempts_user_id
    ON quiz_attempts(user_id);

CREATE INDEX idx_quiz_attempts_quiz_id
    ON quiz_attempts(quiz_id);


CREATE TABLE quiz_answers (
                              id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

                              attempt_id UUID NOT NULL,

                              quiz_id UUID NOT NULL,

                              question_id UUID NOT NULL,

                              selected_answer_index INTEGER NOT NULL,

                              is_correct BOOLEAN NOT NULL,

                              created_at TIMESTAMPTZ NOT NULL
                                                  DEFAULT CURRENT_TIMESTAMP,

                              CONSTRAINT fk_answer_attempt_quiz
                                  FOREIGN KEY (attempt_id, quiz_id)
                                      REFERENCES quiz_attempts(id, quiz_id)
                                      ON DELETE CASCADE,

                              CONSTRAINT fk_answer_question_quiz
                                  FOREIGN KEY (question_id, quiz_id)
                                      REFERENCES questions(id, quiz_id)
                                      ON DELETE CASCADE,

                              CONSTRAINT uq_attempt_question
                                  UNIQUE (attempt_id, question_id),

                              CONSTRAINT chk_selected_answer
                                  CHECK (selected_answer_index BETWEEN 0 AND 3)
);

CREATE INDEX idx_quiz_answers_attempt_id
    ON quiz_answers(attempt_id);

CREATE INDEX idx_quiz_answers_question_id
    ON quiz_answers(question_id);
