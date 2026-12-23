package com.ludwind.training_api.exercise.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.ludwind.training_api.exercise.client.WgerClient;
import com.ludwind.training_api.exercise.dto.ExerciseResponse;
import com.ludwind.training_api.exercise.dto.ExerciseMetadataResponse;
import com.ludwind.training_api.exercise.record.WgerExercise;
import com.ludwind.training_api.exercise.record.WgerTranslation;

@Service
public class WgerClientService {
    private final WgerClient wgerClient;
    private List<WgerExercise> cache;

    public WgerClientService(WgerClient wgerClient) {
        this.wgerClient = wgerClient;
    }

    public List<ExerciseResponse> getExercises(String term) {
        return allExercises().stream()
                .filter(exercise -> englishName(exercise).toLowerCase().contains(term.toLowerCase()))
                .map(exercise -> new ExerciseResponse(
                        exercise.id(),
                        englishName(exercise),
                        exercise.category().name()))
                .toList();
    }

    public List<ExerciseResponse> getExercisesByCategory(String category) {
        return allExercises().stream()
                .filter(exercise -> exercise.category() != null
                        && exercise.category().name().equalsIgnoreCase(category))
                .map(exercise -> new ExerciseResponse(
                        exercise.id(),
                        englishName(exercise),
                        exercise.category().name()))
                .toList();
    }

    public ExerciseMetadataResponse getExerciseMetadata(Long id) {
        WgerExercise exercise = allExercises().stream()
                .filter(item -> item.id().equals(id))
                .findFirst()
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND,
                        "Exercise not found: " + id));
        String category = exercise.category() == null ? "Unknown" : exercise.category().name();
        String name = englishName(exercise);
        return ExerciseMetadataResponse.fromWger(id, name, category);
    }

    private String englishName(WgerExercise exercise) {
        return exercise.translations().stream()
                .filter(t -> t.language() == 2)
                .map(WgerTranslation::name)
                .findFirst()
                .orElse("Unknown");
    }

    private List<WgerExercise> allExercises() {
        return cache == null ? cache = wgerClient.getExercises().results() : cache;
    }
}
