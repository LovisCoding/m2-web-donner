package fr.donner.api;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

import fr.donner.domain.ItemState;
import fr.donner.domain.Listing;
import fr.donner.domain.Person;
import fr.donner.repo.ListingRepository;
import fr.donner.repo.PersonRepository;
import fr.donner.service.NotificationService;
import fr.donner.web.ListingForm;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.data.domain.Sort;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/annonces")
public class ListingApiController {

    private final ListingRepository listings;
    private final PersonRepository people;
    private final NotificationService notifications;

    public ListingApiController(ListingRepository listings, PersonRepository people,
                                NotificationService notifications) {
        this.listings = listings;
        this.people = people;
        this.notifications = notifications;
    }

    static EntityModel<Listing> toModel(Listing listing) {
        return EntityModel.of(listing,
                linkTo(methodOn(ListingApiController.class).one(listing.getId())).withSelfRel(),
                linkTo(methodOn(PersonApiController.class).one(listing.getOwner().getId())).withRel("owner"),
                linkTo(ListingApiController.class).withRel("annonces"));
    }

    @GetMapping
    public CollectionModel<EntityModel<Listing>> all(@RequestParam(required = false) String q,
                                                     @RequestParam(required = false) String zone,
                                                     @RequestParam(required = false) ItemState etat,
                                                     @RequestParam(required = false) String motCle) {
        var results = listings.search(blankToNull(q), blankToNull(zone), etat, blankToNull(motCle),
                Sort.by(Sort.Direction.DESC, "publishedAt"));
        return CollectionModel.of(results.stream().map(ListingApiController::toModel).toList(),
                linkTo(ListingApiController.class).withSelfRel());
    }

    @GetMapping("/{id}")
    public EntityModel<Listing> one(@PathVariable Long id) {
        return toModel(find(id));
    }

    @PostMapping
    public ResponseEntity<EntityModel<Listing>> create(@Valid @RequestBody ListingForm form, Principal principal) {
        Person owner = people.findByEmailIgnoreCase(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        Listing listing = listings.save(form.toListing(owner));
        notifications.notifyMatchingSearches(listing);
        EntityModel<Listing> model = toModel(listing);
        return ResponseEntity.created(model.getRequiredLink("self").toUri()).body(model);
    }

    @PutMapping("/{id}")
    public EntityModel<Listing> update(@PathVariable Long id, @Valid @RequestBody ListingForm form,
                                       Principal principal) {
        Listing listing = findOwned(id, principal);
        form.applyTo(listing);
        return toModel(listings.save(listing));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, Principal principal) {
        listings.delete(findOwned(id, principal));
        return ResponseEntity.noContent().build();
    }

    private Listing find(Long id) {
        return listings.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private Listing findOwned(Long id, Principal principal) {
        Listing listing = find(id);
        if (!listing.isOwnedBy(principal.getName())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return listing;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
