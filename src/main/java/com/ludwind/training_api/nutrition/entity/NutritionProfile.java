package com.ludwind.training_api.nutrition.entity;

import java.util.HashSet;
import java.util.Set;

import com.ludwind.training_api.user.entity.UserAccount;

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
public class NutritionProfile {
    @Id
    @GeneratedValue
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "user_account_id", unique = true)
    private UserAccount account;

    private Integer age;
    private Double heightCm;
    private Double weightKg;

    @Enumerated(EnumType.STRING)
    private Sex sex;

    @Enumerated(EnumType.STRING)
    private ActivityLevel activityLevel;

    @Enumerated(EnumType.STRING)
    private NutritionGoal goal;

    @Enumerated(EnumType.STRING)
    private DietPreference dietPreference;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "nutrition_allergies", joinColumns = @JoinColumn(name = "nutrition_profile_id"))
    @Column(name = "allergy")
    @Enumerated(EnumType.STRING)
    private Set<Allergy> allergies = new HashSet<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "nutrition_available_foods", joinColumns = @JoinColumn(name = "nutrition_profile_id"))
    @Column(name = "food")
    private Set<String> availableFoods = new HashSet<>();

    private Boolean pregnant;
    private Boolean eatingDisorderRisk;
    private Boolean medicalNutritionNeeds;

    public enum Sex { FEMALE, MALE, OTHER }
    public enum ActivityLevel { SEDENTARY, LIGHT, MODERATE, ACTIVE, VERY_ACTIVE }
    public enum NutritionGoal { FAT_LOSS, MAINTAIN, RECOMPOSITION, MUSCLE_GAIN }
    public enum DietPreference { OMNIVORE, VEGETARIAN, VEGAN }
    public enum Allergy { MILK, EGGS, FISH, SHELLFISH, PEANUTS, TREE_NUTS, SOY, WHEAT }
}
