package fr.donner.api;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

import fr.donner.domain.ItemLot;
import fr.donner.domain.Listing;
import fr.donner.domain.Person;
import fr.donner.repo.ItemLotRepository;
import fr.donner.repo.ListingRepository;
import fr.donner.repo.PersonRepository;
import java.security.Principal;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Lots of listings of the authenticated person. */
@RestController
@RequestMapping("/api")
public class LotApiController {

    public record LotForm(String name) {
    }

    private final PersonRepository people;
    private final ListingRepository listings;
    private final ItemLotRepository lots;

    public LotApiController(PersonRepository people, ListingRepository listings, ItemLotRepository lots) {
        this.people = people;
        this.listings = listings;
        this.lots = lots;
    }

    private static EntityModel<ItemLot> toModel(ItemLot lot) {
        return EntityModel.of(lot,
                linkTo(methodOn(LotApiController.class).lot(lot.getId(), null)).withSelfRel(),
                linkTo(methodOn(PersonApiController.class).one(lot.getOwner().getId())).withRel("owner"),
                linkTo(methodOn(LotApiController.class).lots(lot.getOwner().getId(), null)).withRel("lots"));
    }

    @GetMapping("/personnes/{id}/lots")
    public CollectionModel<EntityModel<ItemLot>> lots(@PathVariable Long id, Principal principal) {
        self(id, principal);
        return CollectionModel.of(lots.findByOwnerIdOrderByIdDesc(id).stream()
                        .map(LotApiController::toModel).toList(),
                linkTo(methodOn(LotApiController.class).lots(id, null)).withSelfRel());
    }

    @PostMapping("/personnes/{id}/lots")
    public ResponseEntity<EntityModel<ItemLot>> create(@PathVariable Long id, @RequestBody LotForm form,
                                                       Principal principal) {
        Person owner = self(id, principal);
        if (form.name() == null || form.name().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le nom du lot est obligatoire");
        }
        EntityModel<ItemLot> model = toModel(lots.save(new ItemLot(form.name().trim(), owner)));
        return ResponseEntity.created(model.getRequiredLink("self").toUri()).body(model);
    }

    @GetMapping("/lots/{id}")
    public EntityModel<ItemLot> lot(@PathVariable Long id, Principal principal) {
        return toModel(findOwned(id, principal));
    }

    @DeleteMapping("/lots/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, Principal principal) {
        lots.delete(findOwned(id, principal));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/lots/{lotId}/annonces/{annonceId}")
    public EntityModel<ItemLot> addListing(@PathVariable Long lotId, @PathVariable Long annonceId,
                                           Principal principal) {
        ItemLot lot = findOwned(lotId, principal);
        Listing listing = listings.findById(annonceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!lot.accepts(listing)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Un lot ne contient que vos annonces");
        }
        lot.add(listing);
        return toModel(lots.save(lot));
    }

    @DeleteMapping("/lots/{lotId}/annonces/{annonceId}")
    public EntityModel<ItemLot> removeListing(@PathVariable Long lotId, @PathVariable Long annonceId,
                                              Principal principal) {
        ItemLot lot = findOwned(lotId, principal);
        lot.remove(annonceId);
        return toModel(lots.save(lot));
    }

    private Person self(Long id, Principal principal) {
        Person person = people.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!person.getEmail().equalsIgnoreCase(principal.getName())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return person;
    }

    private ItemLot findOwned(Long id, Principal principal) {
        ItemLot lot = lots.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!lot.isOwnedBy(principal.getName())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return lot;
    }
}
