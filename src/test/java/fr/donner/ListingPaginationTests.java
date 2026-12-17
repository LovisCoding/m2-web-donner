package fr.donner;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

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
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ListingPaginationTests {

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
        listings.save(new Listing("Chaise", "En bois", ItemState.BON, "Lyon", DeliveryMode.MAIN_PROPRE,
                camille, Set.of("meuble")));
        listings.save(new Listing("Armoire", null, ItemState.NEUF, "Rouen", DeliveryMode.ENVOI, camille, Set.of()));
        listings.save(new Listing("Bureau", null, ItemState.BON, "Caen", DeliveryMode.ENVOI, camille, Set.of()));
    }

    @Test
    void apiListingsArePagedAndSorted() throws Exception {
        mvc.perform(get("/api/annonces").param("size", "2").param("sort", "titre"))
                .andExpect(jsonPath("$._embedded.listingList.length()").value(2))
                .andExpect(jsonPath("$._embedded.listingList[0].title").value("Armoire"))
                .andExpect(jsonPath("$._embedded.listingList[1].title").value("Bureau"))
                .andExpect(jsonPath("$.page.totalElements").value(3))
                .andExpect(jsonPath("$.page.totalPages").value(2))
                .andExpect(jsonPath("$._links.next.href").value(containsString("page=1")))
                .andExpect(jsonPath("$._links.prev").doesNotExist());
        mvc.perform(get("/api/annonces").param("size", "2").param("sort", "titre").param("page", "1"))
                .andExpect(jsonPath("$._embedded.listingList[0].title").value("Chaise"))
                .andExpect(jsonPath("$._links.prev.href").exists())
                .andExpect(jsonPath("$._links.next").doesNotExist());
        mvc.perform(get("/api/annonces").param("sort", "zone"))
                .andExpect(jsonPath("$._embedded.listingList[0].area").value("Caen"));
    }

    @Test
    void htmlListingsArePaged() throws Exception {
        mvc.perform(get("/annonces").param("size", "2").param("sort", "titre"))
                .andExpect(content().string(containsString("3 annonce(s)")))
                .andExpect(content().string(containsString("Armoire")))
                .andExpect(content().string(not(containsString("Chaise"))))
                .andExpect(content().string(containsString("Suivant")));
        mvc.perform(get("/annonces").param("size", "2").param("sort", "titre").param("page", "1"))
                .andExpect(content().string(containsString("Chaise")))
                .andExpect(content().string(containsString("Précédent")));
    }
}
