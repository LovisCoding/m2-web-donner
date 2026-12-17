package fr.donner;

import static org.assertj.core.api.Assertions.assertThat;

import fr.donner.domain.DeliveryMode;
import fr.donner.domain.ItemState;
import fr.donner.domain.Listing;
import fr.donner.domain.Person;
import fr.donner.repo.ListingRepository;
import fr.donner.repo.PersonRepository;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

@DataJpaTest
class ListingRepositoryTests {

    @Autowired
    private PersonRepository people;

    @Autowired
    private ListingRepository listings;

    @Test
    void savesListingWithKeywordsAndFindsItByOwner() {
        Person camille = people.save(new Person("Camille", "camille@example.fr"));
        listings.save(new Listing("Chaise", "En bois", ItemState.BON, "Lyon",
                DeliveryMode.MAIN_PROPRE, camille, Set.of("meuble")));

        var found = listings.findByOwnerIdOrderByPublishedAtDesc(camille.getId());

        assertThat(found).hasSize(1);
        assertThat(found.get(0).getKeywords()).containsExactly("meuble");
    }
}
