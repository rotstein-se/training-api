package com.ludwind.training_api.user.dto;

import java.time.DayOfWeek;
import java.util.Set;

import com.ludwind.training_api.user.entity.TrainingProfile.Equipment;
import com.ludwind.training_api.user.entity.TrainingProfile.ExperienceLevel;
import com.ludwind.training_api.user.entity.TrainingProfile.PriorityMuscle;
import com.ludwind.training_api.user.entity.TrainingProfile.TrainingGoal;

public record TrainingProfileResponse(
        TrainingGoal goal,
        ExperienceLevel experience,
        Set<Equipment> equipment,
        Set<DayOfWeek> availableWeekdays,
        Integer sessionDurationMinutes,
        Set<PriorityMuscle> priorityMuscles) {
}
