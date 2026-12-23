package com.ludwind.training_api.analytics.service;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.ludwind.training_api.analytics.dto.AnalyticsOverviewResponse;
import com.ludwind.training_api.analytics.dto.AnalyticsSegmentResponse;
import com.ludwind.training_api.analytics.dto.AutoFillExerciseResponse;
import com.ludwind.training_api.analytics.dto.AutoFillResponse;
import com.ludwind.training_api.analytics.dto.ExerciseTrendResponse;
import com.ludwind.training_api.routine.entity.Routine;
import com.ludwind.training_api.routine.entity.RoutineExercise;
import com.ludwind.training_api.routine.entity.SetTechnique;
import com.ludwind.training_api.routine.dto.SetPrescriptionSegmentResponse;
import com.ludwind.training_api.routine.repository.RoutineRepository;
import com.ludwind.training_api.training.entity.Training;
import com.ludwind.training_api.training.entity.TrainingSet;
import com.ludwind.training_api.training.repository.TrainingRepository;

@Service
public class TrainingAnalyticsService {
    private static final int TREND_HISTORY_DAYS = 180;
    private static final int TREND_SESSION_LIMIT = 6;

    private final TrainingRepository trainingRepository;
    private final RoutineRepository routineRepository;

    public TrainingAnalyticsService(
            TrainingRepository trainingRepository,
            RoutineRepository routineRepository) {
        this.trainingRepository = trainingRepository;
        this.routineRepository = routineRepository;
    }

    @Transactional(readOnly = true)
    public AnalyticsOverviewResponse overview(Long ownerId, int periodDays) {
        return overview(ownerId, periodDays, TREND_HISTORY_DAYS, TREND_SESSION_LIMIT);
    }

    @Transactional(readOnly = true)
    public AnalyticsOverviewResponse overview(
            Long ownerId, int periodDays, int trendDays, int comparableSessionLimit) {
        if (periodDays < 7 || periodDays > 365) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "periodDays must be between 7 and 365");
        }
        if (trendDays < 7 || trendDays > 365) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "trendDays must be between 7 and 365");
        }
        if (comparableSessionLimit < 1 || comparableSessionLimit > 20) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "comparableSessionLimit must be between 1 and 20");
        }

        LocalDate today = LocalDate.now();
        LocalDate startDate = today.minusDays(periodDays - 1L);
        List<Routine> routines = routineRepository.findAllByOwnerId(ownerId);
        List<Training> trainings = trainingRepository.findAllByOwnerId(ownerId);
        List<Training> periodTrainings = trainings.stream()
                .filter(training -> !training.getDate().isBefore(startDate)
                        && !training.getDate().isAfter(today))
                .toList();

        Set<String> scheduledOccurrences = scheduledOccurrences(routines, startDate, today);
        Set<String> completedOccurrences = periodTrainings.stream()
                .filter(training -> training.getRoutineId() != null)
                .map(training -> occurrenceKey(training.getRoutineId(), training.getDate()))
                .filter(scheduledOccurrences::contains)
                .collect(Collectors.toCollection(HashSet::new));
        double adherence = scheduledOccurrences.isEmpty() ? 0
                : completedOccurrences.size() * 100.0 / scheduledOccurrences.size();

        List<Training> trendTrainings = trainings.stream()
                .filter(training -> !training.getDate().isBefore(today.minusDays(trendDays - 1L)))
                .filter(training -> !training.isDeload())
                .toList();
        List<ExerciseTrendResponse> trends =
                buildTrends(trendTrainings, comparableSessionLimit);
        List<AnalyticsSegmentResponse> segments =
                buildSegments(trendTrainings, routines);

        Double averageReadiness = average(periodTrainings, true);
        Double averageFatigue = average(periodTrainings, false);
        String blockReview = blockReview(
                periodTrainings.size(), adherence, averageReadiness, averageFatigue, trends);

        return new AnalyticsOverviewResponse(
                periodDays,
                periodTrainings.size(),
                scheduledOccurrences.size(),
                roundOneDecimal(adherence),
                averageReadiness,
                averageFatigue,
                blockReview,
                trends,
                trendDays,
                comparableSessionLimit,
                segments);
    }

    @Transactional(readOnly = true)
    public AutoFillResponse autoFill(Long ownerId, Long routineId) {
        Routine routine = routineRepository.findByIdAndOwnerId(routineId, ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Routine not found: " + routineId));
        List<Training> trainings = trainingRepository.findAllByOwnerId(ownerId);

        List<AutoFillExerciseResponse> exercises = routine.getExercises().stream()
                .map(exercise -> autoFillExercise(exercise, trainings))
                .toList();
        return new AutoFillResponse(routineId, routine.getName(), LocalDate.now(), exercises);
    }

    private Set<String> scheduledOccurrences(
            List<Routine> routines, LocalDate startDate, LocalDate endDate) {
        Set<String> occurrences = new HashSet<>();
        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
            for (Routine routine : routines) {
                if (routine.getDays().contains(date.getDayOfWeek())) {
                    occurrences.add(occurrenceKey(routine.getId(), date));
                }
            }
        }
        return occurrences;
    }

    private String occurrenceKey(Long routineId, LocalDate date) {
        return routineId + ":" + date;
    }

    private List<ExerciseTrendResponse> buildTrends(
            List<Training> trainings, int comparableSessionLimit) {
        Map<Long, Map<Long, SessionPerformance>> byExerciseAndTraining = new HashMap<>();
        for (Training training : trainings) {
            for (TrainingSet set : training.getSets()) {
                if (set.getWgerExerciseId() == null || set.getLoadKg() <= 0
                        || !isComparable(set.getTechnique())) {
                    continue;
                }
                double estimatedOneRepMax = set.getLoadKg() * (1 + set.getReps() / 30.0);
                Map<Long, SessionPerformance> sessions = byExerciseAndTraining
                        .computeIfAbsent(set.getWgerExerciseId(), ignored -> new HashMap<>());
                SessionPerformance current = sessions.get(training.getId());
                if (current == null || estimatedOneRepMax > current.estimatedOneRepMax()) {
                    sessions.put(training.getId(), new SessionPerformance(
                            training.getDate(), training.getId(), set.getName(), estimatedOneRepMax));
                }
            }
        }

        return byExerciseAndTraining.entrySet().stream()
                .map(entry -> exerciseTrend(entry.getKey(), entry.getValue().values().stream()
                        .sorted(Comparator.comparing(SessionPerformance::date)
                                .thenComparing(SessionPerformance::trainingId))
                        .toList(), comparableSessionLimit))
                .sorted(Comparator.comparing(ExerciseTrendResponse::exerciseName,
                        Comparator.nullsLast(String::compareToIgnoreCase)))
                .toList();
    }

    private ExerciseTrendResponse exerciseTrend(
            Long exerciseId,
            List<SessionPerformance> allSessions,
            int comparableSessionLimit) {
        List<SessionPerformance> sessions = allSessions.size() > comparableSessionLimit
                ? allSessions.subList(allSessions.size() - comparableSessionLimit, allSessions.size())
                : allSessions;
        SessionPerformance initial = sessions.getFirst();
        SessionPerformance latest = sessions.getLast();
        double changePercent = initial.estimatedOneRepMax() == 0 ? 0
                : (latest.estimatedOneRepMax() - initial.estimatedOneRepMax())
                        * 100.0 / initial.estimatedOneRepMax();
        boolean plateau = sessions.size() >= 3 && plateau(sessions);
        return new ExerciseTrendResponse(
                exerciseId,
                latest.exerciseName(),
                sessions.size(),
                roundOneDecimal(initial.estimatedOneRepMax()),
                roundOneDecimal(latest.estimatedOneRepMax()),
                roundOneDecimal(changePercent),
                plateau);
    }

    private boolean plateau(List<SessionPerformance> sessions) {
        List<SessionPerformance> latestThree = sessions.subList(sessions.size() - 3, sessions.size());
        double first = latestThree.getFirst().estimatedOneRepMax();
        double last = latestThree.getLast().estimatedOneRepMax();
        return first > 0 && Math.abs(last - first) / first <= 0.02;
    }

    private List<AnalyticsSegmentResponse> buildSegments(
            List<Training> trainings, List<Routine> routines) {
        Map<Long, String> routineNames = new HashMap<>();
        for (Routine routine : routines) {
            if (routine.getId() != null) {
                routineNames.put(routine.getId(),
                        routine.getName() == null ? "Unnamed routine" : routine.getName());
            }
        }
        Map<SegmentKey, Map<Long, SegmentPerformance>> grouped = new HashMap<>();

        for (Training training : trainings) {
            for (TrainingSet set : training.getSets()) {
                SetTechnique technique = set.getTechnique() == null
                        ? SetTechnique.STRAIGHT_SETS : set.getTechnique();
                SegmentKey key = new SegmentKey(training.getRoutineId(), technique);
                Map<Long, SegmentPerformance> sessions =
                        grouped.computeIfAbsent(key, ignored -> new HashMap<>());
                SegmentPerformance current = sessions.get(training.getId());
                double volume = set.getLoadKg() * set.getReps();
                if (current == null) {
                    sessions.put(training.getId(), new SegmentPerformance(
                            training.getDate(),
                            training.getId(),
                            volume,
                            set.getLoadKg(),
                            set.getReps(),
                            1));
                } else {
                    sessions.put(training.getId(), new SegmentPerformance(
                            training.getDate(),
                            training.getId(),
                            current.volumeKg() + volume,
                            current.loadKgSum() + set.getLoadKg(),
                            current.repsSum() + set.getReps(),
                            current.setCount() + 1));
                }
            }
        }

        return grouped.entrySet().stream()
                .map(entry -> segment(entry.getKey(), entry.getValue().values().stream()
                        .sorted(Comparator.comparing(SegmentPerformance::date)
                                .thenComparing(SegmentPerformance::trainingId))
                        .toList(), routineNames))
                .sorted(Comparator.comparing(AnalyticsSegmentResponse::routineName,
                        Comparator.nullsLast(String::compareToIgnoreCase))
                        .thenComparing(response -> response.technique().name()))
                .toList();
    }

    private AnalyticsSegmentResponse segment(
            SegmentKey key,
            List<SegmentPerformance> sessions,
            Map<Long, String> routineNames) {
        double totalVolume = sessions.stream()
                .mapToDouble(SegmentPerformance::volumeKg)
                .sum();
        int setCount = sessions.stream()
                .mapToInt(SegmentPerformance::setCount)
                .sum();
        Double averageLoad = setCount == 0 ? null
                : sessions.stream().mapToDouble(SegmentPerformance::loadKgSum).sum() / setCount;
        Double averageReps = setCount == 0 ? null
                : sessions.stream().mapToDouble(SegmentPerformance::repsSum).sum() / setCount;

        Double changePercent = null;
        if (sessions.size() >= 2) {
            double firstVolume = sessions.getFirst().volumeKg();
            double latestVolume = sessions.getLast().volumeKg();
            if (firstVolume > 0) {
                changePercent = roundOneDecimal(
                        (latestVolume - firstVolume) * 100.0 / firstVolume);
            }
        }

        return new AnalyticsSegmentResponse(
                key.routineId(),
                routineNames.getOrDefault(key.routineId(), "Deleted or unknown routine"),
                key.technique(),
                sessions.size(),
                roundOneDecimal(totalVolume),
                averageLoad == null ? null : roundOneDecimal(averageLoad),
                averageReps == null ? null : roundOneDecimal(averageReps),
                changePercent);
    }

    private AutoFillExerciseResponse autoFillExercise(
            RoutineExercise prescribed, List<Training> trainings) {
        SetTechnique prescribedTechnique = prescribed.getTechnique() == null
                ? SetTechnique.STRAIGHT_SETS : prescribed.getTechnique();
        if (prescribed.getWgerExerciseId() == null) {
            return new AutoFillExerciseResponse(
                    null, prescribed.getName(), prescribed.getSets(), prescribed.getReps(),
                    prescribed.getRir(), prescribedTechnique, prescribedSegments(prescribed), null, null,
                    "No exercise identifier; load suggestion unavailable");
        }

        List<TrainingSet> previousSets = trainings.stream()
                .filter(training -> !training.isDeload())
                .flatMap(training -> training.getSets().stream())
                .filter(set -> Objects.equals(set.getWgerExerciseId(), prescribed.getWgerExerciseId()))
                .collect(Collectors.groupingBy(set -> set.getTraining().getId()))
                .values().stream()
                .max(Comparator.comparing(group -> group.getFirst().getTraining().getDate()))
                .orElse(List.of());

        if (previousSets.isEmpty()) {
            return new AutoFillExerciseResponse(
                    prescribed.getWgerExerciseId(), prescribed.getName(), prescribed.getSets(),
                    prescribed.getReps(), prescribed.getRir(), prescribedTechnique,
                    prescribedSegments(prescribed),
                    null, null, "No prior load; choose a controlled starting load");
        }

        boolean comparable = prescribedTechnique == SetTechnique.STRAIGHT_SETS
                && previousSets.stream().allMatch(set -> isComparable(set.getTechnique()));
        double lastLoad = previousSets.stream()
                .max(Comparator.comparingInt(TrainingSet::getSetNumber))
                .orElseThrow()
                .getLoadKg();
        if (!comparable) {
            return new AutoFillExerciseResponse(
                    prescribed.getWgerExerciseId(), prescribed.getName(), prescribed.getSets(),
                    prescribed.getReps(), prescribed.getRir(), prescribedTechnique,
                    prescribedSegments(prescribed),
                    lastLoad, lastLoad,
                    "Technique differs from straight sets; keep load and compare technique-specific work");
        }

        boolean allTargetsMet = previousSets.stream()
                .allMatch(set -> set.getReps() >= prescribed.getReps()
                        && set.getRir() >= prescribed.getRir());
        double suggestedLoad = allTargetsMet ? lastLoad + 2.5 : lastLoad;
        return new AutoFillExerciseResponse(
                prescribed.getWgerExerciseId(), prescribed.getName(), prescribed.getSets(),
                prescribed.getReps(), prescribed.getRir(), prescribedTechnique,
                prescribedSegments(prescribed),
                lastLoad, suggestedLoad,
                allTargetsMet
                        ? "All logged sets met reps and RIR; increase by 2.5 kg"
                        : "Repeat load; targets were not met on every set");
    }

    private List<SetPrescriptionSegmentResponse> prescribedSegments(RoutineExercise exercise) {
        if (exercise.getSegments() == null) return List.of();
        return exercise.getSegments().stream()
                .sorted(Comparator.comparingInt(segment -> segment.getSegmentOrder()))
                .map(segment -> new SetPrescriptionSegmentResponse(
                        segment.getSegmentOrder(),
                        segment.getSetCount(),
                        segment.getReps(),
                        segment.getLoadPercent(),
                        segment.getRir(),
                        segment.getRestSeconds()))
                .toList();
    }

    private boolean isComparable(SetTechnique technique) {
        return technique == null || technique == SetTechnique.STRAIGHT_SETS;
    }

    private Double average(List<Training> trainings, boolean readiness) {
        var values = trainings.stream()
                .map(training -> readiness ? training.getReadinessScore() : training.getFatigueScore())
                .filter(Objects::nonNull)
                .mapToInt(Integer::intValue)
                .average();
        return values.isPresent() ? roundOneDecimal(values.getAsDouble()) : null;
    }

    private String blockReview(
            int completedSessions,
            double adherence,
            Double averageReadiness,
            Double averageFatigue,
            List<ExerciseTrendResponse> trends) {
        if (completedSessions == 0) {
            return "No sessions in this period; log training to establish a review baseline";
        }
        if (averageReadiness != null && averageReadiness <= 2.5
                || averageFatigue != null && averageFatigue >= 4.0) {
            return "Recovery check recommended: review sleep, workload, and consider a deload";
        }
        if (adherence < 60) {
            return "Adherence is below 60%; simplify the schedule before increasing training volume";
        }
        long plateaus = trends.stream().filter(ExerciseTrendResponse::plateau).count();
        if (plateaus > 0) {
            return plateaus + " exercise trend(s) are stable across three comparable sessions; review recovery and programming";
        }
        return "No automatic changes recommended; review progression and recovery at the end of the block";
    }

    private double roundOneDecimal(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private record SessionPerformance(
            LocalDate date,
            Long trainingId,
            String exerciseName,
            double estimatedOneRepMax) {
    }

    private record SegmentKey(Long routineId, SetTechnique technique) {
    }

    private record SegmentPerformance(
            LocalDate date,
            Long trainingId,
            double volumeKg,
            double loadKgSum,
            double repsSum,
            int setCount) {
    }
}
