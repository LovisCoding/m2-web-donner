package fr.donner.service;

import fr.donner.domain.Listing;
import fr.donner.domain.SavedSearch;
import fr.donner.repo.SavedSearchRepository;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final SavedSearchRepository searches;

    public NotificationService(SavedSearchRepository searches) {
        this.searches = searches;
    }

    // shortcut: notification is a log line and scans all searches in memory, switch to mail + SQL filter if volume grows
    public List<SavedSearch> notifyMatchingSearches(Listing listing) {
        List<SavedSearch> matching = searches.findByNotificationsTrue().stream()
                .filter(search -> search.matches(listing))
                .filter(search -> !listing.isOwnedBy(search.getPerson().getEmail()))
                .toList();
        matching.forEach(search -> log.info("Notification à {} : nouvelle annonce '{}' pour la recherche {}",
                search.getPerson().getEmail(), listing.getTitle(), search.getId()));
        return matching;
    }
}
