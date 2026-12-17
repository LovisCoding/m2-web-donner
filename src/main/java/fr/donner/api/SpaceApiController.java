package fr.donner.api;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

import fr.donner.domain.Favorite;
import fr.donner.domain.ItemState;
import fr.donner.domain.Listing;
import fr.donner.domain.Person;
import fr.donner.domain.SavedSearch;
import fr.donner.repo.FavoriteRepository;
import fr.donner.repo.ListingRepository;
import fr.donner.repo.PersonRepository;
import fr.donner.repo.SavedSearchRepository;
import java.security.Principal;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Favorites and saved searches of the authenticated person. */
@RestController
@RequestMapping("/api")
public class SpaceApiController {

    public record SearchForm(String query, String area, ItemState state, String keyword) {
    }

    public record NotificationsForm(boolean notifications) {
    }

    private final PersonRepository people;
    private final ListingRepository listings;
    private final FavoriteRepository favorites;
    private final SavedSearchRepository searches;

    public SpaceApiController(PersonRepository people, ListingRepository listings,
                              FavoriteRepository favorites, SavedSearchRepository searches) {
        this.people = people;
        this.listings = listings;
        this.favorites = favorites;
        this.searches = searches;
    }

    private static EntityModel<SavedSearch> toModel(SavedSearch search) {
        return EntityModel.of(search,
                linkTo(methodOn(SpaceApiController.class).search(search.getId(), null)).withSelfRel(),
                linkTo(methodOn(PersonApiController.class).one(search.getPerson().getId())).withRel("owner"));
    }

    @GetMapping("/personnes/{id}/favoris")
    public CollectionModel<EntityModel<Listing>> favorites(@PathVariable Long id, Principal principal) {
        self(id, principal);
        return CollectionModel.of(favorites.findByPersonIdOrderByIdDesc(id).stream()
                        .map(Favorite::getListing).map(ListingApiController::toModel).toList(),
                linkTo(methodOn(SpaceApiController.class).favorites(id, null)).withSelfRel());
    }

    @PostMapping("/personnes/{id}/favoris/{annonceId}")
    public ResponseEntity<Void> addFavorite(@PathVariable Long id, @PathVariable Long annonceId,
                                            Principal principal) {
        Person person = self(id, principal);
        Listing listing = listings.findById(annonceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!favorites.existsByPersonIdAndListingId(id, annonceId)) {
            favorites.save(new Favorite(person, listing));
        }
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/personnes/{id}/favoris/{annonceId}")
    public ResponseEntity<Void> removeFavorite(@PathVariable Long id, @PathVariable Long annonceId,
                                               Principal principal) {
        self(id, principal);
        favorites.deleteByPersonIdAndListingId(id, annonceId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/personnes/{id}/recherches")
    public CollectionModel<EntityModel<SavedSearch>> searches(@PathVariable Long id, Principal principal) {
        self(id, principal);
        return CollectionModel.of(searches.findByPersonIdOrderByIdDesc(id).stream()
                        .map(SpaceApiController::toModel).toList(),
                linkTo(methodOn(SpaceApiController.class).searches(id, null)).withSelfRel());
    }

    @PostMapping("/personnes/{id}/recherches")
    public ResponseEntity<EntityModel<SavedSearch>> createSearch(@PathVariable Long id,
                                                                 @RequestBody SearchForm form,
                                                                 Principal principal) {
        SavedSearch search = searches.save(new SavedSearch(self(id, principal),
                blankToNull(form.query()), blankToNull(form.area()), form.state(), blankToNull(form.keyword())));
        EntityModel<SavedSearch> model = toModel(search);
        return ResponseEntity.created(model.getRequiredLink("self").toUri()).body(model);
    }

    @GetMapping("/recherches/{id}")
    public EntityModel<SavedSearch> search(@PathVariable Long id, Principal principal) {
        return toModel(findOwned(id, principal));
    }

    @PutMapping("/recherches/{id}")
    public EntityModel<SavedSearch> updateSearch(@PathVariable Long id, @RequestBody SearchForm form,
                                                 Principal principal) {
        SavedSearch search = findOwned(id, principal);
        search.update(blankToNull(form.query()), blankToNull(form.area()), form.state(),
                blankToNull(form.keyword()));
        return toModel(searches.save(search));
    }

    @PatchMapping("/recherches/{id}/notifications")
    public EntityModel<SavedSearch> setNotifications(@PathVariable Long id, @RequestBody NotificationsForm form,
                                                     Principal principal) {
        SavedSearch search = findOwned(id, principal);
        search.setNotifications(form.notifications());
        return toModel(searches.save(search));
    }

    @DeleteMapping("/recherches/{id}")
    public ResponseEntity<Void> deleteSearch(@PathVariable Long id, Principal principal) {
        searches.delete(findOwned(id, principal));
        return ResponseEntity.noContent().build();
    }

    private Person self(Long id, Principal principal) {
        Person person = people.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!person.getEmail().equalsIgnoreCase(principal.getName())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return person;
    }

    private SavedSearch findOwned(Long id, Principal principal) {
        SavedSearch search = searches.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!search.isOwnedBy(principal.getName())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return search;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
