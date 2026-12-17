package fr.donner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.donner.domain.DeliveryMode;
import fr.donner.domain.ItemState;
import fr.donner.domain.Listing;
import fr.donner.domain.Message;
import fr.donner.domain.Person;
import fr.donner.repo.ListingRepository;
import fr.donner.repo.MessageRepository;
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
class MessageTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ListingRepository listings;

    @Autowired
    private PersonRepository people;

    @Autowired
    private MessageRepository messages;

    @Autowired
    private PasswordEncoder encoder;

    private Person camille;
    private Person yanis;
    private Person lea;
    private Listing chaise;

    @BeforeEach
    void setUp() {
        messages.deleteAll();
        listings.deleteAll();
        people.deleteAll();
        camille = people.save(new Person("Camille", "camille@example.fr", encoder.encode("password")));
        yanis = people.save(new Person("Yanis", "yanis@example.fr", encoder.encode("password")));
        lea = people.save(new Person("Léa", "lea@example.fr", encoder.encode("password")));
        chaise = listings.save(new Listing("Chaise", "En bois", ItemState.BON, "Lyon",
                DeliveryMode.MAIN_PROPRE, camille, Set.of("meuble")));
    }

    @Test
    void htmlConversationFromAListing() throws Exception {
        String url = "/annonces/" + chaise.getId() + "/messages";
        mvc.perform(get("/messages").accept(MediaType.TEXT_HTML)).andExpect(redirectedUrlPattern("**/login"));
        mvc.perform(post(url).with(user("yanis@example.fr")).param("contenu", "Bonjour"))
                .andExpect(status().isForbidden());
        mvc.perform(post(url).with(user("yanis@example.fr")).with(csrf()).param("contenu", "  "))
                .andExpect(status().isBadRequest());
        mvc.perform(post(url).with(user("camille@example.fr")).with(csrf()).param("contenu", "Bonjour"))
                .andExpect(status().isBadRequest());

        mvc.perform(post(url).with(user("yanis@example.fr")).with(csrf()).param("contenu", "Toujours disponible ?"))
                .andExpect(redirectedUrl("/messages/" + camille.getId()));

        mvc.perform(get("/messages").with(user("camille@example.fr")))
                .andExpect(content().string(containsString("Yanis")))
                .andExpect(content().string(containsString("Toujours disponible ?")));
        mvc.perform(post("/messages/" + yanis.getId()).with(user("camille@example.fr")).with(csrf())
                        .param("contenu", "Oui, passez samedi"))
                .andExpect(redirectedUrl("/messages/" + yanis.getId()));
        mvc.perform(get("/messages/" + camille.getId()).with(user("yanis@example.fr")))
                .andExpect(content().string(containsString("Toujours disponible ?")))
                .andExpect(content().string(containsString("Oui, passez samedi")))
                .andExpect(content().string(containsString("Chaise")));
        mvc.perform(get("/messages/" + yanis.getId()).with(user("yanis@example.fr")))
                .andExpect(status().isBadRequest());

        assertThat(messages.findConversation(camille.getId(), yanis.getId())).hasSize(2);
        assertThat(messages.findConversation(camille.getId(), lea.getId())).isEmpty();
    }

    @Test
    void messagesAreKeptWhenTheListingIsDeleted() throws Exception {
        Message message = messages.save(new Message(yanis, camille, chaise, "Toujours disponible ?"));
        mvc.perform(post("/annonces/" + chaise.getId() + "/supprimer").with(user("camille@example.fr")).with(csrf()))
                .andExpect(redirectedUrl("/annonces"));

        assertThat(messages.findById(message.getId()).orElseThrow().getListing()).isNull();
    }

    @Test
    void apiMessagesAreVisibleOnlyToSenderAndRecipient() throws Exception {
        String body = "{\"recipientId\": " + camille.getId() + ", \"listingId\": " + chaise.getId()
                + ", \"content\": \"Toujours disponible ?\"}";
        mvc.perform(post("/api/messages").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());

        String created = mvc.perform(post("/api/messages").with(httpBasic("yanis@example.fr", "password"))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.content").value("Toujours disponible ?"))
                .andExpect(jsonPath("$.sender.name").value("Yanis"))
                .andExpect(jsonPath("$.sender.passwordHash").doesNotExist())
                .andExpect(jsonPath("$._links.annonce.href").exists())
                .andReturn().getResponse().getHeader("Location");

        mvc.perform(get(created).with(httpBasic("camille@example.fr", "password"))).andExpect(status().isOk());
        mvc.perform(get(created).with(httpBasic("lea@example.fr", "password"))).andExpect(status().isForbidden());

        String inbox = "/api/personnes/" + camille.getId() + "/messages";
        mvc.perform(get(inbox).with(httpBasic("camille@example.fr", "password")))
                .andExpect(jsonPath("$._embedded.messageList.length()").value(1));
        mvc.perform(get(inbox).with(httpBasic("yanis@example.fr", "password"))).andExpect(status().isForbidden());

        mvc.perform(post("/api/messages").with(httpBasic("yanis@example.fr", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"recipientId\": " + yanis.getId() + ", \"content\": \"Moi\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/messages").with(httpBasic("yanis@example.fr", "password"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\": \"Sans destinataire\"}"))
                .andExpect(status().isBadRequest());
    }
}
