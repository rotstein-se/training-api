package com.ludwind.training_api.plan.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ludwind.training_api.plan.entity.TrainingBlock;

public interface TrainingBlockRepository extends JpaRepository<TrainingBlock, Long> {
    List<TrainingBlock> findAllByOwnerIdOrderByStartDateDescIdDesc(Long ownerId);
    Optional<TrainingBlock> findByIdAndOwnerId(Long id, Long ownerId);
}
