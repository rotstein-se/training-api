package com.ludwind.training_api.routine.dto;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Set;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RoutinePatchRequest {
    @Size(min = 1, max = 100)
    private String name;

    @Size(min = 1, max = 100)
    private String description;

    @Min(1)
    @Max(99999)
    private Integer estimatedTime;

    private Set<DayOfWeek> days;

    @Valid
    private List<RoutineExerciseRequest> exercises;
}
