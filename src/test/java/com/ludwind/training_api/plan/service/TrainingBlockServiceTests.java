package com.ludwind.training_api.plan.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import com.ludwind.training_api.plan.dto.TrainingBlockRequest;
import com.ludwind.training_api.plan.dto.TrainingBlockReviewRequest;
import com.ludwind.training_api.plan.dto.TrainingBlockResponse;
import com.ludwind.training_api.plan.entity.PlanSplit;
import com.ludwind.training_api.plan.entity.TrainingBlock;
import com.ludwind.training_api.plan.entity.TrainingBlock.BlockStatus;
import com.ludwind.training_api.plan.repository.TrainingBlockRepository;
import com.ludwind.training_api.routine.repository.RoutineRepository;
import com.ludwind.training_api.user.entity.UserAccount;
import com.ludwind.training_api.user.service.UserAccountService;

class TrainingBlockServiceTests {
    @Test
    void createsOwnedBlockWithCalculatedEndDate() {
        TrainingBlockRepository blockRepository = mock(TrainingBlockRepository.class);
        RoutineRepository routineRepository = mock(RoutineRepository.class);
        UserAccountService accountService = mock(UserAccountService.class);
        TrainingBlockService service =
                new TrainingBlockService(blockRepository, routineRepository, accountService);

        UserAccount account = new UserAccount();
        account.setId(7L);
        when(accountService.getAccount("athlete")).thenReturn(account);
        when(routineRepository.existsByIdAndOwnerId(10L, 7L)).thenReturn(true);
        when(blockRepository.save(org.mockito.ArgumentMatchers.any()))
                .thenAnswer(invocation -> {
                    TrainingBlock block = invocation.getArgument(0);
                    block.setId(12L);
                    return block;
                });

        TrainingBlockRequest request = new TrainingBlockRequest();
        request.setName("Summer block");
        request.setSplit(PlanSplit.PPL);
        request.setBlockWeeks(4);
        request.setRoutineIds(Set.of(10L));

        TrainingBlockResponse response = service.create("athlete", request);

        assertEquals(12L, response.id());
        assertEquals(4, response.blockWeeks());
        assertEquals(BlockStatus.ACTIVE, response.status());
        assertEquals(Set.of(10L), response.routineIds());
        assertEquals(response.startDate().plusWeeks(4).minusDays(1), response.endDate());
    }

    @Test
    void rejectsRoutineOwnedByAnotherUser() {
        TrainingBlockRepository blockRepository = mock(TrainingBlockRepository.class);
        RoutineRepository routineRepository = mock(RoutineRepository.class);
        UserAccountService accountService = mock(UserAccountService.class);
        TrainingBlockService service =
                new TrainingBlockService(blockRepository, routineRepository, accountService);

        UserAccount account = new UserAccount();
        account.setId(7L);
        when(accountService.getAccount("athlete")).thenReturn(account);
        when(routineRepository.existsByIdAndOwnerId(10L, 7L)).thenReturn(false);

        TrainingBlockRequest request = new TrainingBlockRequest();
        request.setName("Block");
        request.setBlockWeeks(4);
        request.setRoutineIds(Set.of(10L));

        assertThrows(ResponseStatusException.class,
                () -> service.create("athlete", request));
    }

    @Test
    void reviewsOwnedBlock() {
        TrainingBlockRepository blockRepository = mock(TrainingBlockRepository.class);
        RoutineRepository routineRepository = mock(RoutineRepository.class);
        UserAccountService accountService = mock(UserAccountService.class);
        TrainingBlockService service =
                new TrainingBlockService(blockRepository, routineRepository, accountService);

        UserAccount account = new UserAccount();
        account.setId(7L);
        TrainingBlock block = new TrainingBlock();
        block.setId(12L);
        block.setOwnerId(7L);
        block.setName("Block");
        block.setBlockWeeks(4);
        block.setStatus(BlockStatus.ACTIVE);
        block.setRoutineIds(Set.of());
        when(accountService.getAccount("athlete")).thenReturn(account);
        when(blockRepository.findByIdAndOwnerId(12L, 7L)).thenReturn(Optional.of(block));
        when(blockRepository.save(org.mockito.ArgumentMatchers.any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TrainingBlockReviewRequest request = new TrainingBlockReviewRequest();
        request.setStatus(BlockStatus.COMPLETED);
        request.setReviewNotes("Good adherence; increase priority-muscle volume next block.");

        TrainingBlockResponse response = service.review("athlete", 12L, request);

        assertEquals(BlockStatus.COMPLETED, response.status());
        assertEquals(request.getReviewNotes(), response.reviewNotes());
    }
}
