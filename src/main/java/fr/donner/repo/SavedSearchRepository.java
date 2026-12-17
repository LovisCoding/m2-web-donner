package fr.donner.repo;

import fr.donner.domain.SavedSearch;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SavedSearchRepository extends JpaRepository<SavedSearch, Long> {

    List<SavedSearch> findByPersonIdOrderByIdDesc(Long personId);

    List<SavedSearch> findByNotificationsTrue();
}
