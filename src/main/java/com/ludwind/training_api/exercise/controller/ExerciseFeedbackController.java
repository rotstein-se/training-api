package com.ludwind.training_api.exercise.controller;

import java.security.Principal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ludwind.training_api.exercise.dto.ExerciseFeedbackRequest;
import com.ludwind.training_api.exercise.dto.ExerciseFeedbackResponse;
import com.ludwind.training_api.exercise.service.ExerciseFeedbackService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/exercise-feedback")
public class ExerciseFeedbackController {
    private final ExerciseFeedbackService service;

    public ExerciseFeedbackController(ExerciseFeedbackService service) {
        this.service = service;
    }

    @GetMapping
    public List<ExerciseFeedbackResponse> list(Principal principal) {
        return service.list(principal.getName());
    }

    @PostMapping
    public ResponseEntity<ExerciseFeedbackResponse> upsert(Principal principal,
            @Valid @RequestBody ExerciseFeedbackRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.upsert(principal.getName(), request));
    }

    @DeleteMapping("/{wgerExerciseId}")
    public ResponseEntity<Void> delete(Principal principal,
            @PathVariable("wgerExerciseId") Long wgerExerciseId) {
        service.delete(principal.getName(), wgerExerciseId);
        return ResponseEntity.noContent().build();
    }
}
