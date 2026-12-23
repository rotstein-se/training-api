package com.ludwind.training_api.plan.service;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.ludwind.training_api.plan.dto.TrainingBlockRequest;
import com.ludwind.training_api.plan.dto.TrainingBlockReviewRequest;
import com.ludwind.training_api.plan.dto.TrainingBlockResponse;
import com.ludwind.training_api.plan.entity.TrainingBlock;
import com.ludwind.training_api.plan.entity.TrainingBlock.BlockStatus;
import com.ludwind.training_api.plan.repository.TrainingBlockRepository;
import com.ludwind.training_api.routine.repository.RoutineRepository;
import com.ludwind.training_api.user.entity.UserAccount;
import com.ludwind.training_api.user.service.UserAccountService;

@Service
public class TrainingBlockService {
    private final TrainingBlockRepository repository;
    private final RoutineRepository routineRepository;
    private final UserAccountService accountService;

    public TrainingBlockService(
            TrainingBlockRepository repository,
            RoutineRepository routineRepository,
            UserAccountService accountService) {
        this.repository = repository;
        this.routineRepository = routineRepository;
        this.accountService = accountService;
    }

    @Transactional
    public TrainingBlockResponse create(String username, TrainingBlockRequest request) {
        validateRequest(request);
        UserAccount account = accountService.getAccount(username);
        LocalDate startDate = request.getStartDate() == null
                ? LocalDate.now() : request.getStartDate();

        HashSet<Long> ownedRoutineIds = new HashSet<>();
        if (request.getRoutineIds() != null) {
            for (Long routineId : request.getRoutineIds()) {
                if (!routineRepository.existsByIdAndOwnerId(routineId, account.getId())) {
                    throw new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Routine not found: " + routineId);
                }
                ownedRoutineIds.add(routineId);
            }
        }

        TrainingBlock block = new TrainingBlock();
        block.setOwnerId(account.getId());
        block.setName(request.getName().trim());
        block.setSplit(request.getSplit() == null
                ? com.ludwind.training_api.plan.entity.PlanSplit.PPL
                : request.getSplit());
        block.setBlockWeeks(request.getBlockWeeks());
        block.setStartDate(startDate);
        block.setEndDate(startDate.plusWeeks(request.getBlockWeeks()).minusDays(1));
        block.setStatus(BlockStatus.ACTIVE);
        block.setRoutineIds(ownedRoutineIds);
        block.setReviewedAt(null);
        block.setReviewNotes(null);
        return toResponse(repository.save(block));
    }

    @Transactional(readOnly = true)
    public TrainingBlockResponse get(String username, Long blockId) {
        Long ownerId = accountService.getAccount(username).getId();
        TrainingBlock block = repository.findByIdAndOwnerId(blockId, ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Training block not found: " + blockId));
        return toResponse(block);
    }

    @Transactional(readOnly = true)
    public List<TrainingBlockResponse> list(String username) {
        Long ownerId = accountService.getAccount(username).getId();
        return repository.findAllByOwnerIdOrderByStartDateDescIdDesc(ownerId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public TrainingBlockResponse review(
            String username, Long blockId, TrainingBlockReviewRequest request) {
        if (request.getStatus() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "status is required");
        }
        Long ownerId = accountService.getAccount(username).getId();
        TrainingBlock block = repository.findByIdAndOwnerId(blockId, ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Training block not found: " + blockId));
        block.setStatus(request.getStatus());
        block.setReviewNotes(request.getReviewNotes());
        block.setReviewedAt(LocalDate.now());
        return toResponse(repository.save(block));
    }

    private void validateRequest(TrainingBlockRequest request) {
        if (request.getName() == null || request.getName().trim().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "name is required");
        }
        if (request.getBlockWeeks() == null
                || request.getBlockWeeks() < 4
                || request.getBlockWeeks() > 6) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "blockWeeks must be between 4 and 6");
        }
    }

    private TrainingBlockResponse toResponse(TrainingBlock block) {
        return new TrainingBlockResponse(
                block.getId(),
                block.getName(),
                block.getSplit(),
                block.getBlockWeeks(),
                block.getStartDate(),
                block.getEndDate(),
                block.getStatus(),
                block.getReviewNotes(),
                block.getReviewedAt(),
                Set.copyOf(block.getRoutineIds()));
    }
}
