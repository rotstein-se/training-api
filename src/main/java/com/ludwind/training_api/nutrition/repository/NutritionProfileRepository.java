package com.ludwind.training_api.nutrition.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ludwind.training_api.nutrition.entity.NutritionProfile;
import com.ludwind.training_api.user.entity.UserAccount;

public interface NutritionProfileRepository extends JpaRepository<NutritionProfile, Long> {
    Optional<NutritionProfile> findByAccount(UserAccount account);
}
