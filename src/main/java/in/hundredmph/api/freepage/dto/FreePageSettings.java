package in.hundredmph.api.freepage.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** The admin's form, read and saved whole at /v1/admin/free-page. */
public record FreePageSettings(
        boolean published,
        @Size(max = 60) String title,
        @Size(max = 300) String intro,
        @NotNull @Size(max = 100) List<String> exerciseIds) {
}
