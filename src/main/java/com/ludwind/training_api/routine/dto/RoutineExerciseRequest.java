package com.ludwind.training_api.routine.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import jakarta.validation.Valid;
import java.util.ArrayList;
import java.util.List;

import com.ludwind.training_api.routine.entity.SetTechnique;

@Getter
@Setter
public class RoutineExerciseRequest {
    public RoutineExerciseRequest() {
    }

    public RoutineExerciseRequest(Long wgerExerciseId, String name, int sets, int reps,
            int restTime, String description, int rir) {
        this.wgerExerciseId = wgerExerciseId;
        this.name = name;
        this.sets = sets;
        this.reps = reps;
        this.restTime = restTime;
        this.description = description;
        this.rir = rir;
        this.technique = SetTechnique.STRAIGHT_SETS;
    }

    private Long wgerExerciseId;

    @NotNull
    @Size(min = 1, max = 100, message = "Name must be at most 100 characters long")
    private String name;

    @Min(value = 1, message = "Sets must be at least 1")
    @Max(value = 10, message = "Sets must be at most 10")
    private int sets;

    @Min(value = 1, message = "Reps must be at least 1")
    @Max(value = 100, message = "Reps must be at most 100")
    private int reps;

    @Min(value = 0, message = "Rest time must be at least 0")
    private int restTime;

    @NotNull
    @Size(min = 1, max = 100, message = "Description must be at most 100 characters long")
    private String description;

    @Min(value = 0, message = "RIR must be at least 0")
    @Max(value = 10, message = "RIR must be at most 10")
    private int rir;
    private SetTechnique technique = SetTechnique.STRAIGHT_SETS;

    @Size(max = 2000)
    private String techniqueParams;

    @Size(max = 100)
    private String groupId;

    @Min(1)
    @Max(100)
    private Integer groupOrder;

    @Valid
    @Size(max = 20)
    private List<SetPrescriptionSegmentRequest> segments = new ArrayList<>();
}