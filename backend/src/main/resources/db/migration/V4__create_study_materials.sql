
CREATE TABLE study_materials (
                                 id UUID PRIMARY KEY,
                                 course_id UUID NOT NULL,
                                 title VARCHAR(255) NOT NULL,
                                 content TEXT NOT NULL,
                                 created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                 updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                 CONSTRAINT fk_study_materials_course
                                     FOREIGN KEY (course_id)
                                         REFERENCES courses(id)
                                         ON DELETE CASCADE
);

CREATE INDEX idx_study_materials_course_id
    ON study_materials(course_id);
