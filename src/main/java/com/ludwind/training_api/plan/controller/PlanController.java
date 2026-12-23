package com.ludwind.training_api.plan.controller;

import java.security.Principal;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ludwind.training_api.plan.dto.GeneratedPlanResponse;
import com.ludwind.training_api.plan.dto.VolumeTargetsResponse;
import com.ludwind.training_api.plan.service.PlanGenerationService;
import com.ludwind.training_api.plan.entity.PlanSplit;
import com.ludwind.training_api.routine.entity.SetTechnique;

@RestController
@RequestMapping("/plans")
public class PlanController {
    private final PlanGenerationService service;

    public PlanController(PlanGenerationService service) {
        this.service = service;
    }

    @PostMapping("/generate")
    public GeneratedPlanResponse generate(
            Principal principal,
            @RequestParam(value = "blockWeeks", defaultValue = "4") int blockWeeks,
            @RequestParam(value = "split", defaultValue = "PPL") PlanSplit split,
            @RequestParam(value = "technique", defaultValue = "STRAIGHT_SETS") SetTechnique technique) {
        return service.generate(principal.getName(), blockWeeks, split, technique);
    }

    @GetMapping("/volume-targets")
    public VolumeTargetsResponse volumeTargets(
            Principal principal,
            @RequestParam(value = "blockWeeks", defaultValue = "4") int blockWeeks) {
        return service.volumeTargets(principal.getName(), blockWeeks);
    }
}
