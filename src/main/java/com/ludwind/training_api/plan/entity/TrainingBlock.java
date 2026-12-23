package com.ludwind.training_api.plan.entity;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TrainingBlock {
    @Id
    @GeneratedValue
    private Long id;

    private Long ownerId;
    private String name;

    @Enumerated(EnumType.STRING)
    private PlanSplit split;

    private int blockWeeks;
    private LocalDate startDate;
    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    private BlockStatus status = BlockStatus.ACTIVE;

    @Column(length = 2000)
    private String reviewNotes;

    private LocalDate reviewedAt;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "training_block_routine_ids", joinColumns = @JoinColumn(name = "block_id"))
    @Column(name = "routine_id")
    private Set<Long> routineIds = new HashSet<>();

    public enum BlockStatus {
        ACTIVE, COMPLETED, CANCELLED
    }
}
