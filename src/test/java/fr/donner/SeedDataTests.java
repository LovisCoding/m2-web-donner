package fr.donner;

import static org.assertj.core.api.Assertions.assertThat;

import fr.donner.repo.ListingRepository;
import fr.donner.repo.PersonRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;

@SpringBootTest(properties = "donner.demo-data=true")
class SeedDataTests {

    @Autowired
    private SeedData seedData;

    @Autowired
    private PersonRepository people;

    @Autowired
    private ListingRepository listings;

    @Autowired
    private PasswordEncoder encoder;

    @Test
    void createsDemoDataOnlyOnAnEmptyDatabase() {
        listings.deleteAll();
        people.deleteAll();

        seedData.run();
        assertThat(people.count()).isEqualTo(8);
        assertThat(listings.count()).isEqualTo(10);
        assertThat(encoder.matches("password",
                people.findByEmailIgnoreCase("camille@example.fr").orElseThrow().getPasswordHash())).isTrue();

        seedData.run();
        assertThat(people.count()).isEqualTo(8);
    }
}
