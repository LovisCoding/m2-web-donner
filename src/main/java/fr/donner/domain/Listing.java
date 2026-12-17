package fr.donner.domain;

import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
public class Listing {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    private String title;

    @Column(length = 4000)
    private String description;

    @Enumerated(EnumType.STRING)
    private ItemState state;

    private Instant publishedAt = Instant.now();

    private String area;

    @Enumerated(EnumType.STRING)
    private DeliveryMode deliveryMode;

    @ElementCollection(fetch = FetchType.EAGER)
    private Set<String> keywords = new LinkedHashSet<>();

    @ManyToOne(optional = false)
    private Person owner;

    protected Listing() {
    }

    public Listing(String title, String description, ItemState state, String area,
                   DeliveryMode deliveryMode, Person owner, Set<String> keywords) {
        this.title = title;
        this.description = description;
        this.state = state;
        this.area = area;
        this.deliveryMode = deliveryMode;
        this.owner = owner;
        if (keywords != null) {
            this.keywords = new LinkedHashSet<>(keywords);
        }
    }

    public void update(String title, String description, ItemState state, String area,
                       DeliveryMode deliveryMode, Set<String> keywords) {
        this.title = title;
        this.description = description;
        this.state = state;
        this.area = area;
        this.deliveryMode = deliveryMode;
        this.keywords.clear();
        this.keywords.addAll(keywords);
    }

    public boolean isOwnedBy(String email) {
        return email != null && owner.getEmail().equalsIgnoreCase(email);
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public ItemState getState() {
        return state;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public String getArea() {
        return area;
    }

    public DeliveryMode getDeliveryMode() {
        return deliveryMode;
    }

    public Set<String> getKeywords() {
        return keywords;
    }

    public Person getOwner() {
        return owner;
    }
}
