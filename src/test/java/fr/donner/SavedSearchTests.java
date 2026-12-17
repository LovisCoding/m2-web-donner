package fr.donner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import fr.donner.domain.DeliveryMode;
import fr.donner.domain.ItemState;
import fr.donner.domain.Listing;
import fr.donner.domain.Person;
import fr.donner.domain.SavedSearch;
import fr.donner.repo.SavedSearchRepository;
import fr.donner.service.NotificationService;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SavedSearchTests {

    private final Person camille = new Person("Camille", "camille@example.fr");
    private final Person yanis = new Person("Yanis", "yanis@example.fr");
    private final Listing chaise = new Listing("Chaise en bois", "Solide", ItemState.BON, "Lyon 3e",
            DeliveryMode.MAIN_PROPRE, camille, Set.of("Meuble"));

    @Test
    void matchesLikeTheListingSearch() {
        assertThat(new SavedSearch(yanis, null, null, null, null).matches(chaise)).isTrue();
        assertThat(new SavedSearch(yanis, "SOLIDE", "lyon", ItemState.BON, "meuble").matches(chaise)).isTrue();
        assertThat(new SavedSearch(yanis, "table", null, null, null).matches(chaise)).isFalse();
        assertThat(new SavedSearch(yanis, null, "Paris", null, null).matches(chaise)).isFalse();
        assertThat(new SavedSearch(yanis, null, null, ItemState.NEUF, null).matches(chaise)).isFalse();
        assertThat(new SavedSearch(yanis, null, null, null, "meu").matches(chaise)).isFalse();
    }

    @Test
    void notifiesOnlyMatchingSearchesOfOtherPeople() {
        SavedSearch match = new SavedSearch(yanis, "chaise", null, null, null);
        SavedSearch other = new SavedSearch(yanis, "table", null, null, null);
        SavedSearch own = new SavedSearch(camille, "chaise", null, null, null);
        SavedSearchRepository repo = mock(SavedSearchRepository.class);
        when(repo.findByNotificationsTrue()).thenReturn(List.of(match, other, own));

        assertThat(new NotificationService(repo).notifyMatchingSearches(chaise)).containsExactly(match);
    }
}
