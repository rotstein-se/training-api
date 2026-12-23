package com.ludwind.training_api.user.service;

import java.util.HashSet;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.ludwind.training_api.user.dto.TrainingProfileRequest;
import com.ludwind.training_api.user.dto.TrainingProfileResponse;
import com.ludwind.training_api.user.entity.TrainingProfile;
import com.ludwind.training_api.user.entity.UserAccount;
import com.ludwind.training_api.user.repository.TrainingProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TrainingProfileService {
    private final TrainingProfileRepository repository;
    private final UserAccountService accountService;

    public TrainingProfileService(TrainingProfileRepository repository,
            UserAccountService accountService) {
        this.repository = repository;
        this.accountService = accountService;
    }

    public TrainingProfileResponse get(String username) {
        UserAccount account = accountService.getAccount(username);
        TrainingProfile profile = repository.findByAccount(account)
                .orElseGet(() -> newProfile(account));
        return toResponse(profile);
    }

    public TrainingProfile getEntity(String username) {
        UserAccount account = accountService.getAccount(username);
        return repository.findByAccount(account)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Training profile not found for user: " + username));
    }

    public TrainingProfileResponse patch(String username, TrainingProfileRequest request) {
        UserAccount account = accountService.getAccount(username);
        TrainingProfile profile = repository.findByAccount(account)
                .orElseGet(() -> newProfile(account));

        if (request.getGoal() != null) profile.setGoal(request.getGoal());
        if (request.getExperience() != null) profile.setExperience(request.getExperience());
        if (request.getEquipment() != null) profile.setEquipment(new HashSet<>(request.getEquipment()));
        if (request.getAvailableWeekdays() != null) {
            profile.setAvailableWeekdays(new HashSet<>(request.getAvailableWeekdays()));
        }
        if (request.getSessionDurationMinutes() != null) {
            profile.setSessionDurationMinutes(request.getSessionDurationMinutes());
        }
        if (request.getPriorityMuscles() != null) {
            profile.setPriorityMuscles(new HashSet<>(request.getPriorityMuscles()));
        }
        return toResponse(repository.save(profile));
    }

    private TrainingProfile newProfile(UserAccount account) {
        TrainingProfile profile = new TrainingProfile();
        profile.setAccount(account);
        profile.setEquipment(new HashSet<>());
        profile.setAvailableWeekdays(new HashSet<>());
        profile.setPriorityMuscles(new HashSet<>());
        return profile;
    }

    private TrainingProfileResponse toResponse(TrainingProfile profile) {
        return new TrainingProfileResponse(
                profile.getGoal(),
                profile.getExperience(),
                Set.copyOf(profile.getEquipment()),
                Set.copyOf(profile.getAvailableWeekdays()),
                profile.getSessionDurationMinutes(),
                Set.copyOf(profile.getPriorityMuscles()));
    }
}
