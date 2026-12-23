package com.ludwind.training_api.training.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ludwind.training_api.training.entity.Training;

public interface TrainingRepository extends JpaRepository<Training, Long> {
    List<Training> findTop3ByRoutineIdAndDeloadFalseOrderByDateDescIdDesc(Long routineId);
    List<Training> findTop3ByRoutineIdAndOwnerIdAndDeloadFalseOrderByDateDescIdDesc(
            Long routineId, Long ownerId);
    List<Training> findAllByOwnerId(Long ownerId);
    List<Training> findAllByOwnerIdOrderByDateAscIdAsc(Long ownerId);
    java.util.Optional<Training> findByIdAndOwnerId(Long id, Long ownerId);
    boolean existsByIdAndOwnerId(Long id, Long ownerId);
}
