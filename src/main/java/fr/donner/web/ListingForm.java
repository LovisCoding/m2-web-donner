package fr.donner.web;

import fr.donner.domain.DeliveryMode;
import fr.donner.domain.ItemState;
import fr.donner.domain.Listing;
import fr.donner.domain.Person;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

public class ListingForm {

    @NotBlank
    private String title;
    private String description;
    @NotNull
    private ItemState state = ItemState.BON;
    @NotBlank
    private String area;
    @NotNull
    private DeliveryMode deliveryMode = DeliveryMode.MAIN_PROPRE;
    private String keywords;

    public static ListingForm from(Listing listing) {
        ListingForm form = new ListingForm();
        form.title = listing.getTitle();
        form.description = listing.getDescription();
        form.state = listing.getState();
        form.area = listing.getArea();
        form.deliveryMode = listing.getDeliveryMode();
        form.keywords = String.join(", ", listing.getKeywords());
        return form;
    }

    public Listing toListing(Person owner) {
        return new Listing(title, description, state, area, deliveryMode, owner, keywordSet());
    }

    public void applyTo(Listing listing) {
        listing.update(title, description, state, area, deliveryMode, keywordSet());
    }

    public Set<String> keywordSet() {
        if (keywords == null) {
            return new LinkedHashSet<>();
        }
        return Arrays.stream(keywords.split(","))
                .map(String::trim)
                .filter(k -> !k.isEmpty())
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public ItemState getState() { return state; }
    public void setState(ItemState state) { this.state = state; }
    public String getArea() { return area; }
    public void setArea(String area) { this.area = area; }
    public DeliveryMode getDeliveryMode() { return deliveryMode; }
    public void setDeliveryMode(DeliveryMode deliveryMode) { this.deliveryMode = deliveryMode; }
    public String getKeywords() { return keywords; }
    public void setKeywords(String keywords) { this.keywords = keywords; }
}
