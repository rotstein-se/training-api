package com.ludwind.training_api.analytics.dto;

import java.util.List;

public record AnalyticsOverviewResponse(
        int periodDays,
        int completedSessions,
        int scheduledSessions,
        double adherencePercent,
        Double averageReadiness,
        Double averageFatigue,
        String blockReview,
        List<ExerciseTrendResponse> exerciseTrends,
        int trendDays,
        int comparableSessionLimit,
        List<AnalyticsSegmentResponse> segments) {
}
