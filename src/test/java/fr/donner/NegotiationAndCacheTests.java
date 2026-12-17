package fr.donner;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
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
import org.springframework.hateoas.MediaTypes;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class NegotiationAndCacheTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ListingRepository listings;

    @Autowired
    private PersonRepository people;

    @Autowired
    private PasswordEncoder encoder;

    private Person camille;
    private Listing chaise;

    @BeforeEach
    void setUp() {
        listings.deleteAll();
        people.deleteAll();
        camille = people.save(new Person("Camille", "camille@example.fr", encoder.encode("password")));
        chaise = listings.save(new Listing("Chaise", "En bois", ItemState.BON, "Lyon",
                DeliveryMode.MAIN_PROPRE, camille, Set.of("meuble")));
        listings.save(new Listing("Armoire", null, ItemState.NEUF, "Rouen", DeliveryMode.ENVOI, camille, Set.of()));
        listings.save(new Listing("Bureau", null, ItemState.BON, "Caen", DeliveryMode.ENVOI, camille, Set.of()));
    }

    @Test
    void sameUrlGivesHtmlOrJsonDependingOnAccept() throws Exception {
        mvc.perform(get("/annonces"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML));
        mvc.perform(get("/annonces").accept(MediaType.TEXT_HTML))
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andExpect(content().string(containsString("3 annonce(s)")));
        mvc.perform(get("/annonces").accept(MediaTypes.HAL_JSON))
                .andExpect(content().contentTypeCompatibleWith(MediaTypes.HAL_JSON))
                .andExpect(jsonPath("$._embedded.listingList.length()").value(3))
                .andExpect(jsonPath("$.page.totalElements").value(3));
        mvc.perform(get("/annonces/" + chaise.getId()).accept(MediaType.APPLICATION_JSON))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.title").value("Chaise"));
    }

    @Test
    void personCollectionsAreNegotiatedToo() throws Exception {
        String url = "/personnes/" + camille.getId() + "/favoris";
        mvc.perform(get(url).accept(MediaType.APPLICATION_JSON)).andExpect(status().isUnauthorized());
        mvc.perform(get(url).accept(MediaType.APPLICATION_JSON).with(httpBasic("camille@example.fr", "password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.self.href").exists());
        mvc.perform(get("/personnes/" + camille.getId() + "/lots").accept(MediaTypes.HAL_JSON)
                        .with(httpBasic("camille@example.fr", "password")))
                .andExpect(status().isOk());
        mvc.perform(get(url).accept(MediaType.TEXT_HTML).with(user("camille@example.fr")))
                .andExpect(redirectedUrl("/mon-espace"));
        mvc.perform(get("/personnes/" + camille.getId() + "/messages").accept(MediaType.TEXT_HTML)
                        .with(user("camille@example.fr")))
                .andExpect(redirectedUrl("/messages"));
    }

    @Test
    void listingsHaveEtagAndCacheHeaders() throws Exception {
        String etag = mvc.perform(get("/api/annonces"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "max-age=30, public"))
                .andExpect(header().string("Vary", containsString("Accept")))
                .andExpect(header().exists("ETag"))
                .andReturn().getResponse().getHeader("ETag");
        mvc.perform(get("/api/annonces").header("If-None-Match", etag))
                .andExpect(status().isNotModified());

        mvc.perform(get("/annonces/" + chaise.getId()).accept(MediaType.TEXT_HTML))
                .andExpect(header().string("Cache-Control", endsWith("public")));
        mvc.perform(get("/annonces/" + chaise.getId()).accept(MediaType.TEXT_HTML).with(user("camille@example.fr")))
                .andExpect(header().string("Cache-Control", "max-age=30, private"));
    }
}
