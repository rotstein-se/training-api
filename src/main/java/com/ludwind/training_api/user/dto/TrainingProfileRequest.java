package com.ludwind.training_api.user.dto;

import java.time.DayOfWeek;
import java.util.Set;

import com.ludwind.training_api.user.entity.TrainingProfile.Equipment;
import com.ludwind.training_api.user.entity.TrainingProfile.ExperienceLevel;
import com.ludwind.training_api.user.entity.TrainingProfile.PriorityMuscle;
import com.ludwind.training_api.user.entity.TrainingProfile.TrainingGoal;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TrainingProfileRequest {
    private TrainingGoal goal;
    private ExperienceLevel experience;
    private Set<Equipment> equipment;
    private Set<DayOfWeek> availableWeekdays;

    @Min(15)
    @Max(300)
    private Integer sessionDurationMinutes;

    private Set<PriorityMuscle> priorityMuscles;
}
