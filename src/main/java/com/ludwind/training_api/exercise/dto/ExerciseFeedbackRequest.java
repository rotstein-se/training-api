package com.ludwind.training_api.exercise.dto;

import com.ludwind.training_api.exercise.entity.ExerciseFeedback.FeedbackStatus;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ExerciseFeedbackRequest {
    @NotNull
    private Long wgerExerciseId;

    @NotNull
    private FeedbackStatus status;

    @Size(max = 500)
    private String note;
}
