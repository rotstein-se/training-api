package com.ludwind.training_api.training.dto;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TrainingPatchRequest {
    private Long routineId;
    private LocalDate date;

    @Valid
    private List<TrainingSetRequest> sets;

    @Min(1)
    @Max(5)
    private Integer readinessScore; // 1 = very low readiness, 5 = fully ready

    @Min(1)
    @Max(5)
    private Integer fatigueScore; // 1 = very fresh, 5 = very fatigued

    private Boolean deload;
}
