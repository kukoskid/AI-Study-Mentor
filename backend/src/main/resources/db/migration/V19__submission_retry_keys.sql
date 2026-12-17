-- Old clients and legacy attempts have no key and can continue to submit.
ALTER TABLE quiz_attempts ADD COLUMN submission_key UUID;
CREATE UNIQUE INDEX uq_submission_retry ON quiz_attempts (user_id, quiz_id, submission_key)
WHERE submission_key IS NOT NULL;
