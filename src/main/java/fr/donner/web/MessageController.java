package fr.donner.web;

import fr.donner.domain.Listing;
import fr.donner.domain.Message;
import fr.donner.domain.Person;
import fr.donner.repo.ListingRepository;
import fr.donner.repo.MessageRepository;
import fr.donner.repo.PersonRepository;
import fr.donner.service.MessageService;
import java.security.Principal;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

@Controller
public class MessageController {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.of("Europe/Paris"));

    private final PersonRepository people;
    private final ListingRepository listings;
    private final MessageRepository messages;
    private final MessageService messageService;

    public MessageController(PersonRepository people, ListingRepository listings, MessageRepository messages,
                             MessageService messageService) {
        this.people = people;
        this.listings = listings;
        this.messages = messages;
        this.messageService = messageService;
    }

    @PostMapping({"/annonces/{id:[0-9]+}/messages", "/annonces/{id:[0-9]+}/messages/"})
    public String contactOwner(@PathVariable Long id, @RequestParam String contenu, Principal principal) {
        Listing listing = listings.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        messageService.send(current(principal), listing.getOwner(), listing, contenu);
        return "redirect:/messages/" + listing.getOwner().getId();
    }

    @GetMapping({"/messages", "/messages/"})
    public String inbox(Principal principal, Model model) {
        Long me = current(principal).getId();
        // shortcut: groups in memory, the last message of each conversation comes first
        Map<Long, Message> lastByPerson = new LinkedHashMap<>();
        for (Message message : messages.findBySenderIdOrRecipientIdOrderBySentAtDescIdDesc(me, me)) {
            lastByPerson.putIfAbsent(message.otherThan(me).getId(), message);
        }
        model.addAttribute("conversations", lastByPerson.values());
        model.addAttribute("moi", me);
        model.addAttribute("dateFormat", DATE_FORMAT);
        return "messagerie";
    }

    @GetMapping({"/messages/{personId:[0-9]+}", "/messages/{personId:[0-9]+}/"})
    public String conversation(@PathVariable Long personId, Principal principal, Model model) {
        Person me = current(principal);
        Person other = otherPerson(personId, me);
        model.addAttribute("interlocuteur", other);
        model.addAttribute("messages", messages.findConversation(me.getId(), other.getId()));
        model.addAttribute("moi", me.getId());
        model.addAttribute("dateFormat", DATE_FORMAT);
        return "conversation";
    }

    @PostMapping({"/messages/{personId:[0-9]+}", "/messages/{personId:[0-9]+}/"})
    public String reply(@PathVariable Long personId, @RequestParam String contenu, Principal principal) {
        Person me = current(principal);
        messageService.send(me, otherPerson(personId, me), null, contenu);
        return "redirect:/messages/" + personId;
    }

    /** HTML representation of /personnes/{id}/messages: the inbox. */
    @GetMapping({"/personnes/{id:[0-9]+}/messages", "/personnes/{id:[0-9]+}/messages/"})
    public String personMessages(@PathVariable Long id, Principal principal) {
        if (!current(principal).getId().equals(id)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return "redirect:/messages";
    }

    private Person current(Principal principal) {
        return people.findByEmailIgnoreCase(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    private Person otherPerson(Long personId, Person me) {
        if (personId.equals(me.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Impossible de s'envoyer un message");
        }
        return people.findById(personId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}
