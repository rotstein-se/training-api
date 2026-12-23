package com.ludwind.training_api.routine.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

import com.ludwind.training_api.routine.entity.Routine;

public interface RoutineRepository extends JpaRepository<Routine, Long> {
    java.util.List<Routine> findAllByOwnerId(Long ownerId);
    @Override
    @EntityGraph(attributePaths = {"exercises", "exercises.segments"})
    java.util.Optional<Routine> findById(Long id);
    @EntityGraph(attributePaths = {"exercises", "exercises.segments"})
    java.util.Optional<Routine> findByIdAndOwnerId(Long id, Long ownerId);
    boolean existsByIdAndOwnerId(Long id, Long ownerId);
}
