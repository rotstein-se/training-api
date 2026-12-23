package com.ludwind.training_api.analytics.controller;

import java.security.Principal;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ludwind.training_api.analytics.dto.AnalyticsOverviewResponse;
import com.ludwind.training_api.analytics.dto.AutoFillResponse;
import com.ludwind.training_api.analytics.service.TrainingAnalyticsService;
import com.ludwind.training_api.user.service.UserAccountService;

@RestController
@RequestMapping("/analytics")
public class TrainingAnalyticsController {
    private final TrainingAnalyticsService analyticsService;
    private final UserAccountService accountService;

    public TrainingAnalyticsController(
            TrainingAnalyticsService analyticsService,
            UserAccountService accountService) {
        this.analyticsService = analyticsService;
        this.accountService = accountService;
    }

    @GetMapping("/overview")
    public AnalyticsOverviewResponse overview(
            Principal principal,
            @RequestParam(value = "periodDays", defaultValue = "28") int periodDays,
            @RequestParam(value = "trendDays", defaultValue = "180") int trendDays,
            @RequestParam(value = "comparableSessionLimit", defaultValue = "6") int comparableSessionLimit) {
        Long ownerId = accountService.getAccount(principal.getName()).getId();
        return analyticsService.overview(ownerId, periodDays, trendDays, comparableSessionLimit);
    }

    @GetMapping("/routines/{routineId}/auto-fill")
    public AutoFillResponse autoFill(
            Principal principal,
            @PathVariable("routineId") Long routineId) {
        Long ownerId = accountService.getAccount(principal.getName()).getId();
        return analyticsService.autoFill(ownerId, routineId);
    }
}
