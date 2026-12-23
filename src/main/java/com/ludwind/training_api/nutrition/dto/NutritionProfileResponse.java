package com.ludwind.training_api.nutrition.dto;

import java.util.Set;

import com.ludwind.training_api.nutrition.entity.NutritionProfile.ActivityLevel;
import com.ludwind.training_api.nutrition.entity.NutritionProfile.Allergy;
import com.ludwind.training_api.nutrition.entity.NutritionProfile.DietPreference;
import com.ludwind.training_api.nutrition.entity.NutritionProfile.NutritionGoal;
import com.ludwind.training_api.nutrition.entity.NutritionProfile.Sex;

public record NutritionProfileResponse(
        Integer age,
        Double heightCm,
        Double weightKg,
        Sex sex,
        ActivityLevel activityLevel,
        NutritionGoal goal,
        DietPreference dietPreference,
        Set<Allergy> allergies,
        Set<String> availableFoods,
        Boolean pregnant,
        Boolean eatingDisorderRisk,
        Boolean medicalNutritionNeeds) {
}
