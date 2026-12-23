package com.ludwind.training_api.training.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.ludwind.training_api.training.dto.TrainingPatchRequest;
import com.ludwind.training_api.training.dto.TrainingRequest;
import com.ludwind.training_api.training.dto.TrainingResponse;
import com.ludwind.training_api.training.entity.TrainingSet;
import com.ludwind.training_api.training.entity.Training;
import com.ludwind.training_api.training.mapper.TrainingMapper;
import com.ludwind.training_api.training.repository.TrainingRepository;
import com.ludwind.training_api.routine.repository.RoutineRepository;
import com.ludwind.training_api.routine.entity.Routine;
import com.ludwind.training_api.routine.entity.RoutineExercise;
import com.ludwind.training_api.routine.entity.SetTechnique;
import com.ludwind.training_api.routine.service.TechniqueParameterValidator;
import com.ludwind.training_api.training.dto.TrainingSetRequest;
import java.util.Objects;

@Service
public class TrainingService {
    private final TrainingRepository trainingRepository;
    private final TrainingMapper trainingMapper;
    private final RoutineRepository routineRepository;

    public TrainingService(
            TrainingRepository trainingRepository,
            TrainingMapper trainingMapper,
            RoutineRepository routineRepository) {
        this.trainingRepository = trainingRepository;
        this.trainingMapper = trainingMapper;
        this.routineRepository = routineRepository;
    }

    public TrainingResponse createTraining(TrainingRequest request) {
        validateRoutineId(request.getRoutineId());
        validateSetSegments(request.getSets(), request.getRoutineId(), null);
        Training training = trainingMapper.toEntity(request);
        Training savedTraining = trainingRepository.save(training);
        return trainingMapper.toResponse(savedTraining);
    }

    public TrainingResponse createTraining(TrainingRequest request, Long ownerId) {
        validateRoutineId(request.getRoutineId(), ownerId);
        validateSetSegments(request.getSets(), request.getRoutineId(), ownerId);
        Training training = trainingMapper.toEntity(request);
        training.setOwnerId(ownerId);
        return trainingMapper.toResponse(trainingRepository.save(training));
    }

    public List<TrainingResponse> getAllTrainings() {
        return trainingRepository.findAll().stream()
                .map(trainingMapper::toResponse)
                .toList();
    }

    public List<TrainingResponse> getAllTrainings(Long ownerId) {
        return trainingRepository.findAllByOwnerId(ownerId).stream()
                .map(trainingMapper::toResponse)
                .toList();
    }

    public TrainingResponse getTraining(Long id) {
        Training training = trainingRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Training not found: " + id));
        return trainingMapper.toResponse(training);
    }

    public TrainingResponse getTraining(Long id, Long ownerId) {
        Training training = trainingRepository.findByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Training not found: " + id));
        return trainingMapper.toResponse(training);
    }

    public void deleteTraining(Long id) {
        if (!trainingRepository.existsById(id)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Training not found: " + id);
        }
        trainingRepository.deleteById(id);
    }

    public void deleteTraining(Long id, Long ownerId) {
        if (!trainingRepository.existsByIdAndOwnerId(id, ownerId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Training not found: " + id);
        }
        trainingRepository.deleteById(id);
    }

    public TrainingResponse patchTraining(Long id, TrainingPatchRequest request) {
        Training training = trainingRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Training not found: " + id));
        if (request.getSets() != null) {
            Long routineId = request.getRoutineId() == null
                    ? training.getRoutineId() : request.getRoutineId();
            validateSetSegments(request.getSets(), routineId, null);
        }

        if (request.getRoutineId() != null) {
            validateRoutineId(request.getRoutineId());
            training.setRoutineId(request.getRoutineId());
        }
        if (request.getDate() != null)
            training.setDate(request.getDate());
        if (request.getReadinessScore() != null)
            training.setReadinessScore(request.getReadinessScore());
        if (request.getFatigueScore() != null)
            training.setFatigueScore(request.getFatigueScore());
        if (request.getDeload() != null)
            training.setDeload(request.getDeload());

        if (request.getSets() != null) {
            training.getSets().clear();
            request.getSets().forEach(setRequest -> {
                TrainingSet set = trainingMapper.toEntity(setRequest);
                set.setTraining(training);
                training.getSets().add(set);
            });
        }

        return trainingMapper.toResponse(trainingRepository.save(training));
    }

    public TrainingResponse patchTraining(Long id, TrainingPatchRequest request, Long ownerId) {
        Training training = trainingRepository.findByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Training not found: " + id));
        if (request.getSets() != null) {
            Long routineId = request.getRoutineId() == null
                    ? training.getRoutineId() : request.getRoutineId();
            validateSetSegments(request.getSets(), routineId, ownerId);
        }

        if (request.getRoutineId() != null) {
            validateRoutineId(request.getRoutineId(), ownerId);
            training.setRoutineId(request.getRoutineId());
        }
        if (request.getDate() != null)
            training.setDate(request.getDate());
        if (request.getReadinessScore() != null)
            training.setReadinessScore(request.getReadinessScore());
        if (request.getFatigueScore() != null)
            training.setFatigueScore(request.getFatigueScore());
        if (request.getDeload() != null)
            training.setDeload(request.getDeload());

        if (request.getSets() != null) {
            training.getSets().clear();
            request.getSets().forEach(setRequest -> {
                TrainingSet set = trainingMapper.toEntity(setRequest);
                set.setTraining(training);
                training.getSets().add(set);
            });
        }
        return trainingMapper.toResponse(trainingRepository.save(training));
    }

    private void validateRoutineId(Long routineId) {
        if (routineId != null && !routineRepository.existsById(routineId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Routine not found: " + routineId);
        }
    }

    private void validateRoutineId(Long routineId, Long ownerId) {
        if (routineId != null
                && !routineRepository.existsByIdAndOwnerId(routineId, ownerId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Routine not found: " + routineId);
        }
    }

    private void validateSetSegments(
            List<TrainingSetRequest> sets, Long routineId, Long ownerId) {
        if (sets == null) return;
        java.util.Optional<Routine> routine = routineId == null
                ? java.util.Optional.empty()
                : ownerId == null
                        ? routineRepository.findById(routineId)
                        : routineRepository.findByIdAndOwnerId(routineId, ownerId);

        for (TrainingSetRequest performed : sets) {
            SetTechnique performedTechnique = performed.getTechnique() == null
                    ? SetTechnique.STRAIGHT_SETS : performed.getTechnique();
            TechniqueParameterValidator.validate(performedTechnique, performed.getTechniqueParams());
            if (routine.isEmpty()) continue;

            RoutineExercise prescribed = routine.get().getExercises().stream()
                    .filter(exercise -> Objects.equals(
                            exercise.getWgerExerciseId(), performed.getWgerExerciseId()))
                    .findFirst()
                    .orElse(null);
            if (prescribed == null) continue;

            if (prescribed.getGroupId() != null
                    && (!Objects.equals(prescribed.getGroupId(), performed.getGroupId())
                            || !Objects.equals(prescribed.getGroupOrder(), performed.getGroupOrder()))) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Performed groupId/groupOrder does not match the routine prescription for exercise "
                                + performed.getWgerExerciseId());
            }
            if (prescribed.getGroupId() == null
                    && (performed.getGroupId() != null || performed.getGroupOrder() != null)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Unexpected groupId/groupOrder for exercise " + performed.getWgerExerciseId());
            }
            SetTechnique prescribedTechnique = prescribed.getTechnique() == null
                    ? SetTechnique.STRAIGHT_SETS : prescribed.getTechnique();
            if (prescribedTechnique != performedTechnique) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Performed technique does not match the routine prescription for exercise "
                                + performed.getWgerExerciseId());
            }
            TechniqueParameterValidator.validatePerformed(
                    prescribedTechnique,
                    prescribed.getTechniqueParams(),
                    performed.getTechniqueParams());
            if (prescribed.getSegments() == null || prescribed.getSegments().isEmpty()) {
                continue;
            }
            if (performed.getSegmentOrder() == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "segmentOrder is required for exercise " + performed.getWgerExerciseId());
            }
            boolean knownSegment = prescribed.getSegments().stream()
                    .anyMatch(segment -> segment.getSegmentOrder() == performed.getSegmentOrder());
            if (!knownSegment) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Unknown segmentOrder " + performed.getSegmentOrder()
                                + " for exercise " + performed.getWgerExerciseId());
            }
        }
    }
}
