package com.ludwind.training_api.routine.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SetPrescriptionSegment {
    @Id
    @GeneratedValue
    private Long id;

    @Min(1)
    @Max(20)
    private int segmentOrder;

    @Min(1)
    @Max(20)
    private int setCount;

    @Min(1)
    @Max(100)
    private int reps;

    @DecimalMin("1.0")
    @DecimalMax("200.0")
    private Double loadPercent;

    @Min(0)
    @Max(10)
    private int rir;

    @Min(0)
    private int restSeconds;

    @ManyToOne
    @JoinColumn(name = "routine_exercise_id")
    private RoutineExercise routineExercise;
}
