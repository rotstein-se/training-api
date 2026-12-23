package com.ludwind.training_api.nutrition.dto;

import java.util.List;

import com.ludwind.training_api.nutrition.entity.NutritionProfile.NutritionGoal;

public record NutritionPlanResponse(
        NutritionGoal goal,
        int estimatedDailyCalories,
        int proteinGrams,
        int carbohydrateGrams,
        int fatGrams,
        List<MealAlternative> mealAlternatives,
        String adjustmentGuidance,
        String safetyNotice) {
    public record MealAlternative(String meal, String primaryOption, List<String> alternatives) {}
}
