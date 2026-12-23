package com.ludwind.training_api.plan.dto;

import java.time.LocalDate;
import java.util.Set;

import com.ludwind.training_api.plan.entity.PlanSplit;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class TrainingBlockRequest {
    @Size(min = 1, max = 100)
    private String name;
    private PlanSplit split;

    @Min(4)
    @Max(6)
    private Integer blockWeeks;

    private LocalDate startDate;
    private Set<Long> routineIds;
}
