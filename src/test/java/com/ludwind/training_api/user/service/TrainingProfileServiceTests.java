package com.ludwind.training_api.user.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.DayOfWeek;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.ludwind.training_api.user.dto.TrainingProfileRequest;
import com.ludwind.training_api.user.dto.TrainingProfileResponse;
import com.ludwind.training_api.user.entity.TrainingProfile.Equipment;
import com.ludwind.training_api.user.entity.TrainingProfile.ExperienceLevel;
import com.ludwind.training_api.user.entity.TrainingProfile.PriorityMuscle;
import com.ludwind.training_api.user.entity.TrainingProfile.TrainingGoal;
import com.ludwind.training_api.user.entity.UserAccount;
import com.ludwind.training_api.user.repository.TrainingProfileRepository;

class TrainingProfileServiceTests {
    @Test
    void patchesAndReturnsAllProfileFields() {
        TrainingProfileRepository repository = mock(TrainingProfileRepository.class);
        UserAccountService accountService = mock(UserAccountService.class);
        TrainingProfileService service = new TrainingProfileService(repository, accountService);
        UserAccount account = new UserAccount();
        account.setUsername("athlete");
        when(accountService.getAccount("athlete")).thenReturn(account);
        when(repository.save(org.mockito.ArgumentMatchers.any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TrainingProfileRequest request = new TrainingProfileRequest();
        request.setGoal(TrainingGoal.HYPERTROPHY);
        request.setExperience(ExperienceLevel.INTERMEDIATE);
        request.setEquipment(Set.of(Equipment.DUMBBELL, Equipment.CABLE));
        request.setAvailableWeekdays(Set.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY));
        request.setSessionDurationMinutes(75);
        request.setPriorityMuscles(Set.of(PriorityMuscle.GLUTES));

        TrainingProfileResponse response = service.patch("athlete", request);

        assertEquals(TrainingGoal.HYPERTROPHY, response.goal());
        assertEquals(ExperienceLevel.INTERMEDIATE, response.experience());
        assertEquals(Set.of(Equipment.DUMBBELL, Equipment.CABLE), response.equipment());
        assertEquals(Set.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), response.availableWeekdays());
        assertEquals(75, response.sessionDurationMinutes());
        assertEquals(Set.of(PriorityMuscle.GLUTES), response.priorityMuscles());
    }
}
