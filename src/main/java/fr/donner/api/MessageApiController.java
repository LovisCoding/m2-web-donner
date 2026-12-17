package fr.donner.api;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

import fr.donner.domain.Listing;
import fr.donner.domain.Message;
import fr.donner.domain.Person;
import fr.donner.repo.ListingRepository;
import fr.donner.repo.MessageRepository;
import fr.donner.repo.PersonRepository;
import fr.donner.service.MessageService;
import java.security.Principal;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Messages of the authenticated person. */
@RestController
@RequestMapping("/api")
public class MessageApiController {

    public record MessageForm(Long recipientId, Long listingId, String content) {
    }

    private final PersonRepository people;
    private final ListingRepository listings;
    private final MessageRepository messages;
    private final MessageService messageService;

    public MessageApiController(PersonRepository people, ListingRepository listings, MessageRepository messages,
                                MessageService messageService) {
        this.people = people;
        this.listings = listings;
        this.messages = messages;
        this.messageService = messageService;
    }

    private static EntityModel<Message> toModel(Message message) {
        EntityModel<Message> model = EntityModel.of(message,
                linkTo(methodOn(MessageApiController.class).message(message.getId(), null)).withSelfRel(),
                linkTo(methodOn(PersonApiController.class).one(message.getSender().getId())).withRel("sender"),
                linkTo(methodOn(PersonApiController.class).one(message.getRecipient().getId())).withRel("recipient"));
        if (message.getListing() != null) {
            model.add(linkTo(methodOn(ListingApiController.class).one(message.getListing().getId(), null))
                    .withRel("annonce"));
        }
        return model;
    }

    @GetMapping("/personnes/{id}/messages")
    public CollectionModel<EntityModel<Message>> messages(@PathVariable Long id, Principal principal) {
        Person person = people.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!person.getEmail().equalsIgnoreCase(principal.getName())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return CollectionModel.of(messages.findBySenderIdOrRecipientIdOrderBySentAtDescIdDesc(id, id).stream()
                        .map(MessageApiController::toModel).toList(),
                linkTo(methodOn(MessageApiController.class).messages(id, null)).withSelfRel());
    }

    @PostMapping("/messages")
    public ResponseEntity<EntityModel<Message>> send(@RequestBody MessageForm form, Principal principal) {
        Person sender = people.findByEmailIgnoreCase(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        if (form.recipientId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "recipientId est obligatoire");
        }
        Person recipient = people.findById(form.recipientId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        Listing listing = null;
        if (form.listingId() != null) {
            listing = listings.findById(form.listingId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        }
        EntityModel<Message> model = toModel(messageService.send(sender, recipient, listing, form.content()));
        return ResponseEntity.created(model.getRequiredLink("self").toUri()).body(model);
    }

    @GetMapping("/messages/{id}")
    public EntityModel<Message> message(@PathVariable Long id, Principal principal) {
        Message message = messages.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!message.involves(principal.getName())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return toModel(message);
    }
}
