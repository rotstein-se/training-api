package com.ludwind.training_api.user.entity;

import java.time.DayOfWeek;
import java.util.HashSet;
import java.util.Set;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TrainingProfile {
    @Id
    @GeneratedValue
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "user_account_id", unique = true)
    private UserAccount account;

    @Enumerated(EnumType.STRING)
    private TrainingGoal goal;

    @Enumerated(EnumType.STRING)
    private ExperienceLevel experience;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "profile_equipment", joinColumns = @JoinColumn(name = "profile_id"))
    @Column(name = "equipment")
    @Enumerated(EnumType.STRING)
    private Set<Equipment> equipment = new HashSet<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "profile_weekdays", joinColumns = @JoinColumn(name = "profile_id"))
    @Column(name = "weekday")
    @Enumerated(EnumType.STRING)
    private Set<DayOfWeek> availableWeekdays = new HashSet<>();

    private Integer sessionDurationMinutes;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "profile_priority_muscles", joinColumns = @JoinColumn(name = "profile_id"))
    @Column(name = "muscle")
    @Enumerated(EnumType.STRING)
    private Set<PriorityMuscle> priorityMuscles = new HashSet<>();

    public enum TrainingGoal {
        STRENGTH, HYPERTROPHY, GENERAL_FITNESS, ENDURANCE
    }

    public enum ExperienceLevel {
        BEGINNER, INTERMEDIATE, ADVANCED
    }

    public enum Equipment {
        BARBELL, DUMBBELL, MACHINE, CABLE, KETTLEBELL, BODYWEIGHT, RESISTANCE_BAND
    }

    public enum PriorityMuscle {
        CHEST, BACK, SHOULDERS, ARMS, LEGS, GLUTES, CALVES, ABS
    }
}
