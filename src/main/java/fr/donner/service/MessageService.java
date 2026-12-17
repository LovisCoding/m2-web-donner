package fr.donner.service;

import fr.donner.domain.Listing;
import fr.donner.domain.Message;
import fr.donner.domain.Person;
import fr.donner.repo.MessageRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/** Sending a message: same rules from the listing page, a conversation or the API. */
@Service
public class MessageService {

    public static final int MAX_LENGTH = 2000;

    private final MessageRepository messages;

    public MessageService(MessageRepository messages) {
        this.messages = messages;
    }

    public Message send(Person sender, Person recipient, Listing listing, String content) {
        if (sender.getId().equals(recipient.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Impossible de s'envoyer un message");
        }
        if (content == null || content.isBlank() || content.trim().length() > MAX_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Le message doit contenir entre 1 et " + MAX_LENGTH + " caractères");
        }
        return messages.save(new Message(sender, recipient, listing, content.trim()));
    }
}
