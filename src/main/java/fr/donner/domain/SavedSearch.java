package fr.donner.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

@Entity
public class SavedSearch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(optional = false)
    private Person person;

    private String query;
    private String area;

    @Enumerated(EnumType.STRING)
    private ItemState state;

    private String keyword;
    private boolean notifications = true;

    protected SavedSearch() {
    }

    public SavedSearch(Person person, String query, String area, ItemState state, String keyword) {
        this.person = person;
        update(query, area, state, keyword);
    }

    public void update(String query, String area, ItemState state, String keyword) {
        this.query = query;
        this.area = area;
        this.state = state;
        this.keyword = keyword;
    }

    /** Same rules as {@code ListingRepository.search}. */
    public boolean matches(Listing listing) {
        return (query == null || containsIgnoreCase(listing.getTitle(), query)
                        || containsIgnoreCase(listing.getDescription(), query))
                && (area == null || containsIgnoreCase(listing.getArea(), area))
                && (state == null || state == listing.getState())
                && (keyword == null || listing.getKeywords().stream().anyMatch(keyword::equalsIgnoreCase));
    }

    private static boolean containsIgnoreCase(String text, String part) {
        return text != null && text.toLowerCase().contains(part.toLowerCase());
    }

    public boolean isOwnedBy(String email) {
        return email != null && person.getEmail().equalsIgnoreCase(email);
    }

    public Long getId() {
        return id;
    }

    public Person getPerson() {
        return person;
    }

    public String getQuery() {
        return query;
    }

    public String getArea() {
        return area;
    }

    public ItemState getState() {
        return state;
    }

    public String getKeyword() {
        return keyword;
    }

    public boolean isNotifications() {
        return notifications;
    }

    public void setNotifications(boolean notifications) {
        this.notifications = notifications;
    }
}
