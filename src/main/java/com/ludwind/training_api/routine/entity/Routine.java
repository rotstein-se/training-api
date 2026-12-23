package com.ludwind.training_api.routine.entity;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Set;

import org.hibernate.annotations.BatchSize;

import jakarta.persistence.CascadeType;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class Routine {
    @Id
    @GeneratedValue
    private Long id;

    private Long ownerId;

    @Size(min = 1, max = 100, message = "Name must be at most 100 characters long")
    @NotNull
    private String name;

    @Size(min = 1, max = 100, message = "Description must be at most 100 characters long")
    @NotNull
    private String description;

    @Max(value = 99999, message = "Estimated time must be at most 99999")
    @Min(value = 1, message = "Estimated time must be at least 1")
    private int estimatedTime; // secs

    @ElementCollection
    @Enumerated(EnumType.STRING)
    @NotNull
    private Set<DayOfWeek> days;

    @OneToMany(mappedBy = "routine", cascade = CascadeType.ALL, orphanRemoval = true)
    @BatchSize(size = 50)
    @NotNull
    private List<RoutineExercise> exercises;
}
