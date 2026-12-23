package in.hundredmph.api.content.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.util.List;

/**
 * A movement in the exercise library, as every screen reads it.
 *
 * <p>The library itself lives in Mongo (see
 * {@link in.hundredmph.api.exercise.ExerciseLibrary}): the authored catalogue
 * seeds it, and admins add to and edit it from the app. This record is the
 * shape on the wire and in the catalogue file alike.
 */
public record Exercise(
        String id,
        /** The program it was written for. Optional: category, not program, is how it is found. */
        String programId,
        String name,
        /** The first of {@code categories}, for app builds from before there could be several. */
        String category,
        /** Every shelf the picker shows it on, each one of ExerciseLibrary.CATEGORIES. */
        List<String> categories,
        /** One line on what it works, for the list and the guide subtitle. */
        String focus,
        /** A media key (demos/…mp4) resolved against the client's media host. Null until filmed. */
        String videoUrl,
        String thumbnailUrl,
        String prerequisites,
        String instructions,
        String purpose,
        /** The sets a coach starts from when adding it to a day, e.g. "3 x 12 reps". */
        String suggestedSets,
        /** Out of the picker. Still resolves on plans that already use it. */
        boolean hidden,
        /**
         * The video file has a sound track. The bundled demos never do; an
         * admin's upload keeps one only when they ask for it.
         */
        boolean videoHasSound,
        /** Members hear the video. Off plays it muted, even when the file has sound. */
        boolean soundOn) {

    /** The catalogue file and older documents only carry the single category. */
    public Exercise {
        if (categories == null || categories.isEmpty()) {
            categories = category == null ? List.of() : List.of(category);
        } else {
            categories = List.copyOf(categories);
        }
    }

    /** Offered in the picker: filmed, and not retired. Derived, so not on the wire. */
    @JsonIgnore
    public boolean isPublished() {
        return !hidden && videoUrl != null && !videoUrl.isBlank();
    }
}
