package com.ludwind.training_api.progression.service;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.ludwind.training_api.progression.dto.DeloadRecommendationResponse;
import com.ludwind.training_api.routine.repository.RoutineRepository;
import com.ludwind.training_api.training.entity.Training;
import com.ludwind.training_api.training.entity.TrainingSet;
import com.ludwind.training_api.training.repository.TrainingRepository;

@Service
public class DeloadService {
    private static final int REQUIRED_SESSIONS = 3;
    private static final int LOW_READINESS_THRESHOLD = 2;
    private static final int HIGH_FATIGUE_THRESHOLD = 4;
    private static final int MIN_COMPARABLE_EXERCISES = 2;
    private static final double PERFORMANCE_DECLINE_THRESHOLD = 0.05;
    private static final int SUGGESTED_DURATION_DAYS = 7;
    private static final int SUGGESTED_VOLUME_REDUCTION_PERCENT = 40;
    private static final int SUGGESTED_TARGET_RIR = 4;

    private final TrainingRepository trainingRepository;
    private final RoutineRepository routineRepository;

    public DeloadService(TrainingRepository trainingRepository, RoutineRepository routineRepository) {
        this.trainingRepository = trainingRepository;
        this.routineRepository = routineRepository;
    }

    @Transactional(readOnly = true)
    public DeloadRecommendationResponse getRecommendation(Long routineId) {
        if (!routineRepository.existsById(routineId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Routine not found: " + routineId);
        }

        List<Training> sessions = trainingRepository
                .findTop3ByRoutineIdAndDeloadFalseOrderByDateDescIdDesc(routineId);
        if (sessions.size() < REQUIRED_SESSIONS) {
            return notRecommended(
                    routineId,
                    sessions.size(),
                    "At least three logged sessions for this routine are needed to assess trends.");
        }

        long fatigueSignalCount = sessions.stream()
                .filter(session -> hasFatigueSignal(session))
                .count();
        if (fatigueSignalCount < 2) {
            return notRecommended(
                    routineId,
                    sessions.size(),
                    "Recent readiness and fatigue reports do not show persistent fatigue.");
        }

        Map<Long, Double> latestPerformance = performanceByExercise(sessions.get(0));
        Map<Long, Double> previousPerformance = performanceByExercise(sessions.get(1));
        Map<Long, Double> olderPerformance = performanceByExercise(sessions.get(2));

        List<Double> performanceRatios = latestPerformance.entrySet().stream()
                .filter(entry -> previousPerformance.containsKey(entry.getKey())
                        && olderPerformance.containsKey(entry.getKey()))
                .map(entry -> {
                    double baseline = (previousPerformance.get(entry.getKey())
                            + olderPerformance.get(entry.getKey())) / 2.0;
                    return baseline > 0 ? entry.getValue() / baseline : null;
                })
                .filter(Objects::nonNull)
                .toList();

        if (performanceRatios.size() < MIN_COMPARABLE_EXERCISES) {
            return notRecommended(
                    routineId,
                    sessions.size(),
                    "At least two exercises logged in all three sessions are needed to compare performance.");
        }

        double averagePerformanceRatio = performanceRatios.stream()
                .mapToDouble(Double::doubleValue)
                .average()
                .orElse(1.0);
        double declinePercent = (1.0 - averagePerformanceRatio) * 100.0;
        if (declinePercent < PERFORMANCE_DECLINE_THRESHOLD * 100.0) {
            return notRecommended(
                    routineId,
                    sessions.size(),
                    "Performance has not declined enough to support a deload recommendation.");
        }

        String reason = String.format(
                Locale.ROOT,
                "Fatigue signals were reported in %d of the last three sessions, and average estimated performance "
                        + "declined by %.1f%% across %d comparable exercises. Consider a seven-day deload.",
                fatigueSignalCount,
                declinePercent,
                performanceRatios.size());
        return new DeloadRecommendationResponse(
                routineId,
                true,
                sessions.size(),
                reason,
                SUGGESTED_DURATION_DAYS,
                SUGGESTED_VOLUME_REDUCTION_PERCENT,
                SUGGESTED_TARGET_RIR);
    }

    @Transactional(readOnly = true)
    public DeloadRecommendationResponse getRecommendation(Long routineId, Long ownerId) {
        if (!routineRepository.existsByIdAndOwnerId(routineId, ownerId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Routine not found: " + routineId);
        }
        List<Training> sessions = trainingRepository
                .findTop3ByRoutineIdAndOwnerIdAndDeloadFalseOrderByDateDescIdDesc(
                        routineId, ownerId);
        if (sessions.size() < REQUIRED_SESSIONS) {
            return notRecommended(routineId, sessions.size(),
                    "At least three logged sessions for this routine are needed to assess trends.");
        }
        long fatigueSignalCount = sessions.stream()
                .filter(this::hasFatigueSignal)
                .count();
        if (fatigueSignalCount < 2) {
            return notRecommended(routineId, sessions.size(),
                    "Recent readiness and fatigue reports do not show persistent fatigue.");
        }
        Map<Long, Double> latestPerformance = performanceByExercise(sessions.get(0));
        Map<Long, Double> previousPerformance = performanceByExercise(sessions.get(1));
        Map<Long, Double> olderPerformance = performanceByExercise(sessions.get(2));
        List<Double> ratios = latestPerformance.entrySet().stream()
                .filter(entry -> previousPerformance.containsKey(entry.getKey())
                        && olderPerformance.containsKey(entry.getKey()))
                .map(entry -> {
                    double baseline = (previousPerformance.get(entry.getKey())
                            + olderPerformance.get(entry.getKey())) / 2.0;
                    return baseline > 0 ? entry.getValue() / baseline : null;
                })
                .filter(Objects::nonNull)
                .toList();
        if (ratios.size() < MIN_COMPARABLE_EXERCISES) {
            return notRecommended(routineId, sessions.size(),
                    "At least two exercises logged in all three sessions are needed to compare performance.");
        }
        double averageRatio = ratios.stream().mapToDouble(Double::doubleValue).average().orElse(1.0);
        double declinePercent = (1.0 - averageRatio) * 100.0;
        if (declinePercent < PERFORMANCE_DECLINE_THRESHOLD * 100.0) {
            return notRecommended(routineId, sessions.size(),
                    "Performance has not declined enough to support a deload recommendation.");
        }
        String reason = String.format(
                Locale.ROOT,
                "Fatigue signals were reported in %d of the last three sessions, and average estimated performance "
                        + "declined by %.1f%% across %d comparable exercises. Consider a seven-day deload.",
                fatigueSignalCount, declinePercent, ratios.size());
        return new DeloadRecommendationResponse(
                routineId, true, sessions.size(), reason, SUGGESTED_DURATION_DAYS,
                SUGGESTED_VOLUME_REDUCTION_PERCENT, SUGGESTED_TARGET_RIR);
    }

    private boolean hasFatigueSignal(Training session) {
        return (session.getReadinessScore() != null
                && session.getReadinessScore() <= LOW_READINESS_THRESHOLD)
                || (session.getFatigueScore() != null
                        && session.getFatigueScore() >= HIGH_FATIGUE_THRESHOLD);
    }

    private Map<Long, Double> performanceByExercise(Training session) {
        Map<Long, Double> performance = new HashMap<>();
        for (TrainingSet set : session.getSets()) {
            if (set.getWgerExerciseId() == null) {
                continue;
            }
            double estimatedOneRepMax = set.getLoadKg() * (1.0 + set.getReps() / 30.0);
            performance.merge(
                    set.getWgerExerciseId(),
                    estimatedOneRepMax,
                    Math::max);
        }
        return performance;
    }

    private DeloadRecommendationResponse notRecommended(Long routineId, int sessionsAnalyzed, String reason) {
        return new DeloadRecommendationResponse(
                routineId, false, sessionsAnalyzed, reason, null, null, null);
    }
}
