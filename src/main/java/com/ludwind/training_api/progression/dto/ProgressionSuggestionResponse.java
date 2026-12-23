package com.ludwind.training_api.progression.dto;

import com.ludwind.training_api.routine.entity.SetTechnique;

public record ProgressionSuggestionResponse(
        Long wgerExerciseId,
        double suggestedLoadKg,
        int targetReps,
        double lastLoadKg,
        String reason,
        SetTechnique prescribedTechnique,
        boolean techniqueMatched,
        String progressionMode) {

    public ProgressionSuggestionResponse(
            Long wgerExerciseId,
            double suggestedLoadKg,
            int targetReps,
            double lastLoadKg,
            String reason) {
        this(wgerExerciseId, suggestedLoadKg, targetReps, lastLoadKg, reason,
                SetTechnique.STRAIGHT_SETS, true, "DIRECT_LOAD");
    }
}