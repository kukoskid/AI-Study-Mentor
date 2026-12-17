-- V17: Store the topic tested by each quiz question

ALTER TABLE questions
ADD COLUMN topic_name VARCHAR(255);

CREATE INDEX idx_questions_topic_name
ON questions(topic_name);
