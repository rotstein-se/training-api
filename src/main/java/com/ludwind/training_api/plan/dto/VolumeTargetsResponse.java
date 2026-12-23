package com.ludwind.training_api.plan.dto;

import java.util.Map;

public record VolumeTargetsResponse(
        int blockWeeks,
        Map<String, Integer> weeklyVolumeTargets,
        int maxHardSetsPerMusclePerWeek) {
}
