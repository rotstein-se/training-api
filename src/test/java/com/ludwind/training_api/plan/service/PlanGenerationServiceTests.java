package com.ludwind.training_api.plan.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.DayOfWeek;
import java.util.Set;
import java.util.List;
import java.util.ArrayList;
import org.mockito.ArgumentCaptor;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import com.ludwind.training_api.exercise.repository.ExerciseFeedbackRepository;
import com.ludwind.training_api.exercise.service.WgerClientService;
import com.ludwind.training_api.exercise.dto.ExerciseResponse;
import com.ludwind.training_api.plan.dto.VolumeTargetsResponse;
import com.ludwind.training_api.plan.dto.GeneratedPlanResponse;
import com.ludwind.training_api.plan.entity.PlanSplit;
import com.ludwind.training_api.routine.service.RoutineService;
import com.ludwind.training_api.routine.dto.RoutineResponse;
import com.ludwind.training_api.routine.dto.RoutineRequest;
import com.ludwind.training_api.routine.entity.SetTechnique;
import com.ludwind.training_api.user.entity.TrainingProfile;
import com.ludwind.training_api.user.entity.TrainingProfile.ExperienceLevel;
import com.ludwind.training_api.user.entity.TrainingProfile.PriorityMuscle;
import com.ludwind.training_api.user.entity.TrainingProfile.TrainingGoal;
import com.ludwind.training_api.user.service.TrainingProfileService;
import com.ludwind.training_api.user.service.UserAccountService;
import com.ludwind.training_api.user.entity.UserAccount;

class PlanGenerationServiceTests {
    @Test
    void appliesPyramidSegmentsToOnlyOneExercisePerGeneratedSession() {
        TrainingProfileService profileService = mock(TrainingProfileService.class);
        UserAccountService accountService = mock(UserAccountService.class);
        WgerClientService wgerService = mock(WgerClientService.class);
        ExerciseFeedbackRepository feedbackRepository = mock(ExerciseFeedbackRepository.class);
        RoutineService routineService = mock(RoutineService.class);
        PlanGenerationService service = new PlanGenerationService(
                profileService, accountService, wgerService, feedbackRepository, routineService);

        TrainingProfile profile = new TrainingProfile();
        profile.setGoal(TrainingGoal.HYPERTROPHY);
        profile.setExperience(ExperienceLevel.INTERMEDIATE);
        profile.setAvailableWeekdays(Set.of(DayOfWeek.MONDAY));
        profile.setSessionDurationMinutes(60);
        profile.setEquipment(Set.of());
        UserAccount account = new UserAccount();
        account.setId(8L);
        when(profileService.getEntity("athlete")).thenReturn(profile);
        when(accountService.getAccount("athlete")).thenReturn(account);
        when(feedbackRepository.findByAccount(account)).thenReturn(List.of());
        for (String category : List.of("Chest", "Shoulders", "Arms")) {
            when(wgerService.getExercisesByCategory(category)).thenReturn(List.of(
                    new ExerciseResponse(1L + category.hashCode(), category + " 1", category),
                    new ExerciseResponse(2L + category.hashCode(), category + " 2", category),
                    new ExerciseResponse(3L + category.hashCode(), category + " 3", category)));
        }
        when(routineService.createRoutine(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.eq(8L)))
                .thenReturn(new RoutineResponse());

        service.generate("athlete", 4, PlanSplit.PPL, SetTechnique.PYRAMID_ASCENDING);

        ArgumentCaptor<RoutineRequest> captor = ArgumentCaptor.forClass(RoutineRequest.class);
        org.mockito.Mockito.verify(routineService).createRoutine(captor.capture(),
                org.mockito.ArgumentMatchers.eq(8L));
        var exercises = captor.getValue().getExercises();
        assertEquals(4, exercises.size());
        assertTrue(exercises.subList(0, 3).stream()
                .allMatch(exercise -> exercise.getTechnique() == SetTechnique.STRAIGHT_SETS));
        var pyramid = exercises.getLast();
        assertEquals(SetTechnique.PYRAMID_ASCENDING, pyramid.getTechnique());
        assertEquals(3, pyramid.getSegments().size());
        assertEquals(pyramid.getSets(), pyramid.getSegments().stream()
                .mapToInt(segment -> segment.getSetCount()).sum());
    }

    @Test
    void rejectsUnsafeDorianHitForBeginner() {
        TrainingProfileService profileService = mock(TrainingProfileService.class);
        TrainingProfile profile = new TrainingProfile();
        profile.setGoal(TrainingGoal.HYPERTROPHY);
        profile.setExperience(ExperienceLevel.BEGINNER);
        profile.setAvailableWeekdays(Set.of(DayOfWeek.MONDAY));
        profile.setSessionDurationMinutes(60);
        when(profileService.getEntity("athlete")).thenReturn(profile);

        PlanGenerationService service = new PlanGenerationService(
                profileService,
                mock(UserAccountService.class),
                mock(WgerClientService.class),
                mock(ExerciseFeedbackRepository.class),
                mock(RoutineService.class));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.generate("athlete", 4, PlanSplit.DORIAN_YATES_HIT,
                        SetTechnique.STRAIGHT_SETS));

        assertEquals(422, exception.getStatusCode().value());
    }

    @Test
    void rejectsFailureBasedTechniqueForBeginner() {
        TrainingProfileService profileService = mock(TrainingProfileService.class);
        TrainingProfile profile = new TrainingProfile();
        profile.setGoal(TrainingGoal.HYPERTROPHY);
        profile.setExperience(ExperienceLevel.BEGINNER);
        profile.setAvailableWeekdays(Set.of(DayOfWeek.MONDAY));
        profile.setSessionDurationMinutes(60);
        when(profileService.getEntity("athlete")).thenReturn(profile);

        PlanGenerationService service = new PlanGenerationService(
                profileService,
                mock(UserAccountService.class),
                mock(WgerClientService.class),
                mock(ExerciseFeedbackRepository.class),
                mock(RoutineService.class));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.generate("athlete", 4, PlanSplit.PPL,
                        SetTechnique.BLOOD_FLOW_RESTRICTION));

        assertEquals(422, exception.getStatusCode().value());
    }

    @Test
    void generatesCustomPlanWithProfilePriorityAndSafetyCap() {
        TrainingProfileService profileService = mock(TrainingProfileService.class);
        UserAccountService accountService = mock(UserAccountService.class);
        WgerClientService wgerService = mock(WgerClientService.class);
        ExerciseFeedbackRepository feedbackRepository = mock(ExerciseFeedbackRepository.class);
        RoutineService routineService = mock(RoutineService.class);
        PlanGenerationService service = new PlanGenerationService(
                profileService, accountService, wgerService, feedbackRepository, routineService);

        TrainingProfile profile = new TrainingProfile();
        profile.setGoal(TrainingGoal.HYPERTROPHY);
        profile.setExperience(ExperienceLevel.ADVANCED);
        profile.setAvailableWeekdays(Set.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY));
        profile.setSessionDurationMinutes(60);
        profile.setPriorityMuscles(Set.of(PriorityMuscle.GLUTES, PriorityMuscle.CHEST));

        UserAccount account = new UserAccount();
        account.setId(1L);
        account.setUsername("athlete");
        when(profileService.getEntity("athlete")).thenReturn(profile);
        when(accountService.getAccount("athlete")).thenReturn(account);
        when(feedbackRepository.findByAccount(account)).thenReturn(List.of());
        for (String category : List.of("Chest", "Back", "Legs", "Shoulders", "Arms", "Calves", "Abs")) {
            List<ExerciseResponse> exercises = new ArrayList<>();
            for (int id = 1; id <= 5; id++) {
                exercises.add(new ExerciseResponse(
                        (long) category.hashCode() + id,
                        category + " exercise " + id,
                        category));
            }
            when(wgerService.getExercisesByCategory(category)).thenReturn(exercises);
        }
        when(routineService.createRoutine(org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.eq(1L)))
                .thenReturn(new RoutineResponse());

        GeneratedPlanResponse response = service.generate("athlete", 6, PlanSplit.CUSTOM);

        assertEquals(PlanSplit.CUSTOM, response.split());
        assertEquals(2, response.routines().size());
        assertEquals(20, response.weeklyVolumeTargets().get("CHEST"));
        assertEquals(20, response.weeklyVolumeTargets().get("LEGS"));
    }

    @Test
    void addsPriorityVolumeAndReportsIntermediateTarget() {
        TrainingProfileService profileService = mock(TrainingProfileService.class);
        UserAccountService accountService = mock(UserAccountService.class);
        WgerClientService wgerService = mock(WgerClientService.class);
        ExerciseFeedbackRepository feedbackRepository = mock(ExerciseFeedbackRepository.class);
        RoutineService routineService = mock(RoutineService.class);
        PlanGenerationService service = new PlanGenerationService(
                profileService, accountService, wgerService, feedbackRepository, routineService);

        TrainingProfile profile = new TrainingProfile();
        profile.setGoal(TrainingGoal.HYPERTROPHY);
        profile.setExperience(ExperienceLevel.INTERMEDIATE);
        profile.setAvailableWeekdays(Set.of(DayOfWeek.MONDAY));
        profile.setSessionDurationMinutes(60);
        profile.setPriorityMuscles(Set.of(PriorityMuscle.GLUTES));
        when(profileService.getEntity("athlete")).thenReturn(profile);

        VolumeTargetsResponse response = service.volumeTargets("athlete", 4);

        assertEquals(14, response.weeklyVolumeTargets().get("CHEST"));
        assertEquals(18, response.weeklyVolumeTargets().get("LEGS"));
    }

    @Test
    void rejectsBlockLengthOutsideSupportedRange() {
        PlanGenerationService service = new PlanGenerationService(
                mock(TrainingProfileService.class),
                mock(UserAccountService.class),
                mock(WgerClientService.class),
                mock(ExerciseFeedbackRepository.class),
                mock(RoutineService.class));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.volumeTargets("athlete", 3));

        assertEquals(400, exception.getStatusCode().value());
    }
}
