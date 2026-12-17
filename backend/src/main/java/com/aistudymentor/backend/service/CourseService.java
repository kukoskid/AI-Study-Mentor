package com.aistudymentor.backend.service;

import com.aistudymentor.backend.dto.course.CourseResponse;
import com.aistudymentor.backend.dto.course.CreateCourseRequest;
import com.aistudymentor.backend.entity.Course;
import com.aistudymentor.backend.entity.User;
import com.aistudymentor.backend.repository.CourseRepository;
import com.aistudymentor.backend.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class CourseService {

    private final CourseRepository courseRepository;
    private final UserRepository userRepository;

    public CourseService(
            CourseRepository courseRepository,
            UserRepository userRepository
    ) {
        this.courseRepository = courseRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public CourseResponse createCourse(
            UUID userId,
            CreateCourseRequest request
    ) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found")
                );

        Course course = new Course();
        course.setTitle(request.title().trim());
        course.setDescription(request.description());
        course.setUser(user);

        Course savedCourse = courseRepository.saveAndFlush(course);

        return toResponse(savedCourse);
    }

    @Transactional(readOnly = true)
    public List<CourseResponse> getCoursesByUser(UUID userId) {

        if (!userRepository.existsById(userId)) {
            throw new IllegalArgumentException("User not found");
        }

        return courseRepository.findByUserId(userId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public CourseResponse update(UUID userId, UUID courseId, CreateCourseRequest request) {
        Course course = courseRepository.findById(courseId)
                .filter(item -> item.getUser().getId().equals(userId))
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND));
        course.setTitle(request.title().trim());
        course.setDescription(request.description());
        return toResponse(course);
    }

    private CourseResponse toResponse(Course course) {

        return new CourseResponse(
                course.getId(),
                course.getTitle(),
                course.getDescription(),
                course.getCreatedAt()
        );
    }
}