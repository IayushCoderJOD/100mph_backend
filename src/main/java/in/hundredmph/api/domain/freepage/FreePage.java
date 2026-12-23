package in.hundredmph.api.domain.freepage;

import java.time.Instant;
import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/** The page anyone can open without an account. There is one, so its id is fixed. */
@Document(collection = "free_page")
public class FreePage {

    public static final String ID = "main";

    @Id
    private String id = ID;

    private boolean published;

    private String title;

    private String intro;

    /** In the order the visitor sees them. */
    @Field("exercise_ids")
    private List<String> exerciseIds = List.of();

    @Field("updated_at")
    private Instant updatedAt;

    @Field("updated_by")
    private String updatedBy;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public boolean isPublished() { return published; }
    public void setPublished(boolean published) { this.published = published; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getIntro() { return intro; }
    public void setIntro(String intro) { this.intro = intro; }

    public List<String> getExerciseIds() { return exerciseIds; }
    public void setExerciseIds(List<String> exerciseIds) { this.exerciseIds = exerciseIds; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    public String getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(String updatedBy) { this.updatedBy = updatedBy; }
}
