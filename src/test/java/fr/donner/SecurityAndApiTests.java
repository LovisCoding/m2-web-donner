package fr.donner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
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
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityAndApiTests {

    private static final String LISTING_JSON = """
            {"title": "Table", "state": "BON", "area": "Caen", "deliveryMode": "ENVOI", "keywords": "meuble"}
            """;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ListingRepository listings;

    @Autowired
    private PersonRepository people;

    @Autowired
    private PasswordEncoder encoder;

    private Listing chaise;

    @BeforeEach
    void setUp() {
        listings.deleteAll();
        people.deleteAll();
        Person camille = people.save(new Person("Camille", "camille@example.fr", encoder.encode("password")));
        people.save(new Person("Yanis", "yanis@example.fr", encoder.encode("password")));
        chaise = listings.save(new Listing("Chaise", "En bois", ItemState.BON, "Lyon",
                DeliveryMode.MAIN_PROPRE, camille, Set.of("meuble")));
    }

    @Test
    void signsUpThenLogsInWithHashedPassword() throws Exception {
        mvc.perform(post("/inscription").with(csrf())
                        .param("name", "Lou").param("email", "Lou@Example.fr").param("password", "secret123"))
                .andExpect(redirectedUrl("/login?inscrit"));
        assertThat(people.findByEmailIgnoreCase("lou@example.fr").orElseThrow().getPasswordHash())
                .startsWith("$2");

        mvc.perform(post("/inscription").with(csrf())
                        .param("name", "Lou").param("email", "lou@example.fr").param("password", "secret123"))
                .andExpect(content().string(containsString("déjà utilisé")));

        mvc.perform(post("/login").with(csrf()).param("username", "lou@example.fr").param("password", "secret123"))
                .andExpect(redirectedUrl("/annonces"));
        mvc.perform(post("/login").with(csrf()).param("username", "lou@example.fr").param("password", "mauvais"))
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    void htmlPagesRequireLoginAndCsrf() throws Exception {
        mvc.perform(get("/annonces/nouvelle").accept(MediaType.TEXT_HTML))
                .andExpect(redirectedUrlPattern("**/login"));
        mvc.perform(post("/annonces/" + chaise.getId() + "/supprimer").with(user("camille@example.fr")))
                .andExpect(status().isForbidden());
    }

    @Test
    void onlyOwnerCanEditOrDeleteFromHtml() throws Exception {
        String url = "/annonces/" + chaise.getId();
        mvc.perform(get(url + "/modifier").with(user("yanis@example.fr")))
                .andExpect(status().isForbidden());
        mvc.perform(post(url + "/supprimer").with(user("yanis@example.fr")).with(csrf()))
                .andExpect(status().isForbidden());

        mvc.perform(post(url).with(user("camille@example.fr")).with(csrf())
                        .param("title", "Chaise repeinte").param("state", "TRES_BON")
                        .param("deliveryMode", "ENVOI").param("area", "Lyon"))
                .andExpect(redirectedUrl(url));
        assertThat(listings.findById(chaise.getId()).orElseThrow().getTitle()).isEqualTo("Chaise repeinte");

        mvc.perform(post(url + "/supprimer").with(user("camille@example.fr")).with(csrf()))
                .andExpect(redirectedUrl("/annonces"));
        assertThat(listings.findById(chaise.getId())).isEmpty();
    }

    @Test
    void apiReadsArePublicHalWithoutSensitiveFields() throws Exception {
        mvc.perform(get("/api/annonces/" + chaise.getId()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/hal+json"))
                .andExpect(jsonPath("$.title").value("Chaise"))
                .andExpect(jsonPath("$._links.self.href").value(endsWith("/api/annonces/" + chaise.getId())))
                .andExpect(jsonPath("$._links.owner.href").exists())
                .andExpect(jsonPath("$.owner.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.owner.role").doesNotExist());
        mvc.perform(get("/api/annonces").param("zone", "lyon"))
                .andExpect(jsonPath("$._embedded.listingList.length()").value(1));
    }

    @Test
    void apiWritesNeedBasicAuthAndOwnership() throws Exception {
        mvc.perform(post("/api/annonces").contentType(MediaType.APPLICATION_JSON).content(LISTING_JSON))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/annonces").with(httpBasic("camille@example.fr", "mauvais"))
                        .contentType(MediaType.APPLICATION_JSON).content(LISTING_JSON))
                .andExpect(status().isUnauthorized());

        mvc.perform(post("/api/annonces").with(httpBasic("camille@example.fr", "password"))
                        .contentType(MediaType.APPLICATION_JSON).content(LISTING_JSON))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.keywords[0]").value("meuble"));

        String url = "/api/annonces/" + chaise.getId();
        mvc.perform(put(url).with(httpBasic("yanis@example.fr", "password"))
                        .contentType(MediaType.APPLICATION_JSON).content(LISTING_JSON))
                .andExpect(status().isForbidden());
        mvc.perform(delete(url).with(httpBasic("yanis@example.fr", "password")))
                .andExpect(status().isForbidden());

        mvc.perform(put(url).with(httpBasic("camille@example.fr", "password"))
                        .contentType(MediaType.APPLICATION_JSON).content(LISTING_JSON))
                .andExpect(jsonPath("$.title").value("Table"));
        mvc.perform(delete(url).with(httpBasic("camille@example.fr", "password")))
                .andExpect(status().isNoContent());
        assertThat(listings.findById(chaise.getId())).isEmpty();
    }

    @Test
    void apiRegistersPersonAndRejectsDuplicates() throws Exception {
        String body = """
                {"name": "Lou", "email": "lou@example.fr", "password": "secret123"}
                """;
        mvc.perform(post("/api/personnes").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("lou@example.fr"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
        mvc.perform(post("/api/personnes").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
        mvc.perform(get("/api/personnes")).andExpect(status().isUnauthorized());
    }
}
