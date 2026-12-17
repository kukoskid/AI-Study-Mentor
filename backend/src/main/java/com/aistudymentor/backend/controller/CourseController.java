package com.aistudymentor.backend.controller;

import com.aistudymentor.backend.dto.course.CreateCourseRequest;
import com.aistudymentor.backend.dto.course.CourseResponse;
import com.aistudymentor.backend.service.CourseService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/courses")
public class CourseController {

    private final CourseService courseService;

    public CourseController(CourseService courseService) {
        this.courseService = courseService;
    }

    @GetMapping
    public List<CourseResponse> getMyCourses(
            @AuthenticationPrincipal UUID userId
    ) {
        return courseService.getCoursesByUser(userId);
    }

    @PutMapping("/{courseId}")
    public CourseResponse update(@AuthenticationPrincipal UUID userId,
                                 @PathVariable UUID courseId,
                                 @Valid @RequestBody CreateCourseRequest request) {
        return courseService.update(userId, courseId, request);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CourseResponse createCourse(
            @AuthenticationPrincipal UUID userId,
            @Valid @RequestBody CreateCourseRequest request
    ) {
        return courseService.createCourse(userId, request);
    }
}