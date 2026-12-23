package com.ludwind.training_api.routine.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.CascadeType;
import jakarta.persistence.OneToMany;
import java.util.ArrayList;
import java.util.List;

import org.hibernate.annotations.BatchSize;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class RoutineExercise {
    @Id
    @GeneratedValue
    private Long id;

    private Long wgerExerciseId;

    @Size(min = 1, max = 100, message = "Name must be at most 100 characters long")
    @NotNull
    private String name;

    @Max(value = 10, message = "Sets must be at most 10")
    @Min(value = 1, message = "Sets must be at least 1")
    private int sets;

    @Max(value = 100, message = "Reps must be at most 100")
    @Min(value = 1, message = "Reps must be at least 1")
    private int reps;

    @Min(value = 0, message = "Rest time must be at least 0")
    private int restTime; // secs

    @Size(min = 1, max = 100, message = "Description must be at most 100 characters long")
    @NotNull
    private String description;

    @Max(value = 10, message = "RIR must be at most 10")
    @Min(value = 0, message = "RIR must be at least 0")
    private int rir;

    @Enumerated(EnumType.STRING)
    private SetTechnique technique = SetTechnique.STRAIGHT_SETS;

    @Column(columnDefinition = "text")
    private String techniqueParams;

    private String groupId;

    private Integer groupOrder;

    @OneToMany(mappedBy = "routineExercise", cascade = CascadeType.ALL, orphanRemoval = true)
    @BatchSize(size = 50)
    @Valid
    private List<SetPrescriptionSegment> segments = new ArrayList<>();

    @ManyToOne
    @JoinColumn(name = "routine_id")
    private Routine routine;
}
