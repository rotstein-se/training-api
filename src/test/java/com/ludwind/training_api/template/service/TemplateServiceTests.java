package com.ludwind.training_api.template.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.ludwind.training_api.exercise.dto.ExerciseResponse;
import com.ludwind.training_api.exercise.service.WgerClientService;
import com.ludwind.training_api.routine.dto.RoutineExerciseRequest;
import com.ludwind.training_api.routine.dto.RoutineRequest;
import com.ludwind.training_api.routine.service.RoutineService;
import com.ludwind.training_api.template.dto.TemplateApplyRequest;

class TemplateServiceTests {
    @Test
    void appliesTemplateOnAvailableDaysInCycleWithoutRepeatingExercises() {
        WgerClientService wgerClientService = org.mockito.Mockito.mock(WgerClientService.class);
        RoutineService routineService = org.mockito.Mockito.mock(RoutineService.class);

        for (String category : List.of("Chest", "Shoulders", "Arms", "Back", "Legs", "Calves")) {
            when(wgerClientService.getExercisesByCategory(category))
                    .thenReturn(exercises(category, 5));
        }

        TemplateService service = new TemplateService(wgerClientService, routineService);
        service.applyTemplate("PPL", new TemplateApplyRequest(List.of(
                DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SATURDAY)));

        ArgumentCaptor<RoutineRequest> requestCaptor = ArgumentCaptor.forClass(RoutineRequest.class);
        verify(routineService, times(4)).createRoutine(requestCaptor.capture());
        List<RoutineRequest> createdRoutines = requestCaptor.getAllValues();

        assertEquals(List.of(
                "PPL - Push (MONDAY)",
                "PPL - Pull (TUESDAY)",
                "PPL - Legs (THURSDAY)",
                "PPL - Push (SATURDAY)"),
                createdRoutines.stream().map(RoutineRequest::getName).toList());
        assertEquals(List.of(4, 3, 3, 4),
                createdRoutines.stream().map(routine -> routine.getExercises().size()).toList());
        assertTrue(createdRoutines.stream()
                .flatMap(routine -> routine.getExercises().stream())
                .map(RoutineExerciseRequest::getWgerExerciseId)
                .allMatch(new HashSet<>()::add));
    }

    private List<ExerciseResponse> exercises(String category, int count) {
        List<ExerciseResponse> exercises = new ArrayList<>();
        for (long id = 1; id <= count; id++) {
            exercises.add(new ExerciseResponse(
                    id + category.hashCode() * 100L,
                    category + " exercise " + id,
                    category));
        }
        return exercises;
    }
}
