package com.ludwind.training_api.routine.service;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.ludwind.training_api.routine.dto.SetPrescriptionSegmentRequest;
import com.ludwind.training_api.routine.entity.SetTechnique;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

public final class TechniqueParameterValidator {
    private static final ObjectMapper JSON_MAPPER = new ObjectMapper();

    private TechniqueParameterValidator() {
    }

    public static void validatePrescription(
            SetTechnique technique,
            String rawParams,
            List<SetPrescriptionSegmentRequest> segments) {
        JsonNode params = parseAndValidate(technique, rawParams);
        if (params == null)
            return;

        switch (technique) {
            case DROP_SET -> {
                JsonNode drops = params.get("drops");
                if (!segments.isEmpty() && drops.intValue() != segments.size() - 1) {
                    throw invalid(technique,
                            "drops must match the number of drop segments");
                }
                JsonNode dropPercent = params.get("dropPercent");
                if (segments.size() > 1) {
                    for (int index = 1; index < segments.size(); index++) {
                        Double previous = segments.get(index - 1).getLoadPercent();
                        Double current = segments.get(index).getLoadPercent();
                        if (previous != null && current != null && previous > 0) {
                            double actualDrop = (previous - current) * 100.0 / previous;
                            if (Math.abs(actualDrop - dropPercent.doubleValue()) > 0.1) {
                                throw invalid(technique,
                                        "dropPercent must match segment load reductions");
                            }
                        }
                    }
                }
            }
            case REST_PAUSE -> {
                JsonNode miniSets = params.get("miniSets");
                if (!segments.isEmpty() && miniSets.intValue() != segments.size() - 1) {
                    throw invalid(technique,
                            "miniSets must match the number of mini-set segments");
                }
                JsonNode pauseSeconds = params.get("pauseSeconds");
                if (segments.size() > 1 && segments.stream().skip(1)
                        .anyMatch(segment -> segment.getRestSeconds() != pauseSeconds.intValue())) {
                    throw invalid(technique,
                            "pauseSeconds must match mini-set segment rests");
                }
            }
            case MYO_REPS -> {
                JsonNode activationReps = params.get("activationReps");
                JsonNode miniSetReps = params.get("miniSetReps");
                if (!segments.isEmpty()
                        && (segments.getFirst().getReps() != activationReps.intValue()
                                || segments.stream().skip(1)
                                        .anyMatch(segment -> segment.getReps() != miniSetReps.intValue()))) {
                    throw invalid(technique,
                            "reps must match activation and mini-set parameters");
                }
            }
            case WIDOWMAKER -> {
                if (!segments.isEmpty()
                        && segments.getFirst().getReps() != params.get("targetReps").intValue()) {
                    throw invalid(technique, "targetReps must match its segment");
                }
            }
            case FST_7, GERMAN_VOLUME -> {
                if (!segments.isEmpty()
                        && segments.getFirst().getRestSeconds() != params.get("restSeconds").intValue()) {
                    throw invalid(technique, "restSeconds must match its segment");
                }
            }
            default -> {
            }
        }
    }

    public static void validatePerformed(
            SetTechnique technique,
            String prescribedParams,
            String performedParams) {
        JsonNode prescribed = parseAndValidate(technique, prescribedParams);
        JsonNode performed = parseAndValidate(technique, performedParams);
        if (prescribed == null)
            return;
        if (performed == null) {
            throw invalid(technique,
                    "performed techniqueParams are required by the routine prescription");
        }

        for (String field : prescribed.propertyNames()) {
            if (!prescribed.get(field).equals(performed.get(field))) {
                throw invalid(technique,
                        "performed " + field + " does not match the routine prescription");
            }
        }
    }

    public static void validate(SetTechnique technique, String rawParams) {
        parseAndValidate(technique, rawParams);
    }

    private static JsonNode parseAndValidate(SetTechnique technique, String rawParams) {
        if (rawParams == null || rawParams.isBlank())
            return null;

        JsonNode params;
        try {
            params = JSON_MAPPER.readTree(rawParams);
        } catch (JacksonException exception) {
            throw invalid(technique, "techniqueParams must be a valid JSON object");
        }
        if (params == null || !params.isObject()) {
            throw invalid(technique, "techniqueParams must be a valid JSON object");
        }

        Set<String> fields = switch (technique) {
            case STRAIGHT_SETS, SUPERSET_ANTAGONIST, SUPERSET_SAME_MUSCLE,
                    TRI_SET, GIANT_SET, PRE_EXHAUSTION, POST_EXHAUSTION, CIRCUIT ->
                Set.of();
            case PYRAMID_ASCENDING, PYRAMID_DESCENDING, REVERSE_PYRAMID ->
                Set.of("warmups", "backoff");
            case DROP_SET -> Set.of("drops", "dropPercent");
            case MECHANICAL_DROP_SET -> Set.of("variationNames");
            case REST_PAUSE -> Set.of("pauseSeconds", "miniSets");
            case MYO_REPS -> Set.of("activationReps", "miniSetReps");
            case CLUSTER_SET -> Set.of("intraClusterRestSeconds");
            case WIDOWMAKER -> Set.of("targetReps", "breathingPauses");
            case LENGTHENED_PARTIALS -> Set.of("partialReps", "position");
            case ONE_AND_HALF_REPS -> Set.of("halfRepPosition");
            case TEMPO -> Set.of("eccentricSeconds", "pauseSeconds", "concentricSeconds");
            case NEGATIVES -> Set.of("eccentricSeconds", "assistedConcentric");
            case FORCED_REPS -> Set.of("assistedReps", "spotterPresent");
            case CHEAT_REPS -> Set.of("cheatReps", "controlled");
            case PAUSED_REPS -> Set.of("pauseSeconds", "pausePosition");
            case FST_7, GERMAN_VOLUME -> Set.of("restSeconds");
            case EMOM -> Set.of("intervalSeconds", "durationMinutes", "repsPerInterval");
            case AMRAP -> Set.of("timeCapSeconds");
            case BLOOD_FLOW_RESTRICTION -> Set.of("loadPercent", "reps", "safetyReviewed");
        };
        rejectUnknownFields(params, fields, technique);
        validateFields(technique, params);
        return params;
    }

    private static void validateFields(SetTechnique technique, JsonNode params) {
        switch (technique) {
            case PYRAMID_ASCENDING, PYRAMID_DESCENDING, REVERSE_PYRAMID -> {
                integer(params, "warmups", 0, 5, technique, false);
                integer(params, "backoff", 0, 5, technique, false);
            }
            case DROP_SET -> {
                integer(params, "drops", 1, 3, technique, true);
                number(params, "dropPercent", 20, 30, technique, true);
            }
            case MECHANICAL_DROP_SET -> stringArray(params, "variationNames", 2, 4, technique, true);
            case REST_PAUSE -> {
                integer(params, "pauseSeconds", 10, 20, technique, true);
                integer(params, "miniSets", 1, 2, technique, true);
            }
            case MYO_REPS -> {
                integer(params, "activationReps", 12, 20, technique, true);
                integer(params, "miniSetReps", 3, 5, technique, true);
            }
            case CLUSTER_SET -> integer(params, "intraClusterRestSeconds", 15, 30, technique, true);
            case WIDOWMAKER -> {
                integer(params, "targetReps", 20, 20, technique, true);
                integer(params, "breathingPauses", 0, 20, technique, false);
            }
            case LENGTHENED_PARTIALS -> {
                integer(params, "partialReps", 1, 30, technique, true);
                textChoice(params, "position", technique, true, "STRETCHED");
            }
            case ONE_AND_HALF_REPS ->
                textChoice(params, "halfRepPosition", technique, true, "BOTTOM", "TOP");
            case TEMPO -> {
                integer(params, "eccentricSeconds", 1, 10, technique, true);
                integer(params, "pauseSeconds", 0, 10, technique, true);
                integer(params, "concentricSeconds", 1, 10, technique, true);
            }
            case NEGATIVES -> {
                integer(params, "eccentricSeconds", 3, 10, technique, true);
                booleanValue(params, "assistedConcentric", technique, true);
            }
            case FORCED_REPS -> {
                integer(params, "assistedReps", 1, 3, technique, true);
                booleanValue(params, "spotterPresent", technique, true);
            }
            case CHEAT_REPS -> {
                integer(params, "cheatReps", 1, 5, technique, true);
                booleanValue(params, "controlled", technique, true);
            }
            case PAUSED_REPS -> {
                integer(params, "pauseSeconds", 1, 10, technique, true);
                textChoice(params, "pausePosition", technique, true, "BOTTOM", "TOP", "MIDRANGE");
            }
            case FST_7 -> integer(params, "restSeconds", 30, 45, technique, true);
            case GERMAN_VOLUME -> integer(params, "restSeconds", 60, 90, technique, true);
            case EMOM -> {
                integer(params, "intervalSeconds", 20, 300, technique, true);
                integer(params, "durationMinutes", 1, 30, technique, true);
                integer(params, "repsPerInterval", 1, 30, technique, true);
            }
            case AMRAP -> integer(params, "timeCapSeconds", 10, 600, technique, true);
            case BLOOD_FLOW_RESTRICTION -> {
                number(params, "loadPercent", 20, 30, technique, true);
                integer(params, "reps", 15, 30, technique, true);
                booleanValue(params, "safetyReviewed", technique, true);
            }
            case STRAIGHT_SETS, SUPERSET_ANTAGONIST, SUPERSET_SAME_MUSCLE,
                    TRI_SET, GIANT_SET, PRE_EXHAUSTION, POST_EXHAUSTION, CIRCUIT -> {
                if (!params.isEmpty()) {
                    throw invalid(technique, "does not define technique-specific parameters");
                }
            }
        }
    }

    private static void rejectUnknownFields(
            JsonNode params, Set<String> allowed, SetTechnique technique) {
        for (String field : params.propertyNames()) {
            if (!allowed.contains(field)) {
                throw invalid(technique, "does not support parameter: " + field);
            }
        }
    }

    private static void integer(
            JsonNode params,
            String field,
            int minimum,
            int maximum,
            SetTechnique technique,
            boolean required) {
        JsonNode value = params.get(field);
        if (value == null && required)
            throw invalid(technique, field + " is required");
        if (value != null
                && (!value.isIntegralNumber()
                        || value.intValue() < minimum
                        || value.intValue() > maximum)) {
            throw invalid(technique,
                    field + " must be an integer between " + minimum + " and " + maximum);
        }
    }

    private static void number(
            JsonNode params,
            String field,
            double minimum,
            double maximum,
            SetTechnique technique,
            boolean required) {
        JsonNode value = params.get(field);
        if (value == null && required)
            throw invalid(technique, field + " is required");
        if (value != null
                && (!value.isNumber()
                        || value.doubleValue() < minimum
                        || value.doubleValue() > maximum)) {
            throw invalid(technique,
                    field + " must be between " + minimum + " and " + maximum);
        }
    }

    private static void booleanValue(
            JsonNode params, String field, SetTechnique technique, boolean required) {
        JsonNode value = params.get(field);
        if (value == null && required)
            throw invalid(technique, field + " is required");
        if (value != null && !value.isBoolean()) {
            throw invalid(technique, field + " must be a boolean");
        }
        if (value != null && !value.booleanValue()) {
            throw invalid(technique, field + " must be true for this prescription");
        }
    }

    private static void textChoice(
            JsonNode params, String field, SetTechnique technique, boolean required, String... options) {
        JsonNode value = params.get(field);
        if (value == null && required)
            throw invalid(technique, field + " is required");
        if (value != null && (!value.isString()
                || Arrays.stream(options).noneMatch(option -> option.equals(value.stringValue())))) {
            throw invalid(technique, field + " must be one of " + String.join(", ", options));
        }
    }

    private static void stringArray(
            JsonNode params,
            String field,
            int minimumSize,
            int maximumSize,
            SetTechnique technique,
            boolean required) {
        JsonNode value = params.get(field);
        if (value == null && required)
            throw invalid(technique, field + " is required");
        if (value == null)
            return;
        if (!value.isArray() || value.size() < minimumSize || value.size() > maximumSize) {
            throw invalid(technique,
                    field + " must contain between " + minimumSize + " and " + maximumSize + " names");
        }
        Set<String> names = new HashSet<>();
        for (JsonNode name : value) {
            if (!name.isString() || name.stringValue().isBlank()
                    || !names.add(name.stringValue().trim().toLowerCase(Locale.ROOT))) {
                throw invalid(technique, field + " must contain unique, non-empty names");
            }
        }
    }

    private static ResponseStatusException invalid(SetTechnique technique, String message) {
        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST, technique + ": " + message);
    }
}
