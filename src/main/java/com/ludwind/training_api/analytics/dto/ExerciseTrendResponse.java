package com.ludwind.training_api.analytics.dto;

public record ExerciseTrendResponse(
        Long wgerExerciseId,
        String exerciseName,
        int comparableSessions,
        Double initialEstimatedOneRepMax,
        Double latestEstimatedOneRepMax,
        Double changePercent,
        boolean plateau) {
}
