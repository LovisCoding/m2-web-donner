package fr.donner.repo;

import fr.donner.domain.Favorite;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

public interface FavoriteRepository extends JpaRepository<Favorite, Long> {

    boolean existsByPersonIdAndListingId(Long personId, Long listingId);

    List<Favorite> findByPersonIdOrderByIdDesc(Long personId);

    Page<Favorite> findByPersonIdOrderByIdDesc(Long personId, Pageable pageable);

    @Transactional
    void deleteByPersonIdAndListingId(Long personId, Long listingId);
}
