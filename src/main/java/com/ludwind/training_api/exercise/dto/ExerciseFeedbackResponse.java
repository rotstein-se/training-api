package com.ludwind.training_api.exercise.dto;

import com.ludwind.training_api.exercise.entity.ExerciseFeedback.FeedbackStatus;

public record ExerciseFeedbackResponse(
        Long id,
        Long wgerExerciseId,
        FeedbackStatus status,
        String note) {
}
