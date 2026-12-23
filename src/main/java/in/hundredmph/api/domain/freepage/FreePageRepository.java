package in.hundredmph.api.domain.freepage;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface FreePageRepository extends MongoRepository<FreePage, String> {
}
