package com.ludwind.training_api.plan.service;

import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.ludwind.training_api.exercise.dto.ExerciseResponse;
import com.ludwind.training_api.exercise.entity.ExerciseFeedback;
import com.ludwind.training_api.exercise.repository.ExerciseFeedbackRepository;
import com.ludwind.training_api.exercise.service.WgerClientService;
import com.ludwind.training_api.plan.dto.GeneratedPlanResponse;
import com.ludwind.training_api.plan.dto.VolumeTargetsResponse;
import com.ludwind.training_api.plan.entity.PlanSplit;
import com.ludwind.training_api.routine.entity.SetTechnique;
import com.ludwind.training_api.routine.dto.SetPrescriptionSegmentRequest;
import com.ludwind.training_api.routine.dto.RoutineExerciseRequest;
import com.ludwind.training_api.routine.dto.RoutineRequest;
import com.ludwind.training_api.routine.dto.RoutineResponse;
import com.ludwind.training_api.routine.service.RoutineService;
import com.ludwind.training_api.user.entity.TrainingProfile;
import com.ludwind.training_api.user.entity.TrainingProfile.Equipment;
import com.ludwind.training_api.user.entity.TrainingProfile.ExperienceLevel;
import com.ludwind.training_api.user.entity.TrainingProfile.PriorityMuscle;
import com.ludwind.training_api.user.entity.TrainingProfile.TrainingGoal;
import com.ludwind.training_api.user.entity.UserAccount;
import com.ludwind.training_api.user.service.TrainingProfileService;
import com.ludwind.training_api.user.service.UserAccountService;

@Service
public class PlanGenerationService {
    private static final int MAX_HARD_SETS_PER_MUSCLE_PER_WEEK = 20;
    private final TrainingProfileService profileService;
    private final UserAccountService accountService;
    private final WgerClientService wgerClientService;
    private final ExerciseFeedbackRepository feedbackRepository;
    private final RoutineService routineService;

    public PlanGenerationService(
            TrainingProfileService profileService,
            UserAccountService accountService,
            WgerClientService wgerClientService,
            ExerciseFeedbackRepository feedbackRepository,
            RoutineService routineService) {
        this.profileService = profileService;
        this.accountService = accountService;
        this.wgerClientService = wgerClientService;
        this.feedbackRepository = feedbackRepository;
        this.routineService = routineService;
    }

    @Transactional
    public GeneratedPlanResponse generate(String username, int blockWeeks) {
        return generate(username, blockWeeks, PlanSplit.PPL, SetTechnique.STRAIGHT_SETS);
    }

    @Transactional
    public GeneratedPlanResponse generate(String username, int blockWeeks, PlanSplit split) {
        return generate(username, blockWeeks, split, SetTechnique.STRAIGHT_SETS);
    }

    @Transactional
    public GeneratedPlanResponse generate(
            String username, int blockWeeks, PlanSplit split, SetTechnique technique) {
        validateBlockWeeks(blockWeeks);
        TrainingProfile profile = profileService.getEntity(username);
        validateProfile(profile);
        if (split == null) split = PlanSplit.PPL;
        if (technique == null) technique = SetTechnique.STRAIGHT_SETS;
        validateTechniqueSafety(profile, split, technique);

        UserAccount account = accountService.getAccount(username);
        Set<Long> blockedExerciseIds = feedbackRepository.findByAccount(account).stream()
                .map(ExerciseFeedback::getWgerExerciseId)
                .collect(java.util.stream.Collectors.toSet());

        List<RoutineResponse> routines = new ArrayList<>();
        Set<Long> usedExerciseIds = new HashSet<>();
        List<DayOfWeek> weekdays = profile.getAvailableWeekdays().stream()
                .sorted()
                .toList();

        for (int index = 0; index < weekdays.size(); index++) {
            DayOfWeek weekday = weekdays.get(index);
            String dayName = splitDayName(split, index);
            routines.add(routineService.createRoutine(
                    toRoutineRequest(profile, dayName, weekday, blockWeeks,
                            usedExerciseIds, blockedExerciseIds, split, technique),
                    account.getId()));
        }

        return new GeneratedPlanResponse(
                "Profile " + split.name().replace('_', ' '),
                split,
                blockWeeks,
                routines,
                weeklyVolumeTargets(profile));
    }

    public VolumeTargetsResponse volumeTargets(String username, int blockWeeks) {
        validateBlockWeeks(blockWeeks);
        TrainingProfile profile = profileService.getEntity(username);
        validateProfile(profile);
        return new VolumeTargetsResponse(
                blockWeeks,
                weeklyVolumeTargets(profile),
                MAX_HARD_SETS_PER_MUSCLE_PER_WEEK);
    }

    private RoutineRequest toRoutineRequest(
            TrainingProfile profile,
            String dayName,
            DayOfWeek weekday,
            int blockWeeks,
            Set<Long> usedExerciseIds,
            Set<Long> blockedExerciseIds,
            PlanSplit split,
            SetTechnique technique) {
        List<String> categories = splitCategories(split, dayName);

        addPrioritySlots(categories, profile.getPriorityMuscles(), split);
        categories = fitDuration(categories, profile.getSessionDurationMinutes());
        int sets = baseSets(profile.getExperience());
        int reps = targetReps(profile.getGoal());
        int restSeconds = targetRest(profile.getGoal());
        if (split == PlanSplit.DORIAN_YATES_HIT) {
            sets = 2;
            reps = 6;
            restSeconds = 180;
        }
        if (split == PlanSplit.RONNIE_COLEMAN) {
            sets = Math.max(sets, 3);
            restSeconds = Math.max(restSeconds, 150);
        }
        if (split == PlanSplit.CBUM_CLASSIC) {
            restSeconds = Math.max(restSeconds, 120);
        }
        final int prescriptionSets = sets;
        final int prescriptionReps = reps;
        final int prescriptionRestSeconds = restSeconds;
        List<Integer> pairedIndices = pairedExerciseIndices(categories, technique);
        if (isPairedTechnique(technique) && pairedIndices.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "The selected split does not provide suitable exercises for " + technique);
        }

        List<RoutineExerciseRequest> prescribedExercises = new ArrayList<>();
        for (int index = 0; index < categories.size(); index++) {
            boolean paired = pairedIndices.contains(index);
            SetTechnique exerciseTechnique = paired
                    || (!isPairedTechnique(technique) && index == categories.size() - 1)
                            ? technique : SetTechnique.STRAIGHT_SETS;
            int exerciseSets = exerciseTechnique == SetTechnique.FST_7 ? 7
                    : exerciseTechnique == SetTechnique.GERMAN_VOLUME ? 10
                    : exerciseTechnique == SetTechnique.WIDOWMAKER
                            || exerciseTechnique == SetTechnique.DROP_SET
                            || exerciseTechnique == SetTechnique.MECHANICAL_DROP_SET
                            || exerciseTechnique == SetTechnique.REST_PAUSE
                            || exerciseTechnique == SetTechnique.MYO_REPS
                                    ? 1 : prescriptionSets;
            int exerciseReps = exerciseTechnique == SetTechnique.GERMAN_VOLUME ? 10
                    : exerciseTechnique == SetTechnique.WIDOWMAKER ? 20 : prescriptionReps;
            RoutineExerciseRequest prescribedExercise = pickExercise(
                    categories.get(index),
                    exerciseSets,
                    exerciseReps,
                    prescriptionRestSeconds,
                    profile.getEquipment(),
                    usedExerciseIds,
                    blockedExerciseIds,
                    exerciseTechnique);
            if (paired) {
                prescribedExercise.setGroupId("generated-group-1");
                prescribedExercise.setGroupOrder(pairedIndices.indexOf(index) + 1);
            }
            prescribedExercises.add(prescribedExercise);
        }

        int sessionMinutes = profile.getSessionDurationMinutes();
        int estimatedSeconds = Math.min(sessionMinutes * 60, 99999);
        return new RoutineRequest(
                split.name() + " " + dayName + " (" + weekday + ")",
                blockWeeks + "-week plan adapted to profile",
                estimatedSeconds,
                Set.of(weekday),
                prescribedExercises);
    }

    private String splitDayName(PlanSplit split, int index) {
        return switch (split) {
            case PPL -> switch (index % 3) {
                case 0 -> "Push";
                case 1 -> "Pull";
                default -> "Legs";
            };
            case UPPER_LOWER -> index % 2 == 0 ? "Upper" : "Lower";
            case FULL_BODY -> "Full Body";
            case CUSTOM -> "Custom " + switch (index % 3) {
                case 0 -> "A";
                case 1 -> "B";
                default -> "C";
            };
            case ARNOLD_SPLIT -> index % 6 < 2 ? "Chest & Back"
                    : index % 6 < 4 ? "Shoulders & Arms" : "Legs";
            case RONNIE_COLEMAN -> index % 6 < 2 ? "Back, Biceps & Shoulders"
                    : index % 6 < 4 ? "Legs" : "Chest & Triceps";
            case CBUM_CLASSIC, BRO_SPLIT -> switch (index % 5) {
                case 0 -> "Chest";
                case 1 -> "Back";
                case 2 -> "Shoulders";
                case 3 -> "Legs";
                default -> "Arms";
            };
            case DORIAN_YATES_HIT -> switch (index % 4) {
                case 0 -> "Shoulders, Triceps & Abs";
                case 1 -> "Back";
                case 2 -> "Chest & Biceps";
                default -> "Legs";
            };
            case PHUL -> switch (index % 4) {
                case 0 -> "Upper Power";
                case 1 -> "Lower Power";
                case 2 -> "Upper Hypertrophy";
                default -> "Lower Hypertrophy";
            };
            case PHAT -> switch (index % 5) {
                case 0 -> "Upper Power";
                case 1 -> "Lower Power";
                case 2 -> "Back & Shoulders";
                case 3 -> "Legs";
                default -> "Chest & Arms";
            };
            case TORSO_LIMBS -> index % 2 == 0 ? "Torso" : "Limbs";
            case PUSH_PULL -> index % 2 == 0 ? "Push" : "Pull";
            case PPL_UPPER_LOWER -> switch (index % 5) {
                case 0 -> "Push";
                case 1 -> "Pull";
                case 2 -> "Legs";
                case 3 -> "Upper";
                default -> "Lower";
            };
        };
    }

    private List<String> splitCategories(PlanSplit split, String dayName) {
        if (split == PlanSplit.PPL) {
            return switch (dayName) {
                case "Push" -> new ArrayList<>(List.of("Chest", "Chest", "Shoulders", "Arms"));
                case "Pull" -> new ArrayList<>(List.of("Back", "Back", "Arms"));
                default -> new ArrayList<>(List.of("Legs", "Legs", "Calves"));
            };
        }
        if (split == PlanSplit.UPPER_LOWER) {
            if (dayName.equals("Upper")) {
                return new ArrayList<>(List.of("Chest", "Chest", "Back", "Back", "Shoulders", "Arms"));
            }
            return new ArrayList<>(List.of("Legs", "Legs", "Calves", "Abs"));
        }
        if (split == PlanSplit.FULL_BODY) {
            return new ArrayList<>(List.of("Chest", "Back", "Legs", "Shoulders", "Arms", "Calves", "Abs"));
        }
        if (split == PlanSplit.ARNOLD_SPLIT) {
            if (dayName.equals("Chest & Back")) return new ArrayList<>(List.of("Chest", "Chest", "Back", "Back"));
            if (dayName.equals("Shoulders & Arms")) return new ArrayList<>(List.of("Shoulders", "Shoulders", "Arms", "Arms"));
            return new ArrayList<>(List.of("Legs", "Legs", "Calves"));
        }
        if (split == PlanSplit.RONNIE_COLEMAN) {
            if (dayName.startsWith("Back")) return new ArrayList<>(List.of("Back", "Back", "Arms", "Shoulders"));
            if (dayName.equals("Legs")) return new ArrayList<>(List.of("Legs", "Legs", "Calves"));
            return new ArrayList<>(List.of("Chest", "Chest", "Arms"));
        }
        if (split == PlanSplit.CBUM_CLASSIC || split == PlanSplit.BRO_SPLIT) {
            return switch (dayName) {
                case "Chest" -> new ArrayList<>(List.of("Chest", "Chest", "Chest"));
                case "Back" -> new ArrayList<>(List.of("Back", "Back", "Back"));
                case "Shoulders" -> new ArrayList<>(List.of("Shoulders", "Shoulders", "Shoulders", "Abs"));
                case "Legs" -> new ArrayList<>(List.of("Legs", "Legs", "Legs", "Calves"));
                default -> new ArrayList<>(List.of("Arms", "Arms", "Arms"));
            };
        }
        if (split == PlanSplit.DORIAN_YATES_HIT) {
            if (dayName.startsWith("Shoulders")) return new ArrayList<>(List.of("Shoulders", "Shoulders", "Arms", "Abs"));
            if (dayName.equals("Back")) return new ArrayList<>(List.of("Back", "Back", "Back"));
            if (dayName.startsWith("Chest")) return new ArrayList<>(List.of("Chest", "Chest", "Arms"));
            return new ArrayList<>(List.of("Legs", "Legs", "Legs", "Calves"));
        }
        if (split == PlanSplit.PHUL) {
            if (dayName.startsWith("Upper")) return new ArrayList<>(List.of("Chest", "Chest", "Back", "Back", "Shoulders", "Arms"));
            return new ArrayList<>(List.of("Legs", "Legs", "Calves", "Abs"));
        }
        if (split == PlanSplit.PHAT) {
            if (dayName.equals("Upper Power")) return new ArrayList<>(List.of("Chest", "Back", "Shoulders"));
            if (dayName.equals("Lower Power")) return new ArrayList<>(List.of("Legs", "Legs"));
            if (dayName.startsWith("Back")) return new ArrayList<>(List.of("Back", "Back", "Shoulders"));
            if (dayName.equals("Legs")) return new ArrayList<>(List.of("Legs", "Legs", "Legs", "Calves"));
            return new ArrayList<>(List.of("Chest", "Chest", "Arms", "Arms"));
        }
        if (split == PlanSplit.TORSO_LIMBS) {
            if (dayName.equals("Torso")) return new ArrayList<>(List.of("Chest", "Chest", "Back", "Back", "Shoulders"));
            return new ArrayList<>(List.of("Legs", "Legs", "Arms", "Calves"));
        }
        if (split == PlanSplit.PUSH_PULL) {
            if (dayName.equals("Push")) return new ArrayList<>(List.of("Chest", "Chest", "Shoulders", "Arms", "Legs"));
            return new ArrayList<>(List.of("Back", "Back", "Arms", "Legs"));
        }
        if (split == PlanSplit.PPL_UPPER_LOWER) {
            if (dayName.equals("Push")) return new ArrayList<>(List.of("Chest", "Chest", "Shoulders", "Arms"));
            if (dayName.equals("Pull")) return new ArrayList<>(List.of("Back", "Back", "Arms"));
            if (dayName.equals("Legs")) return new ArrayList<>(List.of("Legs", "Legs", "Calves"));
            if (dayName.equals("Upper")) return new ArrayList<>(List.of("Chest", "Back", "Shoulders", "Arms"));
            return new ArrayList<>(List.of("Legs", "Legs", "Calves"));
        }

        return new ArrayList<>(List.of("Chest", "Back", "Legs", "Shoulders", "Arms", "Calves", "Abs"));
    }

    private List<String> fitDuration(List<String> categories, int sessionMinutes) {
        int maxExercises = sessionMinutes <= 45 ? 4 : sessionMinutes <= 75 ? 6 : 8;
        if (categories.size() <= maxExercises) return categories;
        return new ArrayList<>(categories.subList(0, maxExercises));
    }

    private RoutineExerciseRequest pickExercise(
            String category,
            int sets,
            int reps,
            int restSeconds,
            Set<Equipment> equipment,
            Set<Long> usedExerciseIds,
            Set<Long> blockedExerciseIds,
            SetTechnique technique) {
        List<ExerciseResponse> available = wgerClientService.getExercisesByCategory(category).stream()
                .filter(exercise -> !usedExerciseIds.contains(exercise.id()))
                .filter(exercise -> !blockedExerciseIds.contains(exercise.id()))
                .filter(exercise -> matchesEquipment(exercise.name(), equipment))
                .toList();

        if (available.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "No suitable available exercise for category: " + category);
        }

        ExerciseResponse exercise = available.get(
                ThreadLocalRandom.current().nextInt(available.size()));
        usedExerciseIds.add(exercise.id());
        RoutineExerciseRequest request = new RoutineExerciseRequest(
                exercise.id(), exercise.name(), sets, reps, restSeconds, category, 2);
        request.setTechnique(technique);
        request.setSegments(prescriptionSegments(technique, sets, reps, restSeconds));
        if (technique == SetTechnique.PYRAMID_ASCENDING
                || technique == SetTechnique.PYRAMID_DESCENDING
                || technique == SetTechnique.REVERSE_PYRAMID) {
            request.setTechniqueParams("{\"warmups\":1,\"backoff\":1}");
        }
        if (technique == SetTechnique.DROP_SET) {
            request.setTechniqueParams("{\"drops\":1,\"dropPercent\":20}");
        }
        if (technique == SetTechnique.REST_PAUSE) {
            request.setTechniqueParams("{\"pauseSeconds\":15,\"miniSets\":2}");
        }
        if (technique == SetTechnique.MYO_REPS) {
            request.setTechniqueParams("{\"activationReps\":15,\"miniSetReps\":5}");
        }
        if (technique == SetTechnique.TEMPO) {
            request.setTechniqueParams("{\"eccentricSeconds\":3,\"pauseSeconds\":1,\"concentricSeconds\":2}");
        }
        return request;
    }

    private List<SetPrescriptionSegmentRequest> prescriptionSegments(
            SetTechnique technique, int sets, int reps, int restSeconds) {
        List<SetPrescriptionSegmentRequest> segments = new ArrayList<>();
        switch (technique) {
            case PYRAMID_ASCENDING, PYRAMID_DESCENDING, REVERSE_PYRAMID -> {
                int segmentCount = Math.min(3, sets);
                for (int index = 0; index < segmentCount; index++) {
                    int repsOffset = 2 - index * 2;
                    int segmentReps = technique == SetTechnique.PYRAMID_ASCENDING
                            ? reps + repsOffset
                            : technique == SetTechnique.PYRAMID_DESCENDING
                                    ? reps - repsOffset : reps + index * 2;
                    double loadPercent = technique == SetTechnique.PYRAMID_ASCENDING
                            ? 70 + index * 10
                            : technique == SetTechnique.PYRAMID_DESCENDING
                                    ? 90 - index * 10 : 100 - index * 10;
                    int setCount = index == segmentCount - 1
                            ? sets - index : 1;
                    segments.add(segment(index + 1, setCount,
                            Math.max(1, segmentReps), loadPercent, 2, restSeconds));
                }
            }
            case DROP_SET -> {
                segments.add(segment(1, 1, reps, 100.0, 0, 0));
                segments.add(segment(2, 1, Math.max(1, reps / 2), 80.0, 0, 0));
            }
            case MECHANICAL_DROP_SET -> {
                segments.add(segment(1, 1, reps, 100.0, 0, 0));
                segments.add(segment(2, 1, Math.max(1, reps / 2), 100.0, 0, 0));
            }
            case REST_PAUSE -> {
                segments.add(segment(1, 1, reps, 100.0, 0, restSeconds));
                segments.add(segment(2, 1, Math.max(1, reps / 3), 100.0, 0, 15));
                segments.add(segment(3, 1, Math.max(1, reps / 3), 100.0, 0, 15));
            }
            case MYO_REPS -> {
                segments.add(segment(1, 1, Math.max(15, reps), 100.0, 1, restSeconds));
                segments.add(segment(2, 1, 5, 100.0, 1, 15));
                segments.add(segment(3, 1, 5, 100.0, 1, 15));
            }
            case CLUSTER_SET -> {
                segments.add(segment(1, 1, Math.max(1, reps / 3), 100.0, 2, 20));
                segments.add(segment(2, 1, Math.max(1, reps / 3), 100.0, 2, 20));
                segments.add(segment(3, 1, Math.max(1, reps - 2 * (reps / 3)), 100.0, 2, restSeconds));
            }
            case WIDOWMAKER -> segments.add(segment(1, 1, 20, null, 0, restSeconds));
            case FST_7 -> segments.add(segment(1, 7, reps, null, 1, 30));
            case GERMAN_VOLUME -> segments.add(segment(1, 10, 10, null, 1, restSeconds));
            default -> {
            }
        }
        return segments;
    }

    private SetPrescriptionSegmentRequest segment(
            int order, int setCount, int reps, Double loadPercent, int rir, int restSeconds) {
        return new SetPrescriptionSegmentRequest(
                order, setCount, reps, loadPercent, rir, restSeconds);
    }

    private List<Integer> pairedExerciseIndices(List<String> categories, SetTechnique technique) {
        int required = switch (technique) {
            case SUPERSET_ANTAGONIST, SUPERSET_SAME_MUSCLE,
                    PRE_EXHAUSTION, POST_EXHAUSTION -> 2;
            case TRI_SET -> 3;
            case GIANT_SET -> categories.size() >= 4 ? Math.min(6, categories.size()) : 0;
            case CIRCUIT -> categories.size() >= 2 ? Math.min(6, categories.size()) : 0;
            default -> 0;
        };
        if (required == 0 || categories.size() < required) return List.of();

        if (technique == SetTechnique.SUPERSET_ANTAGONIST) {
            int chest = categories.indexOf("Chest");
            int back = categories.indexOf("Back");
            return chest >= 0 && back >= 0 ? List.of(chest, back) : List.of();
        }
        if (technique == SetTechnique.SUPERSET_SAME_MUSCLE
                || technique == SetTechnique.PRE_EXHAUSTION
                || technique == SetTechnique.POST_EXHAUSTION) {
            for (int first = 0; first < categories.size(); first++) {
                for (int second = first + 1; second < categories.size(); second++) {
                    if (categories.get(first).equals(categories.get(second))) {
                        return List.of(first, second);
                    }
                }
            }
            return List.of();
        }
        List<Integer> indices = new ArrayList<>();
        for (int index = 0; index < required; index++) indices.add(index);
        return indices;
    }

    private boolean isPairedTechnique(SetTechnique technique) {
        return switch (technique) {
            case SUPERSET_ANTAGONIST, SUPERSET_SAME_MUSCLE, TRI_SET,
                    GIANT_SET, PRE_EXHAUSTION, POST_EXHAUSTION, CIRCUIT -> true;
            default -> false;
        };
    }

    private boolean matchesEquipment(String name, Set<Equipment> equipment) {
        if (equipment == null || equipment.isEmpty()) return true;
        String lowerName = name == null ? "" : name.toLowerCase();
        for (Equipment item : equipment) {
            boolean match = switch (item) {
                case BARBELL -> lowerName.contains("barbell");
                case DUMBBELL -> lowerName.contains("dumbbell");
                case MACHINE -> lowerName.contains("machine") || lowerName.contains("smith");
                case CABLE -> lowerName.contains("cable");
                case KETTLEBELL -> lowerName.contains("kettlebell");
                case RESISTANCE_BAND -> lowerName.contains("band");
                case BODYWEIGHT -> lowerName.contains("bodyweight")
                        || lowerName.contains("push-up")
                        || lowerName.contains("pull-up")
                        || lowerName.contains("dip")
                        || lowerName.contains("plank");
            };
            if (match) return true;
        }
        return !lowerName.matches(".*(barbell|dumbbell|machine|smith|cable|kettlebell|band|push-up|pull-up|dip|plank).*");
    }

    private void addPrioritySlots(
            List<String> categories,
            Set<PriorityMuscle> priorities,
            PlanSplit split) {
        if (priorities == null) return;
        if (priorities.contains(PriorityMuscle.CHEST)
                && categories.contains("Chest")) categories.add("Chest");
        if (priorities.contains(PriorityMuscle.BACK)
                && categories.contains("Back")) categories.add("Back");
        if (priorities.contains(PriorityMuscle.SHOULDERS)
                && categories.contains("Shoulders")) categories.add("Shoulders");
        if (priorities.contains(PriorityMuscle.ARMS)
                && categories.contains("Arms")) categories.add("Arms");
        if ((priorities.contains(PriorityMuscle.LEGS)
                || priorities.contains(PriorityMuscle.GLUTES))
                && categories.contains("Legs")) categories.add("Legs");
        if (priorities.contains(PriorityMuscle.CALVES)
                && categories.contains("Calves")) categories.add("Calves");
        if (split == PlanSplit.CUSTOM) {
            for (PriorityMuscle priority : priorities) {
                String category = switch (priority) {
                    case CHEST -> "Chest";
                    case BACK -> "Back";
                    case SHOULDERS -> "Shoulders";
                    case ARMS -> "Arms";
                    case LEGS, GLUTES -> "Legs";
                    case CALVES -> "Calves";
                    case ABS -> "Abs";
                };
                if (!categories.contains(category)) categories.add(category);
            }
        }
    }

    private Map<String, Integer> weeklyVolumeTargets(TrainingProfile profile) {
        Map<String, Integer> targets = new LinkedHashMap<>();
        int base = switch (profile.getExperience()) {
            case BEGINNER -> 10;
            case INTERMEDIATE -> 14;
            case ADVANCED -> 16;
        };

        for (String muscle : List.of("CHEST", "BACK", "SHOULDERS", "ARMS", "LEGS", "CALVES", "ABS")) {
            int target = base;
            if (profile.getPriorityMuscles() != null) {
                boolean priority = switch (muscle) {
                    case "CHEST" -> profile.getPriorityMuscles().contains(PriorityMuscle.CHEST);
                    case "BACK" -> profile.getPriorityMuscles().contains(PriorityMuscle.BACK);
                    case "SHOULDERS" -> profile.getPriorityMuscles().contains(PriorityMuscle.SHOULDERS);
                    case "ARMS" -> profile.getPriorityMuscles().contains(PriorityMuscle.ARMS);
                    case "LEGS" -> profile.getPriorityMuscles().contains(PriorityMuscle.LEGS)
                            || profile.getPriorityMuscles().contains(PriorityMuscle.GLUTES);
                    case "CALVES" -> profile.getPriorityMuscles().contains(PriorityMuscle.CALVES);
                    case "ABS" -> profile.getPriorityMuscles().contains(PriorityMuscle.ABS);
                    default -> false;
                };
                if (priority) target += 4;
            }
            targets.put(muscle, Math.min(target, MAX_HARD_SETS_PER_MUSCLE_PER_WEEK));
        }
        return targets;
    }

    private int baseSets(ExperienceLevel experience) {
        if (experience == ExperienceLevel.ADVANCED) return 4;
        if (experience == ExperienceLevel.BEGINNER) return 2;
        return 3;
    }

    private int targetReps(TrainingGoal goal) {
        if (goal == TrainingGoal.STRENGTH) return 6;
        if (goal == TrainingGoal.ENDURANCE) return 15;
        return 10;
    }

    private int targetRest(TrainingGoal goal) {
        if (goal == TrainingGoal.STRENGTH) return 180;
        if (goal == TrainingGoal.ENDURANCE) return 60;
        return 90;
    }

    private void validateProfile(TrainingProfile profile) {
        if (profile.getAvailableWeekdays() == null || profile.getAvailableWeekdays().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "Training profile must include at least one available weekday");
        }
        if (profile.getSessionDurationMinutes() == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "Training profile must include sessionDurationMinutes");
        }
        if (profile.getExperience() == null || profile.getGoal() == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "Training profile must include experience and goal");
        }
    }

    private void validateBlockWeeks(int blockWeeks) {
        if (blockWeeks < 4 || blockWeeks > 6) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "blockWeeks must be between 4 and 6");
        }
    }

    private void validateTechniqueSafety(
            TrainingProfile profile,
            PlanSplit split,
            SetTechnique technique) {
        ExperienceLevel experience = profile.getExperience();
        if (experience == ExperienceLevel.BEGINNER
                && Set.of(
                        SetTechnique.DROP_SET,
                        SetTechnique.MECHANICAL_DROP_SET,
                        SetTechnique.REST_PAUSE,
                        SetTechnique.MYO_REPS,
                        SetTechnique.WIDOWMAKER,
                        SetTechnique.GIANT_SET,
                        SetTechnique.NEGATIVES,
                        SetTechnique.FORCED_REPS,
                        SetTechnique.CHEAT_REPS,
                        SetTechnique.BLOOD_FLOW_RESTRICTION,
                        SetTechnique.GERMAN_VOLUME)
                        .contains(technique)) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "Technique requires intermediate or advanced experience: " + technique);
        }
        if ((technique == SetTechnique.FST_7 || technique == SetTechnique.GERMAN_VOLUME)
                && experience != ExperienceLevel.ADVANCED) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    technique + " requires advanced experience due to its concentrated volume");
        }
        if (split == PlanSplit.DORIAN_YATES_HIT
                && experience != ExperienceLevel.ADVANCED) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "DORIAN_YATES_HIT requires advanced experience");
        }
        if (split == PlanSplit.RONNIE_COLEMAN
                && experience == ExperienceLevel.BEGINNER) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "RONNIE_COLEMAN requires intermediate or advanced experience");
        }
        if (Set.of(SetTechnique.FORCED_REPS, SetTechnique.NEGATIVES)
                .contains(technique)
                && experience == ExperienceLevel.INTERMEDIATE) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "Technique requires advanced experience: " + technique);
        }
    }
}
