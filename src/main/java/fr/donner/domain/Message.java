package fr.donner.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import java.time.Instant;

/** A message between two people, optionally about a listing. */
@Entity
public class Message {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Person sender;

    @ManyToOne(optional = false)
    private Person recipient;

    @JsonIgnore
    @ManyToOne
    private Listing listing;

    @Column(length = 2000, nullable = false)
    private String content;

    @Column(nullable = false)
    private Instant sentAt = Instant.now();

    protected Message() {
    }

    public Message(Person sender, Person recipient, Listing listing, String content) {
        this.sender = sender;
        this.recipient = recipient;
        this.listing = listing;
        this.content = content;
    }

    /** The other person of the conversation, seen from {@code personId}. */
    public Person otherThan(Long personId) {
        return sender.getId().equals(personId) ? recipient : sender;
    }

    public boolean involves(String email) {
        return email != null
                && (sender.getEmail().equalsIgnoreCase(email) || recipient.getEmail().equalsIgnoreCase(email));
    }

    public Long getId() {
        return id;
    }

    public Person getSender() {
        return sender;
    }

    public Person getRecipient() {
        return recipient;
    }

    public Listing getListing() {
        return listing;
    }

    public String getContent() {
        return content;
    }

    public Instant getSentAt() {
        return sentAt;
    }
}
