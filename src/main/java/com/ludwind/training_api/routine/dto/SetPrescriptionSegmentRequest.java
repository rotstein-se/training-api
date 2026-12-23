package com.ludwind.training_api.routine.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SetPrescriptionSegmentRequest {
    @Min(1)
    @Max(20)
    private int segmentOrder;

    @Min(1)
    @Max(20)
    private int setCount;

    @Min(1)
    @Max(100)
    private int reps;

    @DecimalMin("1.0")
    @DecimalMax("200.0")
    private Double loadPercent;

    @Min(0)
    @Max(10)
    private int rir;

    @Min(0)
    private int restSeconds;
}
