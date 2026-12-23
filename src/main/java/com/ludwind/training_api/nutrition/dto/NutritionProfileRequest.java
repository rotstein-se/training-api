package com.ludwind.training_api.nutrition.dto;

import java.util.Set;

import com.ludwind.training_api.nutrition.entity.NutritionProfile.ActivityLevel;
import com.ludwind.training_api.nutrition.entity.NutritionProfile.Allergy;
import com.ludwind.training_api.nutrition.entity.NutritionProfile.DietPreference;
import com.ludwind.training_api.nutrition.entity.NutritionProfile.NutritionGoal;
import com.ludwind.training_api.nutrition.entity.NutritionProfile.Sex;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class NutritionProfileRequest {
    @Min(18)
    @Max(100)
    private Integer age;
    @Min(100)
    @Max(250)
    private Double heightCm;
    @Min(30)
    @Max(300)
    private Double weightKg;
    private Sex sex;
    private ActivityLevel activityLevel;
    private NutritionGoal goal;
    private DietPreference dietPreference;
    private Set<Allergy> allergies;
    private Set<String> availableFoods;
    private Boolean pregnant;
    private Boolean eatingDisorderRisk;
    private Boolean medicalNutritionNeeds;
}
