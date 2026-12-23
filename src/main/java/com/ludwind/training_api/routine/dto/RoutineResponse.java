package com.ludwind.training_api.routine.dto;

import lombok.*;
import java.time.DayOfWeek;
import java.util.List;
import java.util.Set;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RoutineResponse {
    private Long id;
    private String name;
    private String description;
    private int estimatedTime;
    private Set<DayOfWeek> days;
    private List<RoutineExerciseResponse> exercises;
}
