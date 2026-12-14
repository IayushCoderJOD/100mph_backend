package in.hundredmph.api.domain.plan;

import in.hundredmph.api.domain.schedule.DayOfWeek;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/**
 * A member's training week, written by their physio.
 *
 * <p>Each day carries the exercises to be done that day with a prescription
 * for each, and notes for work without a video; a day with neither is rest,
 * and can carry its own text for the member. It is the week, not a row per date:
 * the app computes real dates from the template, and a repeating plan stored
 * as dated rows means writing a future that has not happened yet.
 *
 * <p>One document per member. There is no per-program copy any more — the
 * plan is written for the person, and a knee patient who also needs a hip
 * exercise on Tuesdays is the normal case.
 */
@Document(collection = "weekly_plans")
public class WeeklyPlan {

    @Id
    private String id;

    @Indexed(unique = true)
    @Field("user_id")
    private String userId;

    /** day → the work, in the order it is performed. Absent day means rest. */
    private Map<DayOfWeek, List<PlannedExercise>> days = new EnumMap<>(DayOfWeek.class);

    /** day → work that has no video, such as a run or a ride, one row each. */
    private Map<DayOfWeek, List<DayNote>> notes = new EnumMap<>(DayOfWeek.class);

    /** day → what a rest day says in place of the app's own rest text. Only rest days. */
    @Field("rest_days")
    private Map<DayOfWeek, RestDayText> restDays = new EnumMap<>(DayOfWeek.class);

    /** The staff member who last wrote it — shown to the client and audited. */
    @Field("updated_by")
    private String updatedBy;

    @Field("created_at")
    private Instant createdAt;

    @Field("updated_at")
    private Instant updatedAt;

    public record PlannedExercise(String exerciseId, int sortOrder, String prescription) {}

    public record DayNote(String activity, String duration, String intensity, String note) {}

    public record RestDayText(String title, String message) {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public Map<DayOfWeek, List<PlannedExercise>> getDays() { return days; }
    public void setDays(Map<DayOfWeek, List<PlannedExercise>> days) {
        this.days = days == null ? new EnumMap<>(DayOfWeek.class) : new EnumMap<>(days);
    }

    public Map<DayOfWeek, List<DayNote>> getNotes() { return notes == null ? Map.of() : notes; }
    public void setNotes(Map<DayOfWeek, List<DayNote>> notes) {
        this.notes = new EnumMap<>(DayOfWeek.class);
        if (notes != null) this.notes.putAll(notes);
    }

    public Map<DayOfWeek, RestDayText> getRestDays() { return restDays == null ? Map.of() : restDays; }
    public void setRestDays(Map<DayOfWeek, RestDayText> restDays) {
        this.restDays = new EnumMap<>(DayOfWeek.class);
        if (restDays != null) this.restDays.putAll(restDays);
    }

    public String getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(String updatedBy) { this.updatedBy = updatedBy; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    /** The work planned for a day; empty on a rest day. */
    public List<PlannedExercise> on(DayOfWeek day) {
        List<PlannedExercise> planned = days.get(day);
        return planned == null ? List.of() : planned;
    }

    public List<DayNote> notesOn(DayOfWeek day) {
        List<DayNote> rows = getNotes().get(day);
        return rows == null ? List.of() : rows;
    }

    /** A run or a ride is training too, so a day with only notes is not a rest day. */
    public boolean hasWorkOn(DayOfWeek day) {
        return !on(day).isEmpty() || !notesOn(day).isEmpty();
    }
}
