package com.ludwind.training_api.exercise.entity;

import com.ludwind.training_api.user.entity.UserAccount;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"account_id", "wger_exercise_id"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ExerciseFeedback {
    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne(optional = false)
    private UserAccount account;

    @Column(nullable = false)
    private Long wgerExerciseId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FeedbackStatus status;

    private String note;

    public enum FeedbackStatus {
        UNAVAILABLE, DISLIKED, PAINFUL, UNSUITABLE
    }
}
