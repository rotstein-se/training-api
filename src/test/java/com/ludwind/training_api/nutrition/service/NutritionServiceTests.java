package com.ludwind.training_api.nutrition.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import com.ludwind.training_api.nutrition.dto.NutritionPlanResponse;
import com.ludwind.training_api.nutrition.entity.NutritionProfile.ActivityLevel;
import com.ludwind.training_api.nutrition.entity.NutritionProfile.DietPreference;
import com.ludwind.training_api.nutrition.entity.NutritionProfile.NutritionGoal;
import com.ludwind.training_api.nutrition.entity.NutritionProfile.Sex;
import com.ludwind.training_api.nutrition.repository.NutritionProfileRepository;
import com.ludwind.training_api.user.entity.UserAccount;
import com.ludwind.training_api.user.service.UserAccountService;

class NutritionServiceTests {
    @Test
    void calculatesGoalAwarePlanAndHonorsPreferences() {
        NutritionProfileRepository repository = mock(NutritionProfileRepository.class);
        UserAccountService accountService = mock(UserAccountService.class);
        NutritionService service = new NutritionService(repository, accountService);
        UserAccount account = new UserAccount();
        account.setUsername("athlete");
        when(accountService.getAccount("athlete")).thenReturn(account);
        com.ludwind.training_api.nutrition.entity.NutritionProfile profile =
                new com.ludwind.training_api.nutrition.entity.NutritionProfile();
        profile.setAccount(account);
        profile.setAge(30);
        profile.setHeightCm(175.0);
        profile.setWeightKg(70.0);
        profile.setSex(Sex.MALE);
        profile.setActivityLevel(ActivityLevel.MODERATE);
        profile.setGoal(NutritionGoal.FAT_LOSS);
        profile.setDietPreference(DietPreference.VEGAN);
        profile.setAvailableFoods(java.util.Set.of("rice", "vegetables", "lentils"));
        profile.setAllergies(java.util.Set.of());
        profile.setPregnant(false);
        profile.setEatingDisorderRisk(false);
        profile.setMedicalNutritionNeeds(false);
        when(repository.findByAccount(account)).thenReturn(java.util.Optional.of(profile));

        NutritionPlanResponse response = service.plan("athlete");

        assertEquals(2156, response.estimatedDailyCalories());
        assertEquals(140, response.proteinGrams());
        assertEquals(72, response.fatGrams());
    }

    @Test
    void rejectsMissingRequiredFields() {
        NutritionProfileRepository repository = mock(NutritionProfileRepository.class);
        UserAccountService accountService = mock(UserAccountService.class);
        NutritionService service = new NutritionService(repository, accountService);
        UserAccount account = new UserAccount();
        account.setUsername("athlete");
        when(accountService.getAccount("athlete")).thenReturn(account);
        com.ludwind.training_api.nutrition.entity.NutritionProfile profile =
                new com.ludwind.training_api.nutrition.entity.NutritionProfile();
        profile.setAccount(account);
        when(repository.findByAccount(account)).thenReturn(java.util.Optional.of(profile));

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class, () -> service.plan("athlete"));
        assertEquals("422 UNPROCESSABLE_CONTENT \"Missing nutrition profile field: age\"", error.getMessage());
    }

    @Test
    void rejectsClinicalSafetyRisks() {
        NutritionProfileRepository repository = mock(NutritionProfileRepository.class);
        UserAccountService accountService = mock(UserAccountService.class);
        NutritionService service = new NutritionService(repository, accountService);
        UserAccount account = new UserAccount();
        account.setUsername("athlete");
        when(accountService.getAccount("athlete")).thenReturn(account);
        com.ludwind.training_api.nutrition.entity.NutritionProfile profile =
                new com.ludwind.training_api.nutrition.entity.NutritionProfile();
        profile.setAccount(account);
        profile.setEatingDisorderRisk(true);
        when(repository.findByAccount(account)).thenReturn(java.util.Optional.of(profile));

        assertThrows(ResponseStatusException.class, () -> service.plan("athlete"));
    }
}
