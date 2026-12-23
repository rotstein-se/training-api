package com.ludwind.training_api.plan.dto;

import com.ludwind.training_api.plan.entity.TrainingBlock.BlockStatus;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class TrainingBlockReviewRequest {
    @NotNull
    private BlockStatus status;

    @Size(max = 2000)
    private String reviewNotes;
}
