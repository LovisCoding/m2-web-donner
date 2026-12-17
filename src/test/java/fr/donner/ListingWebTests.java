package fr.donner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.donner.domain.DeliveryMode;
import fr.donner.domain.ItemState;
import fr.donner.domain.Listing;
import fr.donner.domain.Person;
import fr.donner.repo.ListingRepository;
import fr.donner.repo.PersonRepository;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ListingWebTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ListingRepository listings;

    @Autowired
    private PersonRepository people;

    @BeforeEach
    void setUp() {
        listings.deleteAll();
        people.deleteAll();
        Person camille = people.save(new Person("Camille", "camille@example.fr"));
        listings.save(new Listing("Chaise en bois", "Solide", ItemState.BON, "Lyon",
                DeliveryMode.MAIN_PROPRE, camille, Set.of("meuble")));
        listings.save(new Listing("Vélo enfant", "Petites roues", ItemState.A_REPARER, "Paris",
                DeliveryMode.ENVOI, camille, Set.of("sport")));
    }

    @Test
    void listsAndFiltersListings() throws Exception {
        mvc.perform(get("/annonces"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Chaise en bois")))
                .andExpect(content().string(containsString("Vélo enfant")));

        mvc.perform(get("/annonces").param("zone", "lyon").param("motCle", "meuble"))
                .andExpect(content().string(containsString("Chaise en bois")))
                .andExpect(content().string(not(containsString("Vélo enfant"))));

        mvc.perform(get("/annonces").param("etat", "A_REPARER"))
                .andExpect(content().string(not(containsString("Chaise en bois"))));
    }

    @Test
    void showsDetailOr404() throws Exception {
        Long id = listings.findAll().get(0).getId();
        mvc.perform(get("/annonces/" + id)).andExpect(status().isOk());
        mvc.perform(get("/annonces/999999")).andExpect(status().isNotFound());
    }

    @Test
    void createsListingFromForm() throws Exception {
        mvc.perform(post("/annonces").with(user("camille@example.fr")).with(csrf())
                        .param("title", "Livres de cuisine")
                        .param("state", "TRES_BON")
                        .param("deliveryMode", "LES_DEUX")
                        .param("area", "Rouen")
                        .param("keywords", "livre, cuisine"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/annonces/*"));

        var created = listings.search("cuisine", null, null, "livre", Pageable.unpaged()).getContent();
        assertThat(created).hasSize(1);
        assertThat(created.get(0).getOwner().getEmail()).isEqualTo("camille@example.fr");
    }

    @Test
    void rejectsInvalidForm() throws Exception {
        mvc.perform(post("/annonces").with(user("camille@example.fr")).with(csrf()).param("title", ""))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Merci de corriger")));
    }
}
