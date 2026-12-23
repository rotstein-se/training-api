package com.ludwind.training_api.training.dto;

import lombok.*;
import com.ludwind.training_api.routine.entity.SetTechnique;

@Getter 
@Setter
@NoArgsConstructor 
@AllArgsConstructor
public class TrainingSetResponse {
    private Long id;
    private Long wgerExerciseId;
    private String name;
    private int setNumber;
    private double loadKg;
    private int reps;
    private int rir;
    private int restSeconds;
    private SetTechnique technique;
    private String techniqueParams;
    private String groupId;
    private Integer groupOrder;
    private Integer segmentOrder;
}