package com.ludwind.training_api.training.mapper;

import java.util.List;

import org.springframework.stereotype.Component;

import com.ludwind.training_api.training.dto.TrainingRequest;
import com.ludwind.training_api.training.dto.TrainingResponse;
import com.ludwind.training_api.training.dto.TrainingSetRequest;
import com.ludwind.training_api.training.dto.TrainingSetResponse;
import com.ludwind.training_api.training.entity.Training;
import com.ludwind.training_api.training.entity.TrainingSet;
import com.ludwind.training_api.routine.entity.SetTechnique;

@Component
public class TrainingMapper {

    public Training toEntity(TrainingRequest request) {
        Training training = new Training();
        training.setRoutineId(request.getRoutineId());
        training.setDate(request.getDate());
        training.setReadinessScore(request.getReadinessScore());
        training.setFatigueScore(request.getFatigueScore());
        training.setDeload(request.isDeload());

        List<TrainingSet> sets = request.getSets().stream()
                .map(this::toEntity)
                .toList();
        sets.forEach(set -> set.setTraining(training));
        training.setSets(sets);

        return training;
    }

    public TrainingResponse toResponse(Training training) {
        TrainingResponse response = new TrainingResponse();
        response.setId(training.getId());
        response.setRoutineId(training.getRoutineId());
        response.setDate(training.getDate());
        response.setReadinessScore(training.getReadinessScore());
        response.setFatigueScore(training.getFatigueScore());
        response.setDeload(training.isDeload());

        List<TrainingSetResponse> setResponses = training.getSets().stream()
                .map(this::toResponse)
                .toList();
        response.setSets(setResponses);

        return response;
    }

    public TrainingSet toEntity(TrainingSetRequest request) {
        TrainingSet set = new TrainingSet();
        set.setWgerExerciseId(request.getWgerExerciseId());
        set.setName(request.getName());
        set.setSetNumber(request.getSetNumber());
        set.setLoadKg(request.getLoadKg());
        set.setReps(request.getReps());
        set.setRir(request.getRir());
        set.setRestSeconds(request.getRestSeconds());
        set.setTechnique(request.getTechnique() == null
                ? SetTechnique.STRAIGHT_SETS : request.getTechnique());
        set.setTechniqueParams(request.getTechniqueParams());
        set.setGroupId(request.getGroupId());
        set.setGroupOrder(request.getGroupOrder());
        set.setSegmentOrder(request.getSegmentOrder());
        return set;
    }

    private TrainingSetResponse toResponse(TrainingSet set) {
        TrainingSetResponse response = new TrainingSetResponse();
        response.setId(set.getId());
        response.setWgerExerciseId(set.getWgerExerciseId());
        response.setLoadKg(set.getLoadKg());
        response.setReps(set.getReps());
        response.setRir(set.getRir());
        response.setRestSeconds(set.getRestSeconds());
        response.setSetNumber(set.getSetNumber());
        response.setName(set.getName());
        response.setTechnique(set.getTechnique() == null
                ? SetTechnique.STRAIGHT_SETS : set.getTechnique());
        response.setTechniqueParams(set.getTechniqueParams());
        response.setGroupId(set.getGroupId());
        response.setGroupOrder(set.getGroupOrder());
        response.setSegmentOrder(set.getSegmentOrder());
        return response;
    }
}
