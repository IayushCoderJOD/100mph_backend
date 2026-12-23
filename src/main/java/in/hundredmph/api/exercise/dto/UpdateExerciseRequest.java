package in.hundredmph.api.exercise.dto;

import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * PATCH /v1/admin/exercises/{id}. Every field is optional; null leaves it
 * alone. {@code videoKey} and {@code thumbnailKey} attach a file that has
 * already been uploaded — the server checks the bucket before accepting it.
 * A blank {@code videoKey} removes the video and its poster.
 *
 * <p>A new video starts muted unless the same request turns {@code soundOn}
 * on, so a client that knows nothing about sound never makes one audible.
 */
public record UpdateExerciseRequest(
        @Size(max = 80) String name,
        /** What older app builds send. {@code categories} wins when both are there. */
        String category,
        List<String> categories,
        @Size(max = 100) String focus,
        @Size(max = 200) String prerequisites,
        @Size(max = 2000) String instructions,
        @Size(max = 2000) String purpose,
        @Size(max = 80) String suggestedSets,
        Boolean hidden,
        /** Blank removes the video (and its poster); the movement becomes a draft. */
        @Size(max = 300) String videoKey,
        /** Blank removes the poster. */
        @Size(max = 300) String thumbnailKey,
        /** Sent with {@code videoKey}: the new file has a sound track. Ignored without one. */
        Boolean videoHasSound,
        /** Members hear the video. Can only be turned on for a video that has sound. */
        Boolean soundOn) {
}
