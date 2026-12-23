package com.ludwind.training_api.exercise.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ludwind.training_api.exercise.entity.ExerciseFeedback;
import com.ludwind.training_api.user.entity.UserAccount;

public interface ExerciseFeedbackRepository extends JpaRepository<ExerciseFeedback, Long> {
    List<ExerciseFeedback> findByAccount(UserAccount account);
    Optional<ExerciseFeedback> findByAccountAndWgerExerciseId(UserAccount account, Long wgerExerciseId);
}
