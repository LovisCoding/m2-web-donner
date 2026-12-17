package fr.donner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.donner.domain.DeliveryMode;
import fr.donner.domain.ItemState;
import fr.donner.domain.Listing;
import fr.donner.domain.Person;
import fr.donner.domain.SavedSearch;
import fr.donner.repo.FavoriteRepository;
import fr.donner.repo.ListingRepository;
import fr.donner.repo.PersonRepository;
import fr.donner.repo.SavedSearchRepository;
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
class SpaceTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ListingRepository listings;

    @Autowired
    private PersonRepository people;

    @Autowired
    private FavoriteRepository favorites;

    @Autowired
    private SavedSearchRepository searches;

    @Autowired
    private PasswordEncoder encoder;

    private Person camille;
    private Person yanis;
    private Listing chaise;

    @BeforeEach
    void setUp() {
        listings.deleteAll();
        people.deleteAll();
        camille = people.save(new Person("Camille", "camille@example.fr", encoder.encode("password")));
        yanis = people.save(new Person("Yanis", "yanis@example.fr", encoder.encode("password")));
        chaise = listings.save(new Listing("Chaise", "En bois", ItemState.BON, "Lyon",
                DeliveryMode.MAIN_PROPRE, camille, Set.of("meuble")));
    }

    @Test
    void htmlFavoritesShowInSpaceAndDisappearWithListing() throws Exception {
        String url = "/annonces/" + chaise.getId();
        mvc.perform(post(url + "/favoris").with(user("yanis@example.fr")))
                .andExpect(status().isForbidden());
        mvc.perform(post(url + "/favoris").with(user("yanis@example.fr")).with(csrf()))
                .andExpect(redirectedUrl(url));
        mvc.perform(post(url + "/favoris").with(user("yanis@example.fr")).with(csrf()));
        assertThat(favorites.count()).isEqualTo(1);

        mvc.perform(get(url).with(user("yanis@example.fr")))
                .andExpect(content().string(containsString("Retirer des favoris")));
        mvc.perform(get("/mon-espace").with(user("yanis@example.fr")))
                .andExpect(content().string(containsString("Chaise")));

        mvc.perform(post(url + "/supprimer").with(user("camille@example.fr")).with(csrf()))
                .andExpect(redirectedUrl("/annonces"));
        assertThat(favorites.count()).isZero();
    }

    @Test
    void htmlSavedSearchLifecycle() throws Exception {
        mvc.perform(get("/mon-espace").accept(MediaType.TEXT_HTML)).andExpect(redirectedUrlPattern("**/login"));
        mvc.perform(post("/recherches").with(user("yanis@example.fr")).with(csrf())
                        .param("q", " chaise ").param("zone", "").param("etat", "BON"))
                .andExpect(redirectedUrl("/mon-espace"));
        SavedSearch search = searches.findAll().get(0);
        assertThat(search.getQuery()).isEqualTo("chaise");
        assertThat(search.getArea()).isNull();
        assertThat(search.getState()).isEqualTo(ItemState.BON);

        mvc.perform(get("/mon-espace").with(user("yanis@example.fr")))
                .andExpect(content().string(containsString("notifications activées")));

        String url = "/recherches/" + search.getId();
        mvc.perform(post(url + "/notifications").with(user("camille@example.fr")).with(csrf()).param("actif", "false"))
                .andExpect(status().isForbidden());
        mvc.perform(post(url + "/notifications").with(user("yanis@example.fr")).with(csrf()).param("actif", "false"))
                .andExpect(redirectedUrl("/mon-espace"));
        assertThat(searches.findById(search.getId()).orElseThrow().isNotifications()).isFalse();

        mvc.perform(post(url + "/supprimer").with(user("yanis@example.fr")).with(csrf()))
                .andExpect(redirectedUrl("/mon-espace"));
        assertThat(searches.count()).isZero();
    }

    @Test
    void apiFavoritesAreRestrictedToTheirOwner() throws Exception {
        String url = "/api/personnes/" + yanis.getId() + "/favoris";
        mvc.perform(get(url)).andExpect(status().isUnauthorized());
        mvc.perform(get(url).with(httpBasic("camille@example.fr", "password"))).andExpect(status().isForbidden());

        mvc.perform(post(url + "/" + chaise.getId()).with(httpBasic("yanis@example.fr", "password")))
                .andExpect(status().isNoContent());
        mvc.perform(get(url).with(httpBasic("yanis@example.fr", "password")))
                .andExpect(jsonPath("$._embedded.listingList[0].title").value("Chaise"));
        mvc.perform(delete(url + "/" + chaise.getId()).with(httpBasic("yanis@example.fr", "password")))
                .andExpect(status().isNoContent());
        assertThat(favorites.count()).isZero();
    }

    @Test
    void apiSavedSearchLifecycle() throws Exception {
        String created = mvc.perform(post("/api/personnes/" + yanis.getId() + "/recherches")
                        .with(httpBasic("yanis@example.fr", "password"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"query\": \"chaise\", \"state\": \"BON\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.notifications").value(true))
                .andExpect(jsonPath("$.person").doesNotExist())
                .andReturn().getResponse().getHeader("Location");

        mvc.perform(get(created).with(httpBasic("camille@example.fr", "password"))).andExpect(status().isForbidden());
        mvc.perform(put(created).with(httpBasic("yanis@example.fr", "password"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"area\": \"Lyon\"}"))
                .andExpect(jsonPath("$.area").value("Lyon"))
                .andExpect(jsonPath("$.query").doesNotExist());
        mvc.perform(patch(created + "/notifications").with(httpBasic("yanis@example.fr", "password"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"notifications\": false}"))
                .andExpect(jsonPath("$.notifications").value(false));
        mvc.perform(get("/api/personnes/" + yanis.getId() + "/recherches")
                        .with(httpBasic("yanis@example.fr", "password")))
                .andExpect(jsonPath("$._embedded.savedSearchList.length()").value(1));
        mvc.perform(delete(created).with(httpBasic("yanis@example.fr", "password")))
                .andExpect(status().isNoContent());
        assertThat(searches.count()).isZero();
    }
}
