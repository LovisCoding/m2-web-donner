package fr.donner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.donner.domain.DeliveryMode;
import fr.donner.domain.ItemLot;
import fr.donner.domain.ItemState;
import fr.donner.domain.Listing;
import fr.donner.domain.Person;
import fr.donner.repo.ItemLotRepository;
import fr.donner.repo.ListingRepository;
import fr.donner.repo.PersonRepository;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class LotTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ListingRepository listings;

    @Autowired
    private PersonRepository people;

    @Autowired
    private ItemLotRepository lots;

    @Autowired
    private PasswordEncoder encoder;

    private Person camille;
    private Person yanis;
    private Listing chaise;
    private Listing table;

    @BeforeEach
    void setUp() {
        lots.deleteAll();
        listings.deleteAll();
        people.deleteAll();
        camille = people.save(new Person("Camille", "camille@example.fr", encoder.encode("password")));
        yanis = people.save(new Person("Yanis", "yanis@example.fr", encoder.encode("password")));
        chaise = listings.save(new Listing("Chaise", "En bois", ItemState.BON, "Lyon",
                DeliveryMode.MAIN_PROPRE, camille, Set.of("meuble")));
        table = listings.save(new Listing("Table", "Ronde", ItemState.BON, "Lyon",
                DeliveryMode.MAIN_PROPRE, yanis, Set.of("meuble")));
    }

    @Test
    void htmlLotLifecycle() throws Exception {
        mvc.perform(post("/lots").with(user("camille@example.fr")).with(csrf()).param("nom", " Déménagement "))
                .andExpect(redirectedUrl("/mon-espace"));
        ItemLot lot = lots.findAll().get(0);
        assertThat(lot.getName()).isEqualTo("Déménagement");
        String url = "/lots/" + lot.getId();

        mvc.perform(post(url + "/annonces").with(user("camille@example.fr")).with(csrf())
                        .param("annonceId", chaise.getId().toString()))
                .andExpect(redirectedUrl("/mon-espace"));
        mvc.perform(post(url + "/annonces").with(user("camille@example.fr")).with(csrf())
                        .param("annonceId", chaise.getId().toString()));
        mvc.perform(post(url + "/annonces").with(user("camille@example.fr")).with(csrf())
                        .param("annonceId", table.getId().toString()))
                .andExpect(status().isBadRequest());
        mvc.perform(post(url + "/annonces").with(user("yanis@example.fr")).with(csrf())
                        .param("annonceId", table.getId().toString()))
                .andExpect(status().isForbidden());
        assertThat(lots.findById(lot.getId()).orElseThrow().getListings()).hasSize(1);

        mvc.perform(get("/mon-espace").with(user("camille@example.fr")))
                .andExpect(content().string(containsString("Déménagement")))
                .andExpect(content().string(containsString("Chaise")));

        mvc.perform(post(url + "/annonces/" + chaise.getId() + "/supprimer").with(user("camille@example.fr"))
                        .with(csrf()))
                .andExpect(redirectedUrl("/mon-espace"));
        assertThat(lots.findById(lot.getId()).orElseThrow().getListings()).isEmpty();

        mvc.perform(post(url + "/supprimer").with(user("yanis@example.fr")).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(post(url + "/supprimer").with(user("camille@example.fr")).with(csrf()))
                .andExpect(redirectedUrl("/mon-espace"));
        assertThat(lots.count()).isZero();
    }

    @Test
    void deletingAListingRemovesItFromLots() throws Exception {
        ItemLot lot = new ItemLot("Déménagement", camille);
        lot.add(chaise);
        lot = lots.save(lot);

        mvc.perform(post("/annonces/" + chaise.getId() + "/supprimer").with(user("camille@example.fr")).with(csrf()))
                .andExpect(redirectedUrl("/annonces"));
        assertThat(lots.findById(lot.getId()).orElseThrow().getListings()).isEmpty();
    }

    @Test
    void apiLotLifecycle() throws Exception {
        String url = "/api/personnes/" + camille.getId() + "/lots";
        mvc.perform(get(url)).andExpect(status().isUnauthorized());
        mvc.perform(get(url).with(httpBasic("yanis@example.fr", "password"))).andExpect(status().isForbidden());

        String created = mvc.perform(post(url).with(httpBasic("camille@example.fr", "password"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"Cuisine\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Cuisine"))
                .andExpect(jsonPath("$.owner").doesNotExist())
                .andExpect(jsonPath("$._links.owner.href").exists())
                .andReturn().getResponse().getHeader("Location");

        mvc.perform(get(created).with(httpBasic("yanis@example.fr", "password"))).andExpect(status().isForbidden());
        mvc.perform(post(created + "/annonces/" + chaise.getId()).with(httpBasic("camille@example.fr", "password")))
                .andExpect(jsonPath("$.listings[0].title").value("Chaise"));
        mvc.perform(post(created + "/annonces/" + table.getId()).with(httpBasic("camille@example.fr", "password")))
                .andExpect(status().isBadRequest());
        mvc.perform(get(url).with(httpBasic("camille@example.fr", "password")))
                .andExpect(jsonPath("$._embedded.itemLotList.length()").value(1));

        mvc.perform(delete(created + "/annonces/" + chaise.getId()).with(httpBasic("camille@example.fr", "password")))
                .andExpect(jsonPath("$.listings.length()").value(0));
        mvc.perform(delete(created).with(httpBasic("camille@example.fr", "password")))
                .andExpect(status().isNoContent());
        assertThat(lots.count()).isZero();
    }
}
