package com.ludwind.training_api.analytics.dto;

import java.time.LocalDate;
import java.util.List;

public record AutoFillResponse(
        Long routineId,
        String routineName,
        LocalDate generatedFor,
        List<AutoFillExerciseResponse> exercises) {
}
