package com.ludwind.training_api.routine.dto;

import java.util.List;
import lombok.*;
import com.ludwind.training_api.routine.entity.SetTechnique;

@Getter 
@Setter
@NoArgsConstructor 
@AllArgsConstructor
public class RoutineExerciseResponse {
    private Long id;
    private Long wgerExerciseId;
    private String name;
    private int sets;
    private int reps;
    private int restTime;
    private String description;
    private int rir;
    private SetTechnique technique;
    private String techniqueParams;
    private String groupId;
    private Integer groupOrder;
    private List<SetPrescriptionSegmentResponse> segments;
}
