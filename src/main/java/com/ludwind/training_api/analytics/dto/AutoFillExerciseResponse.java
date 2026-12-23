package com.ludwind.training_api.analytics.dto;

import java.util.List;

import com.ludwind.training_api.routine.dto.SetPrescriptionSegmentResponse;
import com.ludwind.training_api.routine.entity.SetTechnique;

public record AutoFillExerciseResponse(
        Long wgerExerciseId,
        String name,
        int sets,
        int targetReps,
        int targetRir,
        SetTechnique technique,
        List<SetPrescriptionSegmentResponse> segments,
        Double lastLoadKg,
        Double suggestedLoadKg,
        String reason) {
}
