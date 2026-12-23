package com.ludwind.training_api.progression.dto;

public record DeloadRecommendationResponse(
        Long routineId,
        boolean recommended,
        int sessionsAnalyzed,
        String reason,
        Integer suggestedDurationDays,
        Integer volumeReductionPercent,
        Integer targetRir) {
}
