package in.hundredmph.api.freepage;

import in.hundredmph.api.common.ApiException;
import in.hundredmph.api.common.ErrorCode;
import in.hundredmph.api.content.model.Exercise;
import in.hundredmph.api.domain.freepage.FreePage;
import in.hundredmph.api.domain.freepage.FreePageRepository;
import in.hundredmph.api.exercise.ExerciseLibrary;
import in.hundredmph.api.freepage.dto.FreePageResponse;
import in.hundredmph.api.freepage.dto.FreePageSettings;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class FreePageService {

    private final FreePageRepository repository;
    private final ExerciseLibrary library;

    public FreePageService(FreePageRepository repository, ExerciseLibrary library) {
        this.repository = repository;
        this.library = library;
    }

    /**
     * What a visitor sees. A movement hidden or unfilmed since it was picked
     * drops out by itself, and a page with nothing left to watch counts as off.
     */
    public FreePageResponse publicPage() {
        return repository.findById(FreePage.ID)
                .filter(FreePage::isPublished)
                .map(page -> new FreePageResponse(true, page.getTitle(), page.getIntro(),
                        watchable(page.getExerciseIds())))
                .filter(page -> !page.exercises().isEmpty())
                .orElseGet(FreePageResponse::off);
    }

    public FreePageSettings settings() {
        return repository.findById(FreePage.ID)
                .map(FreePageService::toSettings)
                .orElseGet(() -> new FreePageSettings(false, null, null, List.of()));
    }

    public FreePageSettings save(FreePageSettings request, String adminId) {
        String title = trimmed(request.title());
        List<String> exerciseIds = request.exerciseIds().stream().distinct().toList();

        for (String exerciseId : exerciseIds) {
            if (library.find(exerciseId).isEmpty()) {
                throw ApiException.of(ErrorCode.EXERCISE_NOT_FOUND, "No exercise with id " + exerciseId);
            }
        }
        if (request.published() && title == null) {
            throw ApiException.of(ErrorCode.VALIDATION_FAILED, "The page needs a name before it goes live");
        }
        if (request.published() && watchable(exerciseIds).isEmpty()) {
            throw ApiException.of(ErrorCode.VALIDATION_FAILED, "The page needs an exercise before it goes live");
        }

        FreePage page = new FreePage();
        page.setPublished(request.published());
        page.setTitle(title);
        page.setIntro(trimmed(request.intro()));
        page.setExerciseIds(exerciseIds);
        page.setUpdatedAt(Instant.now());
        page.setUpdatedBy(adminId);
        return toSettings(repository.save(page));
    }

    private List<Exercise> watchable(List<String> exerciseIds) {
        return exerciseIds.stream()
                .map(library::find)
                .flatMap(Optional::stream)
                .filter(Exercise::isPublished)
                .toList();
    }

    private static FreePageSettings toSettings(FreePage page) {
        return new FreePageSettings(page.isPublished(), page.getTitle(), page.getIntro(), page.getExerciseIds());
    }

    private static String trimmed(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
