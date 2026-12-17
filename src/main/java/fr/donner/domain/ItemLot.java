package fr.donner.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.validation.constraints.NotBlank;
import java.util.LinkedHashSet;
import java.util.Set;

/** A group of listings from the same person, given together. */
@Entity
public class ItemLot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    private String name;

    @JsonIgnore
    @ManyToOne(optional = false)
    private Person owner;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "lot_listing",
            joinColumns = @JoinColumn(name = "lot_id"),
            inverseJoinColumns = @JoinColumn(name = "listing_id"))
    private Set<Listing> listings = new LinkedHashSet<>();

    protected ItemLot() {
    }

    public ItemLot(String name, Person owner) {
        this.name = name;
        this.owner = owner;
    }

    /** A lot only accepts listings of its own owner. */
    public boolean accepts(Listing listing) {
        return listing.isOwnedBy(owner.getEmail());
    }

    public void add(Listing listing) {
        if (!accepts(listing)) {
            throw new IllegalArgumentException("L'annonce n'appartient pas au propriétaire du lot");
        }
        // compare ids: the listing may come from another session than the lot
        if (!contains(listing.getId())) {
            listings.add(listing);
        }
    }

    public boolean contains(Long listingId) {
        return listingId != null && listings.stream().anyMatch(l -> listingId.equals(l.getId()));
    }

    public void remove(Long listingId) {
        listings.removeIf(listing -> listing.getId().equals(listingId));
    }

    public boolean isOwnedBy(String email) {
        return email != null && owner.getEmail().equalsIgnoreCase(email);
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Person getOwner() {
        return owner;
    }

    public Set<Listing> getListings() {
        return listings;
    }
}
