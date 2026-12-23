package com.ludwind.training_api.routine.mapper;

import java.util.List;

import org.springframework.stereotype.Component;

import com.ludwind.training_api.routine.dto.RoutineExerciseRequest;
import com.ludwind.training_api.routine.dto.RoutineExerciseResponse;
import com.ludwind.training_api.routine.dto.RoutineRequest;
import com.ludwind.training_api.routine.dto.RoutineResponse;
import com.ludwind.training_api.routine.dto.SetPrescriptionSegmentRequest;
import com.ludwind.training_api.routine.dto.SetPrescriptionSegmentResponse;
import com.ludwind.training_api.routine.entity.Routine;
import com.ludwind.training_api.routine.entity.RoutineExercise;
import com.ludwind.training_api.routine.entity.SetPrescriptionSegment;
import com.ludwind.training_api.routine.entity.SetTechnique;

@Component
public class RoutineMapper {
    public Routine toEntity(RoutineRequest request) {
        Routine routine = new Routine();
        routine.setName(request.getName());
        routine.setDescription(request.getDescription());
        routine.setEstimatedTime(request.getEstimatedTime());
        routine.setDays(request.getDays());

        List<RoutineExercise> exercises = request.getExercises().stream()
                .map(this::toEntity)
                .toList();
        exercises.forEach(exercise -> exercise.setRoutine(routine));
        routine.setExercises(exercises);

        return routine;
    }

    public RoutineResponse toResponse(Routine routine) {
        RoutineResponse response = new RoutineResponse();
        response.setId(routine.getId());
        response.setName(routine.getName());
        response.setDescription(routine.getDescription());
        response.setEstimatedTime(routine.getEstimatedTime());
        response.setDays(routine.getDays());

        List<RoutineExerciseResponse> exerciseResponses = routine.getExercises().stream()
                .map(this::toResponse)
                .toList();
        response.setExercises(exerciseResponses);

        return response;
    }

    public RoutineExercise toEntity(RoutineExerciseRequest request) {
        RoutineExercise exercise = new RoutineExercise();
        exercise.setWgerExerciseId(request.getWgerExerciseId());
        exercise.setName(request.getName());
        exercise.setSets(request.getSets());
        exercise.setReps(request.getReps());
        exercise.setRestTime(request.getRestTime());
        exercise.setDescription(request.getDescription());
        exercise.setRir(request.getRir());
        exercise.setTechnique(request.getTechnique() == null
                ? SetTechnique.STRAIGHT_SETS : request.getTechnique());
        exercise.setTechniqueParams(request.getTechniqueParams());
        exercise.setGroupId(request.getGroupId());
        exercise.setGroupOrder(request.getGroupOrder());
        List<SetPrescriptionSegment> segments = request.getSegments() == null
                ? List.of()
                : request.getSegments().stream()
                        .map(segmentRequest -> toEntity(segmentRequest, exercise))
                        .toList();
        exercise.setSegments(segments);
        return exercise;
    }

    private SetPrescriptionSegment toEntity(
            SetPrescriptionSegmentRequest request,
            RoutineExercise exercise) {
        SetPrescriptionSegment segment = new SetPrescriptionSegment();
        segment.setSegmentOrder(request.getSegmentOrder());
        segment.setSetCount(request.getSetCount());
        segment.setReps(request.getReps());
        segment.setLoadPercent(request.getLoadPercent());
        segment.setRir(request.getRir());
        segment.setRestSeconds(request.getRestSeconds());
        segment.setRoutineExercise(exercise);
        return segment;
    }

    public RoutineExerciseResponse toResponse(RoutineExercise exercise) {
        RoutineExerciseResponse response = new RoutineExerciseResponse();
        response.setId(exercise.getId());
        response.setWgerExerciseId(exercise.getWgerExerciseId());
        response.setName(exercise.getName());
        response.setSets(exercise.getSets());
        response.setReps(exercise.getReps());
        response.setRestTime(exercise.getRestTime());
        response.setDescription(exercise.getDescription());
        response.setRir(exercise.getRir());
        response.setTechnique(exercise.getTechnique() == null
                ? SetTechnique.STRAIGHT_SETS : exercise.getTechnique());
        response.setTechniqueParams(exercise.getTechniqueParams());
        response.setGroupId(exercise.getGroupId());
        response.setGroupOrder(exercise.getGroupOrder());
        response.setSegments(exercise.getSegments() == null
                ? List.of()
                : exercise.getSegments().stream()
                        .sorted(java.util.Comparator.comparingInt(SetPrescriptionSegment::getSegmentOrder))
                        .map(segment -> new SetPrescriptionSegmentResponse(
                                segment.getSegmentOrder(),
                                segment.getSetCount(),
                                segment.getReps(),
                                segment.getLoadPercent(),
                                segment.getRir(),
                                segment.getRestSeconds()))
                        .toList());
        return response;
    }
}
