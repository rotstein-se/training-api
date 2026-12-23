package com.ludwind.training_api.nutrition.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.ludwind.training_api.nutrition.dto.NutritionPlanResponse;
import com.ludwind.training_api.nutrition.dto.NutritionProfileRequest;
import com.ludwind.training_api.nutrition.dto.NutritionProfileResponse;
import com.ludwind.training_api.nutrition.entity.NutritionProfile;
import com.ludwind.training_api.nutrition.entity.NutritionProfile.ActivityLevel;
import com.ludwind.training_api.nutrition.entity.NutritionProfile.Allergy;
import com.ludwind.training_api.nutrition.entity.NutritionProfile.DietPreference;
import com.ludwind.training_api.nutrition.entity.NutritionProfile.NutritionGoal;
import com.ludwind.training_api.nutrition.entity.NutritionProfile.Sex;
import com.ludwind.training_api.nutrition.repository.NutritionProfileRepository;
import com.ludwind.training_api.user.entity.UserAccount;
import com.ludwind.training_api.user.service.UserAccountService;

@Service
public class NutritionService {
    private final NutritionProfileRepository repository;
    private final UserAccountService accountService;

    public NutritionService(NutritionProfileRepository repository, UserAccountService accountService) {
        this.repository = repository;
        this.accountService = accountService;
    }

    public NutritionProfileResponse get(String username) {
        UserAccount account = accountService.getAccount(username);
        NutritionProfile profile = repository.findByAccount(account)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Nutrition profile not found"));
        return toResponse(profile);
    }

    public NutritionProfileResponse patch(String username, NutritionProfileRequest request) {
        UserAccount account = accountService.getAccount(username);
        NutritionProfile profile = repository.findByAccount(account).orElseGet(() -> newProfile(account));

        if (request.getAge() != null) profile.setAge(request.getAge());
        if (request.getHeightCm() != null) profile.setHeightCm(request.getHeightCm());
        if (request.getWeightKg() != null) profile.setWeightKg(request.getWeightKg());
        if (request.getSex() != null) profile.setSex(request.getSex());
        if (request.getActivityLevel() != null) profile.setActivityLevel(request.getActivityLevel());
        if (request.getGoal() != null) profile.setGoal(request.getGoal());
        if (request.getDietPreference() != null) profile.setDietPreference(request.getDietPreference());
        if (request.getAllergies() != null) profile.setAllergies(new HashSet<>(request.getAllergies()));
        if (request.getAvailableFoods() != null) {
            profile.setAvailableFoods(normalizeFoods(request.getAvailableFoods()));
        }
        if (request.getPregnant() != null) profile.setPregnant(request.getPregnant());
        if (request.getEatingDisorderRisk() != null) profile.setEatingDisorderRisk(request.getEatingDisorderRisk());
        if (request.getMedicalNutritionNeeds() != null) {
            profile.setMedicalNutritionNeeds(request.getMedicalNutritionNeeds());
        }
        return toResponse(repository.save(profile));
    }

    public NutritionPlanResponse plan(String username) {
        UserAccount account = accountService.getAccount(username);
        NutritionProfile profile = repository.findByAccount(account)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Nutrition profile not found"));

        if (profile.getAge() != null && profile.getAge() < 18) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT,
                    "Nutrition planning is not supported for minors; consult a qualified pediatric dietitian.");
        }
        if (Boolean.TRUE.equals(profile.getPregnant()) || Boolean.TRUE.equals(profile.getEatingDisorderRisk())
                || Boolean.TRUE.equals(profile.getMedicalNutritionNeeds())) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT,
                    "Clinical or pregnancy nutrition needs require individualized guidance from a qualified clinician.");
        }

        require(profile.getAge(), "age");
        require(profile.getHeightCm(), "heightCm");
        require(profile.getWeightKg(), "weightKg");
        require(profile.getSex(), "sex");
        require(profile.getActivityLevel(), "activityLevel");
        require(profile.getGoal(), "goal");

        double restingRate = restingRate(profile);
        int maintenance = (int) Math.round(restingRate * activityMultiplier(profile.getActivityLevel()));
        int target = maintenance + goalAdjustment(profile.getGoal());
        int calorieFloor = profile.getSex() == Sex.MALE ? 1500 : 1200;
        target = Math.max(calorieFloor, target);

        double proteinPerKg = proteinPerKg(profile.getGoal());
        int protein = (int) Math.round(profile.getWeightKg() * proteinPerKg);
        int fat = (int) Math.round(target * 0.30 / 9.0);
        int carbohydrate = Math.max(0, (int) Math.round((target - protein * 4.0 - fat * 9.0) / 4.0));

        String safetyNotice = "Estimate only. It is not individualized medical advice.";
        if (profile.getSex() == Sex.OTHER) {
            safetyNotice += " Sex-neutral estimation has reduced precision.";
        }

        String adjustment = switch (profile.getGoal()) {
            case FAT_LOSS -> "Adjust calories by about 100-150 kcal after 2-3 weeks if weekly weight trend is unchanged.";
            case MUSCLE_GAIN -> "Add about 100-150 kcal after 2-3 weeks if weight and performance are not progressing.";
            case MAINTAIN -> "Keep intake stable and adjust only from sustained weekly weight trends.";
            case RECOMPOSITION -> "Use a small deficit and reassess after 3-4 weeks using weight, strength, and measurements.";
        };

        return new NutritionPlanResponse(
                profile.getGoal(),
                target,
                protein,
                carbohydrate,
                fat,
                mealAlternatives(profile),
                adjustment,
                safetyNotice);
    }

    private double restingRate(NutritionProfile profile) {
        double sexOffset = switch (profile.getSex()) {
            case MALE -> 5.0;
            case FEMALE -> -161.0;
            case OTHER -> -78.0;
        };
        return 10.0 * profile.getWeightKg() + 6.25 * profile.getHeightCm()
                - 5.0 * profile.getAge() + sexOffset;
    }

    private double activityMultiplier(ActivityLevel level) {
        return switch (level) {
            case SEDENTARY -> 1.20;
            case LIGHT -> 1.375;
            case MODERATE -> 1.55;
            case ACTIVE -> 1.725;
            case VERY_ACTIVE -> 1.90;
        };
    }

    private int goalAdjustment(NutritionGoal goal) {
        return switch (goal) {
            case FAT_LOSS -> -400;
            case MAINTAIN -> 0;
            case RECOMPOSITION -> -150;
            case MUSCLE_GAIN -> 250;
        };
    }

    private double proteinPerKg(NutritionGoal goal) {
        return switch (goal) {
            case FAT_LOSS -> 2.0;
            case MAINTAIN -> 1.6;
            case RECOMPOSITION -> 1.8;
            case MUSCLE_GAIN -> 1.8;
        };
    }

    private List<NutritionPlanResponse.MealAlternative> mealAlternatives(NutritionProfile profile) {
        DietPreference diet = profile.getDietPreference() == null
                ? DietPreference.OMNIVORE
                : profile.getDietPreference();
        Set<Allergy> allergies = profile.getAllergies() == null
                ? Set.of()
                : profile.getAllergies();
        Set<String> available = profile.getAvailableFoods() == null
                ? Set.of()
                : profile.getAvailableFoods();

        List<String> breakfast = baseOptions(diet, allergies, available,
                List.of("oats + Greek yogurt + fruit", "eggs + toast + fruit", "tofu scramble + toast"),
                Set.of("oats", "yogurt", "fruit", "eggs", "toast", "tofu"));
        List<String> lunch = baseOptions(diet, allergies, available,
                List.of("chicken + rice + vegetables", "lentils + rice + vegetables", "tuna + potatoes + salad"),
                Set.of("chicken", "rice", "vegetables", "lentils", "tuna", "potatoes", "salad"));
        List<String> dinner = baseOptions(diet, allergies, available,
                List.of("fish + potatoes + vegetables", "lean beef + pasta + salad", "tofu + noodles + vegetables"),
                Set.of("fish", "potatoes", "vegetables", "beef", "pasta", "salad", "tofu", "noodles"));
        List<String> snacks = baseOptions(diet, allergies, available,
                List.of("fruit + yogurt", "nuts + fruit", "protein shake", "hummus + vegetables"),
                Set.of("fruit", "yogurt", "nuts", "protein", "hummus", "vegetables"));

        return List.of(
                new NutritionPlanResponse.MealAlternative("breakfast", breakfast.getFirst(), breakfast),
                new NutritionPlanResponse.MealAlternative("lunch", lunch.getFirst(), lunch),
                new NutritionPlanResponse.MealAlternative("dinner", dinner.getFirst(), dinner),
                new NutritionPlanResponse.MealAlternative("snack", snacks.getFirst(), snacks));
    }

    private List<String> baseOptions(DietPreference diet, Set<Allergy> allergies,
            Set<String> available, List<String> options, Set<String> availabilityLabels) {
        List<String> result = new ArrayList<>();
        for (String option : options) {
            String lower = option.toLowerCase(Locale.ROOT);
            if (diet == DietPreference.VEGAN && containsAny(lower, "chicken", "beef", "fish", "tuna", "eggs", "yogurt")) continue;
            if (diet == DietPreference.VEGETARIAN && containsAny(lower, "chicken", "beef", "fish", "tuna")) continue;
            if (allergies.contains(Allergy.MILK) && lower.contains("yogurt")) continue;
            if (allergies.contains(Allergy.EGGS) && lower.contains("egg")) continue;
            if (allergies.contains(Allergy.FISH) && (lower.contains("fish") || lower.contains("tuna"))) continue;
            if (allergies.contains(Allergy.WHEAT)
                    && (lower.contains("toast") || lower.contains("pasta"))) continue;
            if (allergies.contains(Allergy.SOY) && lower.contains("tofu")) continue;
            if (allergies.contains(Allergy.TREE_NUTS) && lower.contains("nuts")) continue;
            if (!available.isEmpty() && availabilityLabels.stream().noneMatch(label ->
                    available.stream().anyMatch(food -> food.contains(label)))) continue;
            result.add(option);
        }
        if (result.isEmpty()) result.add("Use a simple meal with a protein source, carbohydrate source, fruit or vegetables.");
        return result;
    }

    private boolean containsAny(String value, String... terms) {
        for (String term : terms) {
            if (value.contains(term)) return true;
        }
        return false;
    }

    private Set<String> normalizeFoods(Set<String> foods) {
        Set<String> result = new HashSet<>();
        for (String food : foods) {
            if (food != null && !food.trim().isEmpty()) {
                result.add(food.trim().toLowerCase(Locale.ROOT));
            }
        }
        return result;
    }

    private NutritionProfile newProfile(UserAccount account) {
        NutritionProfile profile = new NutritionProfile();
        profile.setAccount(account);
        profile.setAllergies(new HashSet<>());
        profile.setAvailableFoods(new HashSet<>());
        profile.setPregnant(false);
        profile.setEatingDisorderRisk(false);
        profile.setMedicalNutritionNeeds(false);
        return profile;
    }

    private void require(Object value, String field) {
        if (value == null) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT,
                    "Missing nutrition profile field: " + field);
        }
    }

    private NutritionProfileResponse toResponse(NutritionProfile profile) {
        return new NutritionProfileResponse(
                profile.getAge(),
                profile.getHeightCm(),
                profile.getWeightKg(),
                profile.getSex(),
                profile.getActivityLevel(),
                profile.getGoal(),
                profile.getDietPreference(),
                Set.copyOf(profile.getAllergies()),
                Set.copyOf(profile.getAvailableFoods()),
                profile.getPregnant(),
                profile.getEatingDisorderRisk(),
                profile.getMedicalNutritionNeeds());
    }
}
