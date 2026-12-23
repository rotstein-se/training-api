package com.ludwind.training_api.template.service;

import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.ludwind.training_api.exercise.dto.ExerciseResponse;
import com.ludwind.training_api.exercise.service.WgerClientService;
import com.ludwind.training_api.routine.dto.RoutineExerciseRequest;
import com.ludwind.training_api.routine.dto.RoutineRequest;
import com.ludwind.training_api.routine.dto.RoutineResponse;
import com.ludwind.training_api.routine.service.RoutineService;
import com.ludwind.training_api.template.dto.TemplateApplyRequest;
import com.ludwind.training_api.template.dto.TemplateDayResponse;
import com.ludwind.training_api.template.dto.TemplateResponse;
import com.ludwind.training_api.template.dto.TemplateSlotResponse;

@Service
public class TemplateService {
    private static final int ESTIMATED_TIME_SECONDS = 3600;

    private static final List<TemplateResponse> TEMPLATES = List.of(
            new TemplateResponse("PPL", List.of(
                    new TemplateDayResponse("Push", List.of(
                            slot("Chest"), slot("Chest"), slot("Shoulders"), slot("Arms"))),
                    new TemplateDayResponse("Pull", List.of(
                            slot("Back"), slot("Back"), slot("Arms"))),
                    new TemplateDayResponse("Legs", List.of(
                            slot("Legs"), slot("Legs"), slot("Calves"))))));

    private final WgerClientService wgerClientService;
    private final RoutineService routineService;

    public TemplateService(WgerClientService wgerClientService, RoutineService routineService) {
        this.wgerClientService = wgerClientService;
        this.routineService = routineService;
    }

    public List<TemplateResponse> getTemplates() {
        return TEMPLATES;
    }

    @Transactional
    public List<RoutineResponse> applyTemplate(String name, TemplateApplyRequest request) {
        return applyTemplate(name, request, null);
    }

    @Transactional
    public List<RoutineResponse> applyTemplate(
            String name, TemplateApplyRequest request, Long ownerId) {
        TemplateResponse template = TEMPLATES.stream()
                .filter(candidate -> candidate.name().equalsIgnoreCase(name.trim()))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Template not found: " + name));

        List<DayOfWeek> availableDays = request.getDays();
        if (new HashSet<>(availableDays).size() != availableDays.size()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Available days must not contain duplicates");
        }

        Set<Long> usedExerciseIds = new HashSet<>();
        List<RoutineRequest> routineRequests = new ArrayList<>();
        for (int i = 0; i < availableDays.size(); i++) {
            TemplateDayResponse templateDay = template.days().get(i % template.days().size());
            DayOfWeek weekday = availableDays.get(i);
            List<RoutineExerciseRequest> exercises = templateDay.slots().stream()
                    .map(slot -> toRoutineExercise(slot, usedExerciseIds))
                    .toList();

            routineRequests.add(new RoutineRequest(
                    template.name() + " - " + templateDay.name() + " (" + weekday + ")",
                    "Generated from " + template.name() + " template: " + templateDay.name(),
                    ESTIMATED_TIME_SECONDS,
                    Set.of(weekday),
                    exercises));
        }

        if (ownerId == null) {
            return routineRequests.stream()
                    .map(routineService::createRoutine)
                    .toList();
        }
        return routineRequests.stream()
                .map(routineRequest -> routineService.createRoutine(routineRequest, ownerId))
                .toList();
    }

    private RoutineExerciseRequest toRoutineExercise(
            TemplateSlotResponse slot, Set<Long> usedExerciseIds) {
        List<ExerciseResponse> availableExercises = wgerClientService
                .getExercisesByCategory(slot.category())
                .stream()
                .filter(exercise -> !usedExerciseIds.contains(exercise.id()))
                .toList();

        if (availableExercises.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "Not enough distinct exercises in category: " + slot.category());
        }

        ExerciseResponse exercise = availableExercises.get(
                ThreadLocalRandom.current().nextInt(availableExercises.size()));
        usedExerciseIds.add(exercise.id());

        return new RoutineExerciseRequest(
                exercise.id(),
                exercise.name(),
                slot.sets(),
                slot.reps(),
                slot.restTime(),
                slot.category(),
                slot.rir());
    }

    private static TemplateSlotResponse slot(String category) {
        return new TemplateSlotResponse(category, 3, 10, 90, 2);
    }
}
