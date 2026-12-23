package com.ludwind.training_api.training.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TrainingRequest {
    private Long routineId;

    @NotNull
    private LocalDate date;

    @NotNull
    @Valid
    private List<TrainingSetRequest> sets;

    @Min(1)
    @Max(5)
    private Integer readinessScore; // 1 = very low readiness, 5 = fully ready

    @Min(1)
    @Max(5)
    private Integer fatigueScore; // 1 = very fresh, 5 = very fatigued

    private boolean deload;
}