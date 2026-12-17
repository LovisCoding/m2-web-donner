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
import fr.donner.web.HttpCache;
import fr.donner.web.ListingPages;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.data.domain.Page;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.IanaLinkRelations;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.PagedModel;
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
                linkTo(methodOn(ListingApiController.class).one(listing.getId(), null)).withSelfRel(),
                linkTo(methodOn(PersonApiController.class).one(listing.getOwner().getId())).withRel("owner"),
                linkTo(ListingApiController.class).withRel("annonces"));
    }

    @GetMapping
    public PagedModel<EntityModel<Listing>> all(@RequestParam(required = false) String q,
                                                @RequestParam(required = false) String zone,
                                                @RequestParam(required = false) ItemState etat,
                                                @RequestParam(required = false) String motCle,
                                                @RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "10") int size,
                                                @RequestParam(defaultValue = "date") String sort,
                                                HttpServletResponse response) {
        Page<Listing> results = listings.search(blankToNull(q), blankToNull(zone), etat, blankToNull(motCle),
                ListingPages.of(page, size, sort));
        HttpCache.listings(response, false);
        PagedModel<EntityModel<Listing>> model = PagedModel.of(
                results.map(ListingApiController::toModel).getContent(),
                new PagedModel.PageMetadata(results.getSize(), results.getNumber(),
                        results.getTotalElements(), results.getTotalPages()),
                pageLink(q, zone, etat, motCle, results.getNumber(), results.getSize(), sort).withSelfRel());
        if (results.hasPrevious()) {
            model.add(pageLink(q, zone, etat, motCle, results.getNumber() - 1, results.getSize(), sort)
                    .withRel(IanaLinkRelations.PREV));
        }
        if (results.hasNext()) {
            model.add(pageLink(q, zone, etat, motCle, results.getNumber() + 1, results.getSize(), sort)
                    .withRel(IanaLinkRelations.NEXT));
        }
        return model;
    }

    @GetMapping("/{id}")
    public EntityModel<Listing> one(@PathVariable Long id, HttpServletResponse response) {
        HttpCache.listings(response, false);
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

    private static Link pageLink(String q, String zone, ItemState etat, String motCle, int page, int size,
                                 String sort) {
        return linkTo(methodOn(ListingApiController.class).all(q, zone, etat, motCle, page, size, sort, null))
                .withSelfRel();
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
