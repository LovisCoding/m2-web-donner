package fr.donner.web;

import fr.donner.domain.Favorite;
import fr.donner.domain.ItemState;
import fr.donner.domain.Listing;
import fr.donner.domain.Person;
import fr.donner.domain.SavedSearch;
import fr.donner.repo.FavoriteRepository;
import fr.donner.repo.ItemLotRepository;
import fr.donner.repo.ListingRepository;
import fr.donner.repo.PersonRepository;
import fr.donner.repo.SavedSearchRepository;
import java.security.Principal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

@Controller
public class SpaceController {

    private static final int PAGE_SIZE = 10;

    private final PersonRepository people;
    private final ListingRepository listings;
    private final FavoriteRepository favorites;
    private final SavedSearchRepository searches;
    private final ItemLotRepository lots;

    public SpaceController(PersonRepository people, ListingRepository listings, FavoriteRepository favorites,
                           SavedSearchRepository searches, ItemLotRepository lots) {
        this.people = people;
        this.listings = listings;
        this.favorites = favorites;
        this.searches = searches;
        this.lots = lots;
    }

    @GetMapping({"/mon-espace", "/mon-espace/"})
    public String space(@RequestParam(defaultValue = "0") int pageAnnonces,
                        @RequestParam(defaultValue = "0") int pageFavoris,
                        Principal principal, Model model) {
        Long id = current(principal).getId();
        Page<Listing> mesAnnonces = listings.findByOwnerIdOrderByPublishedAtDesc(id,
                PageRequest.of(Math.max(pageAnnonces, 0), PAGE_SIZE));
        Page<Listing> mesFavoris = favorites.findByPersonIdOrderByIdDesc(id,
                PageRequest.of(Math.max(pageFavoris, 0), PAGE_SIZE)).map(Favorite::getListing);
        model.addAttribute("mesAnnonces", mesAnnonces.getContent());
        model.addAttribute("pageAnnonces", mesAnnonces);
        model.addAttribute("mesFavoris", mesFavoris.getContent());
        model.addAttribute("pageFavoris", mesFavoris);
        // every listing, not only the current page, can be added to a lot
        model.addAttribute("toutesMesAnnonces", listings.findByOwnerIdOrderByPublishedAtDesc(id));
        model.addAttribute("mesRecherches", searches.findByPersonIdOrderByIdDesc(id));
        model.addAttribute("mesLots", lots.findByOwnerIdOrderByIdDesc(id));
        return "espace";
    }

    /** HTML representation of a person's favorites, searches and lots: they are shown in the personal space. */
    @GetMapping({"/personnes/{id:[0-9]+}/favoris", "/personnes/{id:[0-9]+}/favoris/",
            "/personnes/{id:[0-9]+}/recherches", "/personnes/{id:[0-9]+}/recherches/",
            "/personnes/{id:[0-9]+}/lots", "/personnes/{id:[0-9]+}/lots/"})
    public String personSpace(@PathVariable Long id, Principal principal) {
        if (!current(principal).getId().equals(id)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return "redirect:/mon-espace";
    }

    @PostMapping({"/recherches", "/recherches/"})
    public String saveSearch(@RequestParam(required = false) String q,
                             @RequestParam(required = false) String zone,
                             @RequestParam(required = false) ItemState etat,
                             @RequestParam(required = false) String motCle,
                             Principal principal) {
        searches.save(new SavedSearch(current(principal), blankToNull(q), blankToNull(zone), etat,
                blankToNull(motCle)));
        return "redirect:/mon-espace";
    }

    @PostMapping({"/recherches/{id:[0-9]+}/notifications", "/recherches/{id:[0-9]+}/notifications/"})
    public String toggleNotifications(@PathVariable Long id, @RequestParam boolean actif, Principal principal) {
        SavedSearch search = findOwned(id, principal);
        search.setNotifications(actif);
        searches.save(search);
        return "redirect:/mon-espace";
    }

    @PostMapping({"/recherches/{id:[0-9]+}/supprimer", "/recherches/{id:[0-9]+}/supprimer/"})
    public String deleteSearch(@PathVariable Long id, Principal principal) {
        searches.delete(findOwned(id, principal));
        return "redirect:/mon-espace";
    }

    private Person current(Principal principal) {
        return people.findByEmailIgnoreCase(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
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
