package in.hundredmph.api.plan.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;

/**
 * PUT the whole week. Days left out are rest, so a partial body is never
 * ambiguous. Order within a day is the order in the list.
 *
 * <p>{@code notes} and {@code rest_days} came later: a body without them
 * (an app build from before) leaves the stored ones as they are.
 */
public record UpdatePlanRequest(
        @NotNull Map<String, List<@Valid PlannedExerciseInput>> days,
        Map<String, @Size(max = 10) List<@NotNull @Valid DayNoteInput>> notes,
        Map<String, @Valid RestDayInput> restDays) {

    public record PlannedExerciseInput(
            @NotBlank String exerciseId,
            @NotBlank @Size(max = 200) String prescription) {}

    public record DayNoteInput(
            @NotBlank @Size(max = 60) String activity,
            @Size(max = 40) String duration,
            @Size(max = 60) String intensity,
            @Size(max = 200) String note) {}

    public record RestDayInput(
            @Size(max = 60) String title,
            @Size(max = 300) String message) {}
}
