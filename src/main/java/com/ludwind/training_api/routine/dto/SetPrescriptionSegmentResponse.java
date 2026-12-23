package com.ludwind.training_api.routine.dto;

public record SetPrescriptionSegmentResponse(
        int segmentOrder,
        int setCount,
        int reps,
        Double loadPercent,
        int rir,
        int restSeconds) {
}
