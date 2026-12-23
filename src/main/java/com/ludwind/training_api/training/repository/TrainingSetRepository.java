package com.ludwind.training_api.training.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ludwind.training_api.training.entity.TrainingSet;

public interface TrainingSetRepository extends JpaRepository<TrainingSet, Long> {
    List<TrainingSet> findByWgerExerciseId(Long wgerExerciseId);
    List<TrainingSet> findByWgerExerciseIdOrderByTrainingDateDesc(Long wgerExerciseId);
    List<TrainingSet> findByWgerExerciseIdAndTrainingOwnerId(Long wgerExerciseId, Long ownerId);
    List<TrainingSet> findByWgerExerciseIdAndTrainingOwnerIdOrderByTrainingDateDesc(
            Long wgerExerciseId, Long ownerId);
}
