package com.ludwind.training_api.nutrition.controller;

import java.security.Principal;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ludwind.training_api.nutrition.dto.NutritionPlanResponse;
import com.ludwind.training_api.nutrition.dto.NutritionProfileRequest;
import com.ludwind.training_api.nutrition.dto.NutritionProfileResponse;
import com.ludwind.training_api.nutrition.service.NutritionService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/nutrition")
public class NutritionController {
    private final NutritionService service;

    public NutritionController(NutritionService service) {
        this.service = service;
    }

    @GetMapping("/profile")
    public NutritionProfileResponse get(Principal principal) {
        return service.get(principal.getName());
    }

    @PatchMapping("/profile")
    public NutritionProfileResponse patch(Principal principal,
            @Valid @RequestBody NutritionProfileRequest request) {
        return service.patch(principal.getName(), request);
    }

    @GetMapping("/plan")
    public NutritionPlanResponse plan(Principal principal) {
        return service.plan(principal.getName());
    }
}
