package com.ludwind.training_api.analytics.dto;

import com.ludwind.training_api.routine.entity.SetTechnique;

public record AnalyticsSegmentResponse(
        Long routineId,
        String routineName,
        SetTechnique technique,
        int sessionCount,
        double totalVolumeKg,
        Double averageLoadKg,
        Double averageReps,
        Double changePercent) {
}
