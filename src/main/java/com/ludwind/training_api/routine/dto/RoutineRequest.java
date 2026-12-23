package com.ludwind.training_api.routine.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.*;
import java.time.DayOfWeek;
import java.util.List;
import java.util.Set;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RoutineRequest {
    @NotNull
    @Size(min = 1, max = 100, message = "Name must be at most 100 characters long")
    private String name;

    @NotNull
    @Size(min = 1, max = 100, message = "Description must be at most 100 characters long")
    private String description;

    @Min(value = 1, message = "Estimated time must be at least 1")
    @Max(value = 99999, message = "Estimated time must be at most 99999")
    private int estimatedTime;

    @NotNull
    private Set<DayOfWeek> days;

    @NotNull
    @Valid
    private List<RoutineExerciseRequest> exercises;
}
