package com.ludwind.training_api.progression.service;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.ludwind.training_api.progression.dto.EstimatedOneRepMaxResponse;
import com.ludwind.training_api.progression.dto.ProgressionSuggestionResponse;
import com.ludwind.training_api.routine.entity.Routine;
import com.ludwind.training_api.routine.entity.RoutineExercise;
import com.ludwind.training_api.routine.entity.SetTechnique;
import com.ludwind.training_api.routine.repository.RoutineRepository;
import com.ludwind.training_api.training.entity.TrainingSet;
import com.ludwind.training_api.training.repository.TrainingSetRepository;

@Service
public class ProgressionService {
    private final TrainingSetRepository trainingSetRepository;
    private final RoutineRepository routineRepository;

    public ProgressionService(TrainingSetRepository trainingSetRepository, RoutineRepository routineRepository) {
        this.trainingSetRepository = trainingSetRepository;
        this.routineRepository = routineRepository;
    }

    public EstimatedOneRepMaxResponse getEstimatedOneRepMax(Long wgerExerciseId) {
        List<TrainingSet> sets = trainingSetRepository.findByWgerExerciseId(wgerExerciseId).stream()
                .filter(this::isComparable)
                .toList();

        TrainingSet best = sets.stream()
                .max(Comparator.comparingDouble(this::epley))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No training history for exercise " + wgerExerciseId));

        return new EstimatedOneRepMaxResponse(wgerExerciseId, epley(best), best.getLoadKg(), best.getReps());
    }

    public EstimatedOneRepMaxResponse getEstimatedOneRepMax(
            Long wgerExerciseId, Long ownerId) {
        List<TrainingSet> sets = trainingSetRepository
                .findByWgerExerciseIdAndTrainingOwnerId(wgerExerciseId, ownerId).stream()
                .filter(this::isComparable)
                .toList();
        TrainingSet best = sets.stream()
                .max(Comparator.comparingDouble(this::epley))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No training history for exercise " + wgerExerciseId));
        return new EstimatedOneRepMaxResponse(
                wgerExerciseId, epley(best), best.getLoadKg(), best.getReps());
    }

    private Double epley(TrainingSet set) {
        double value = set.getLoadKg() * (1 + set.getReps() / 30.0);
        return Math.round(value * 10.0) / 10.0;
    }

    @Transactional(readOnly = true)
    public ProgressionSuggestionResponse getSuggestion(Long wgerExerciseId, Long routineId) {
        List<TrainingSet> sets = trainingSetRepository.findByWgerExerciseIdOrderByTrainingDateDesc(wgerExerciseId);

        if (sets.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "No training history for exercise " + wgerExerciseId);
        }

        Long lastTrainingId = sets.get(0).getTraining().getId();

        Routine routine = routineRepository.findById(routineId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Routine not found: " + routineId));

        List<TrainingSet> lastSets = sets.stream()
                .filter(set -> set.getTraining().getId().equals(lastTrainingId))
                .toList();

        RoutineExercise prescribed = routine.getExercises().stream()
                .filter(exercise -> Objects.equals(exercise.getWgerExerciseId(), wgerExerciseId))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Exercise " + wgerExerciseId + " not found in routine " + routineId));
        return suggest(wgerExerciseId, routineId, prescribed, lastSets);
    }

    @Transactional(readOnly = true)
    public ProgressionSuggestionResponse getSuggestion(
            Long wgerExerciseId, Long routineId, Long ownerId) {
        Routine routine = routineRepository.findByIdAndOwnerId(routineId, ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Routine not found: " + routineId));
        List<TrainingSet> sets = trainingSetRepository
                .findByWgerExerciseIdAndTrainingOwnerIdOrderByTrainingDateDesc(
                        wgerExerciseId, ownerId);
        if (sets.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "No training history for exercise " + wgerExerciseId);
        }

        Long lastTrainingId = sets.get(0).getTraining().getId();
        List<TrainingSet> lastSets = sets.stream()
                .filter(set -> set.getTraining().getId().equals(lastTrainingId))
                .toList();
        RoutineExercise prescribed = routine.getExercises().stream()
                .filter(exercise -> Objects.equals(exercise.getWgerExerciseId(), wgerExerciseId))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Exercise " + wgerExerciseId + " not found in routine " + routineId));
        return suggest(wgerExerciseId, routineId, prescribed, lastSets);
    }

    private ProgressionSuggestionResponse suggest(
            Long wgerExerciseId,
            Long routineId,
            RoutineExercise prescribed,
            List<TrainingSet> lastSets) {
        int targetReps = prescribed.getReps();
        int targetRir = prescribed.getRir();
        SetTechnique prescribedTechnique = prescribed.getTechnique() == null
                ? SetTechnique.STRAIGHT_SETS : prescribed.getTechnique();
        double lastLoad = lastSets.stream()
                .max(Comparator.comparingInt(TrainingSet::getSetNumber))
                .orElseThrow()
                .getLoadKg();

        boolean techniqueMatched = lastSets.stream()
                .allMatch(set -> normalizeTechnique(set.getTechnique()) == prescribedTechnique);

        if (!techniqueMatched) {
            return new ProgressionSuggestionResponse(
                    wgerExerciseId,
                    lastLoad,
                    targetReps,
                    lastLoad,
                    "Logged technique differs from " + prescribedTechnique
                            + "; repeat load and compare only equivalent work",
                    prescribedTechnique,
                    false,
                    "HOLD_LOAD");
        }

        if (isSafetyHeldTechnique(prescribedTechnique)) {
            return new ProgressionSuggestionResponse(
                    wgerExerciseId,
                    lastLoad,
                    targetReps,
                    lastLoad,
                    prescribedTechnique + " is a safety-sensitive technique; hold load and review technique quality",
                    prescribedTechnique,
                    true,
                    "SAFETY_HOLD");
        }

        if (isGroupingTechnique(prescribedTechnique)
                || prescribedTechnique == SetTechnique.CIRCUIT
                || prescribedTechnique == SetTechnique.EMOM
                || prescribedTechnique == SetTechnique.AMRAP) {
            return new ProgressionSuggestionResponse(
                    wgerExerciseId,
                    lastLoad,
                    targetReps,
                    lastLoad,
                    "Grouping/time-domain technique requires technique-specific progression; repeat load",
                    prescribedTechnique,
                    true,
                    "TECHNIQUE_SPECIFIC");
        }

        boolean allHit = lastSets.stream().allMatch(set ->
                set.getReps() >= targetReps && set.getRir() >= targetRir);
        double suggestedLoad = allHit ? lastLoad + 2.5 : lastLoad;
        String reason = allHit
                ? "All sets met " + targetReps + " reps and RIR " + targetRir
                        + "; add 2.5 kg"
                : "Not all sets met " + targetReps + " reps and RIR " + targetRir
                        + "; repeat the load";

        return new ProgressionSuggestionResponse(
                wgerExerciseId,
                suggestedLoad,
                targetReps,
                lastLoad,
                reason,
                prescribedTechnique,
                true,
                prescribedTechnique == SetTechnique.STRAIGHT_SETS
                        ? "DIRECT_LOAD" : "EQUIVALENT_TECHNIQUE");
    }

    private boolean isComparable(TrainingSet set) {
        SetTechnique technique = set.getTechnique();
        return technique == null || technique == SetTechnique.STRAIGHT_SETS;
    }

    private SetTechnique normalizeTechnique(SetTechnique technique) {
        return technique == null ? SetTechnique.STRAIGHT_SETS : technique;
    }

    private boolean isSafetyHeldTechnique(SetTechnique technique) {
        return technique == SetTechnique.NEGATIVES
                || technique == SetTechnique.FORCED_REPS
                || technique == SetTechnique.CHEAT_REPS
                || technique == SetTechnique.BLOOD_FLOW_RESTRICTION;
    }

    private boolean isGroupingTechnique(SetTechnique technique) {
        return technique == SetTechnique.SUPERSET_ANTAGONIST
                || technique == SetTechnique.SUPERSET_SAME_MUSCLE
                || technique == SetTechnique.TRI_SET
                || technique == SetTechnique.GIANT_SET
                || technique == SetTechnique.PRE_EXHAUSTION
                || technique == SetTechnique.POST_EXHAUSTION;
    }
}
