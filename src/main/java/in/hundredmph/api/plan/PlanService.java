package in.hundredmph.api.plan;

import in.hundredmph.api.common.ApiException;
import in.hundredmph.api.common.ErrorCode;
import in.hundredmph.api.domain.plan.WeeklyPlan.DayNote;
import in.hundredmph.api.domain.plan.WeeklyPlan.PlannedExercise;
import in.hundredmph.api.domain.plan.WeeklyPlan.RestDayText;
import in.hundredmph.api.domain.plan.WeeklyPlan;
import in.hundredmph.api.domain.plan.WeeklyPlanRepository;
import in.hundredmph.api.domain.schedule.DayOfWeek;
import in.hundredmph.api.domain.user.User;
import in.hundredmph.api.domain.user.UserRepository;
import in.hundredmph.api.domain.user.UserRole;
import in.hundredmph.api.exercise.ExerciseLibrary;
import in.hundredmph.api.plan.dto.UpdatePlanRequest;
import in.hundredmph.api.plan.dto.WeeklyPlanResponse.PlannedExerciseResponse;
import in.hundredmph.api.plan.dto.WeeklyPlanResponse;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * The member's week, as written by their physio.
 *
 * <p>A member who has not been given a plan yet reads an empty week rather
 * than an error — a fresh account is the normal state, not a fault — and the
 * app renders every day as rest until the coach fills it in.
 */
@Service
public class PlanService {

    private final WeeklyPlanRepository plans;
    private final UserRepository users;
    private final ExerciseLibrary exercises;

    public PlanService(WeeklyPlanRepository plans, UserRepository users, ExerciseLibrary exercises) {
        this.plans = plans;
        this.users = users;
        this.exercises = exercises;
    }

    public WeeklyPlanResponse forUser(String userId) {
        User member = requireMember(userId);
        return toResponse(member.getId(), plans.findByUserId(userId).orElse(null));
    }

    /** Replaces the whole week. Staff-only; the writer's id is recorded. */
    public WeeklyPlanResponse replace(String userId, String updatedBy, UpdatePlanRequest request) {
        User member = requireMember(userId);
        Map<DayOfWeek, List<PlannedExercise>> days = parseDays(request.days());

        Instant now = Instant.now();
        WeeklyPlan plan = plans.findByUserId(userId).orElseGet(() -> {
            WeeklyPlan fresh = new WeeklyPlan();
            fresh.setId(UUID.randomUUID().toString());
            fresh.setUserId(member.getId());
            fresh.setCreatedAt(now);
            return fresh;
        });

        // A body from an app build older than notes carries neither field, and
        // saving from it must not wipe what the coach wrote with a newer one.
        Map<DayOfWeek, List<DayNote>> notes =
                request.notes() == null ? plan.getNotes() : parseNotes(request.notes());
        Map<DayOfWeek, RestDayText> restDays = new EnumMap<>(DayOfWeek.class);
        restDays.putAll(request.restDays() == null ? plan.getRestDays() : parseRestDays(request.restDays()));

        plan.setDays(days);
        plan.setNotes(notes);
        // Rest-day text is only for rest days: a day that now has work drops it.
        restDays.keySet().removeIf(plan::hasWorkOn);
        plan.setRestDays(restDays);
        plan.setUpdatedBy(updatedBy);
        plan.setUpdatedAt(now);
        plans.save(plan);

        return toResponse(member.getId(), plan);
    }

    /** The work planned for a member on a date; empty on a rest day or with no plan. */
    public List<PlannedExercise> plannedOn(String userId, DayOfWeek day) {
        return plans.findByUserId(userId).map(plan -> plan.on(day)).orElse(List.of());
    }

    /** Exercises or notes: a day with only a run on it is still a training day. */
    public boolean hasWorkOn(String userId, DayOfWeek day) {
        return plans.findByUserId(userId).map(plan -> plan.hasWorkOn(day)).orElse(false);
    }

    /** Whether the coach has put any work on this member's week. */
    public boolean hasAnyWork(String userId) {
        return plans.findByUserId(userId)
                .map(plan -> DayOfWeek.ordered().stream().anyMatch(plan::hasWorkOn))
                .orElse(false);
    }

    // ---------------------------------------------------------------- helpers

    private Map<DayOfWeek, List<PlannedExercise>> parseDays(
            Map<String, List<UpdatePlanRequest.PlannedExerciseInput>> requested) {
        Map<DayOfWeek, List<PlannedExercise>> days = new EnumMap<>(DayOfWeek.class);

        for (Map.Entry<String, List<UpdatePlanRequest.PlannedExerciseInput>> entry : requested.entrySet()) {
            DayOfWeek day = dayFrom(entry.getKey());

            List<UpdatePlanRequest.PlannedExerciseInput> lines = entry.getValue();
            if (lines == null || lines.isEmpty()) continue;

            // The same movement twice in a day is a longer set, not two rows.
            Set<String> seen = new HashSet<>();
            List<PlannedExercise> planned = new ArrayList<>(lines.size());
            for (UpdatePlanRequest.PlannedExerciseInput line : lines) {
                String exerciseId = line.exerciseId().trim();
                if (exercises.find(exerciseId).isEmpty()) {
                    throw new ApiException(ErrorCode.EXERCISE_NOT_FOUND,
                            "No exercise with id " + exerciseId, Map.of("day", day.wire()));
                }
                if (!seen.add(exerciseId)) {
                    throw new ApiException(ErrorCode.VALIDATION_FAILED,
                            exerciseId + " appears twice on " + day.wire(), Map.of("day", day.wire()));
                }
                planned.add(new PlannedExercise(exerciseId, planned.size() + 1, line.prescription().trim()));
            }
            days.put(day, List.copyOf(planned));
        }

        return days;
    }

    private Map<DayOfWeek, List<DayNote>> parseNotes(Map<String, List<UpdatePlanRequest.DayNoteInput>> requested) {
        Map<DayOfWeek, List<DayNote>> notes = new EnumMap<>(DayOfWeek.class);
        for (Map.Entry<String, List<UpdatePlanRequest.DayNoteInput>> entry : requested.entrySet()) {
            DayOfWeek day = dayFrom(entry.getKey());
            List<UpdatePlanRequest.DayNoteInput> rows = entry.getValue();
            if (rows == null || rows.isEmpty()) continue;
            notes.put(day, rows.stream()
                    .map(row -> new DayNote(
                            row.activity().trim(), clean(row.duration()), clean(row.intensity()), clean(row.note())))
                    .toList());
        }
        return notes;
    }

    private Map<DayOfWeek, RestDayText> parseRestDays(Map<String, UpdatePlanRequest.RestDayInput> requested) {
        Map<DayOfWeek, RestDayText> restDays = new EnumMap<>(DayOfWeek.class);
        for (Map.Entry<String, UpdatePlanRequest.RestDayInput> entry : requested.entrySet()) {
            DayOfWeek day = dayFrom(entry.getKey());
            UpdatePlanRequest.RestDayInput text = entry.getValue();
            if (text == null) continue;
            String title = clean(text.title());
            String message = clean(text.message());
            // Both blank means the app's own rest text, which is the default anyway.
            if (title.isEmpty() && message.isEmpty()) continue;
            restDays.put(day, new RestDayText(title, message));
        }
        return restDays;
    }

    private static DayOfWeek dayFrom(String wire) {
        try {
            return DayOfWeek.from(wire);
        } catch (IllegalArgumentException ex) {
            throw new ApiException(ErrorCode.SCHEDULE_INVALID_DAY,
                    "Not a day of the week: " + wire, Map.of("day", wire));
        }
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }

    private WeeklyPlanResponse toResponse(String userId, WeeklyPlan plan) {
        // Every day present, Monday first, so the client never has to fill gaps.
        Map<String, List<PlannedExerciseResponse>> days = new LinkedHashMap<>();
        Map<String, List<DayNote>> notes = new LinkedHashMap<>();
        Map<String, RestDayText> restDays = new LinkedHashMap<>();
        for (DayOfWeek day : DayOfWeek.ordered()) {
            List<PlannedExercise> planned = plan == null ? List.of() : plan.on(day);
            days.put(day.wire(), planned.stream()
                    .map(line -> new PlannedExerciseResponse(
                            line.exerciseId(),
                            line.sortOrder(),
                            line.prescription(),
                            exercises.find(line.exerciseId()).orElse(null)))
                    .toList());
            notes.put(day.wire(), plan == null ? List.of() : plan.notesOn(day));
            RestDayText restText = plan == null ? null : plan.getRestDays().get(day);
            if (restText != null) restDays.put(day.wire(), restText);
        }

        if (plan == null) {
            return new WeeklyPlanResponse(userId, days, notes, restDays, null, null, null);
        }

        String updatedByName = Optional.ofNullable(plan.getUpdatedBy())
                .flatMap(users::findById)
                .map(User::getFullName)
                .orElse(null);

        return new WeeklyPlanResponse(
                userId, days, notes, restDays, plan.getUpdatedBy(), updatedByName, plan.getUpdatedAt());
    }

    private User requireMember(String userId) {
        User user = users.findById(userId)
                .filter(candidate -> !candidate.isDeleted())
                .orElseThrow(() -> ApiException.of(ErrorCode.NOT_FOUND, "No such user"));

        // Staff do not train here, so there is no week to read or write.
        if (user.getRole() != UserRole.MEMBER) {
            throw ApiException.of(ErrorCode.VALIDATION_FAILED, "Only a member has a training week");
        }
        return user;
    }
}
