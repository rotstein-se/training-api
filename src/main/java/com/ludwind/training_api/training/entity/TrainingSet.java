package com.ludwind.training_api.training.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import com.ludwind.training_api.routine.entity.SetTechnique;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TrainingSet {
    private Long wgerExerciseId;

    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne
    @JoinColumn(name = "training_id")
    private Training training;

    @NotNull
    @Size(min = 1, max = 100)
    private String name;

    @Min(1)
    @Max(20)
    private int setNumber;

    @DecimalMin(value = "0.0")
    private double loadKg;

    @Min(1)
    @Max(100)
    private int reps;

    @Min(0) // 0 means training to failure
    @Max(10)
    private int rir; // Reps in Reserve

    @Min(0)
    private int restSeconds;
    @Enumerated(EnumType.STRING)
    private SetTechnique technique = SetTechnique.STRAIGHT_SETS;
    @Column(columnDefinition = "text")
    private String techniqueParams;
    private String groupId;
    private Integer groupOrder;
    private Integer segmentOrder;
}
