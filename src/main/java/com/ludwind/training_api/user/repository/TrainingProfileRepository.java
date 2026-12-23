package com.ludwind.training_api.user.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ludwind.training_api.user.entity.TrainingProfile;
import com.ludwind.training_api.user.entity.UserAccount;

public interface TrainingProfileRepository extends JpaRepository<TrainingProfile, Long> {
    Optional<TrainingProfile> findByAccount(UserAccount account);
}
