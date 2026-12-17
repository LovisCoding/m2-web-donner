package fr.donner.web;

import fr.donner.domain.ItemLot;
import fr.donner.domain.Listing;
import fr.donner.domain.Person;
import fr.donner.repo.ItemLotRepository;
import fr.donner.repo.ListingRepository;
import fr.donner.repo.PersonRepository;
import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

@Controller
public class LotController {

    private final PersonRepository people;
    private final ListingRepository listings;
    private final ItemLotRepository lots;

    public LotController(PersonRepository people, ListingRepository listings, ItemLotRepository lots) {
        this.people = people;
        this.listings = listings;
        this.lots = lots;
    }

    @PostMapping({"/lots", "/lots/"})
    public String create(@RequestParam String nom, Principal principal) {
        if (nom.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le nom du lot est obligatoire");
        }
        lots.save(new ItemLot(nom.trim(), current(principal)));
        return "redirect:/mon-espace";
    }

    @PostMapping({"/lots/{id:[0-9]+}/supprimer", "/lots/{id:[0-9]+}/supprimer/"})
    public String delete(@PathVariable Long id, Principal principal) {
        lots.delete(findOwned(id, principal));
        return "redirect:/mon-espace";
    }

    @PostMapping({"/lots/{id:[0-9]+}/annonces", "/lots/{id:[0-9]+}/annonces/"})
    public String addListing(@PathVariable Long id, @RequestParam Long annonceId, Principal principal) {
        ItemLot lot = findOwned(id, principal);
        Listing listing = listings.findById(annonceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!lot.accepts(listing)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Un lot ne contient que vos annonces");
        }
        lot.add(listing);
        lots.save(lot);
        return "redirect:/mon-espace";
    }

    @PostMapping({"/lots/{id:[0-9]+}/annonces/{annonceId:[0-9]+}/supprimer",
            "/lots/{id:[0-9]+}/annonces/{annonceId:[0-9]+}/supprimer/"})
    public String removeListing(@PathVariable Long id, @PathVariable Long annonceId, Principal principal) {
        ItemLot lot = findOwned(id, principal);
        lot.remove(annonceId);
        lots.save(lot);
        return "redirect:/mon-espace";
    }

    private Person current(Principal principal) {
        return people.findByEmailIgnoreCase(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    private ItemLot findOwned(Long id, Principal principal) {
        ItemLot lot = lots.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!lot.isOwnedBy(principal.getName())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return lot;
    }
}
