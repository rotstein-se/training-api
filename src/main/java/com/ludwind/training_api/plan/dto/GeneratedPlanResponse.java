package com.ludwind.training_api.plan.dto;

import java.util.List;
import java.util.Map;

import com.ludwind.training_api.routine.dto.RoutineResponse;
import com.ludwind.training_api.plan.entity.PlanSplit;

public record GeneratedPlanResponse(
        String name,
        PlanSplit split,
        int blockWeeks,
        List<RoutineResponse> routines,
        Map<String, Integer> weeklyVolumeTargets) {
}
