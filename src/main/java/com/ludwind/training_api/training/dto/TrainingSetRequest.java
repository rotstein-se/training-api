package com.ludwind.training_api.training.dto;

import jakarta.validation.constraints.*;
import lombok.*;
import com.ludwind.training_api.routine.entity.SetTechnique;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TrainingSetRequest {
    private Long wgerExerciseId;

    @NotNull
    @Size(min = 1, max = 100)
    private String name;

    @Min(1)
    @Max(20)
    private int setNumber;

    @DecimalMin("0.0")
    private double loadKg;

    @Min(1)
    @Max(100)
    private int reps;

    @Min(0)
    @Max(10)
    private int rir;

    @Min(0)
    private int restSeconds;
    private SetTechnique technique = SetTechnique.STRAIGHT_SETS;
    @Size(max = 2000)
    private String techniqueParams;
    @Size(max = 100)
    private String groupId;
    @Min(1)
    @Max(100)
    private Integer groupOrder;

    @Min(1)
    @Max(20)
    private Integer segmentOrder;
}