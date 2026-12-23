package com.ludwind.training_api.training.dto;

import lombok.*;
import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TrainingResponse {
    private Long id;
    private Long routineId;
    private LocalDate date;
    private List<TrainingSetResponse> sets;
    private Integer readinessScore;
    private Integer fatigueScore;
    private boolean deload;
}