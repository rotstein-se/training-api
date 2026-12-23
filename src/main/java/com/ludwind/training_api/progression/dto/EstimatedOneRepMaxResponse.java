package com.ludwind.training_api.progression.dto;

public record EstimatedOneRepMaxResponse(Long wgerExerciseId, double estimatedOneRepMax, double loadKg, int reps) {
}
