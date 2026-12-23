package com.ludwind.training_api.plan.dto;

import java.time.LocalDate;
import java.util.Set;

import com.ludwind.training_api.plan.entity.PlanSplit;
import com.ludwind.training_api.plan.entity.TrainingBlock.BlockStatus;

public record TrainingBlockResponse(
        Long id,
        String name,
        PlanSplit split,
        int blockWeeks,
        LocalDate startDate,
        LocalDate endDate,
        BlockStatus status,
        String reviewNotes,
        LocalDate reviewedAt,
        Set<Long> routineIds) {
}
