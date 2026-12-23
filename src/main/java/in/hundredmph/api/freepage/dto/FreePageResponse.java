package in.hundredmph.api.freepage.dto;

import in.hundredmph.api.content.model.Exercise;
import java.util.List;

/** GET /v1/free-page. While the page is off, everything but {@code published} is empty. */
public record FreePageResponse(boolean published, String title, String intro, List<Exercise> exercises) {

    public static FreePageResponse off() {
        return new FreePageResponse(false, null, null, List.of());
    }
}
