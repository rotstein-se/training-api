package com.ludwind.training_api.user.controller;

import java.security.Principal;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ludwind.training_api.user.dto.TrainingProfileRequest;
import com.ludwind.training_api.user.dto.TrainingProfileResponse;
import com.ludwind.training_api.user.service.TrainingProfileService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/profile")
public class TrainingProfileController {
    private final TrainingProfileService service;

    public TrainingProfileController(TrainingProfileService service) {
        this.service = service;
    }

    @GetMapping
    public TrainingProfileResponse get(Principal principal) {
        return service.get(principal.getName());
    }

    @PatchMapping
    public TrainingProfileResponse patch(Principal principal,
            @Valid @RequestBody TrainingProfileRequest request) {
        return service.patch(principal.getName(), request);
    }
}
