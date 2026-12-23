package com.ludwind.training_api.plan.controller;

import java.security.Principal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ludwind.training_api.plan.dto.TrainingBlockRequest;
import com.ludwind.training_api.plan.dto.TrainingBlockResponse;
import com.ludwind.training_api.plan.dto.TrainingBlockReviewRequest;
import com.ludwind.training_api.plan.service.TrainingBlockService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/plans/blocks")
public class TrainingBlockController {
    private final TrainingBlockService service;

    public TrainingBlockController(TrainingBlockService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TrainingBlockResponse create(
            Principal principal,
            @Valid @RequestBody TrainingBlockRequest request) {
        return service.create(principal.getName(), request);
    }

    @GetMapping
    public List<TrainingBlockResponse> list(Principal principal) {
        return service.list(principal.getName());
    }

    @GetMapping("/{id}")
    public TrainingBlockResponse get(
            Principal principal,
            @PathVariable("id") Long id) {
        return service.get(principal.getName(), id);
    }

    @PatchMapping("/{id}/review")
    public TrainingBlockResponse review(
            Principal principal,
            @PathVariable("id") Long id,
            @Valid @RequestBody TrainingBlockReviewRequest request) {
        return service.review(principal.getName(), id, request);
    }
}
