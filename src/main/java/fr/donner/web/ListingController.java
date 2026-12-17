package fr.donner.web;

import fr.donner.domain.DeliveryMode;
import fr.donner.domain.Favorite;
import fr.donner.domain.ItemState;
import fr.donner.domain.Listing;
import fr.donner.domain.Person;
import fr.donner.repo.FavoriteRepository;
import fr.donner.repo.ListingRepository;
import fr.donner.repo.PersonRepository;
import fr.donner.service.NotificationService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.security.Principal;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

@Controller
public class ListingController {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(ZoneId.of("Europe/Paris"));

    private final ListingRepository listings;
    private final PersonRepository people;
    private final FavoriteRepository favorites;
    private final NotificationService notifications;

    public ListingController(ListingRepository listings, PersonRepository people,
                             FavoriteRepository favorites, NotificationService notifications) {
        this.listings = listings;
        this.people = people;
        this.favorites = favorites;
        this.notifications = notifications;
    }

    @GetMapping("/")
    public String home() {
        return "redirect:/annonces";
    }

    @GetMapping({"/annonces", "/annonces/"})
    public String index(@RequestParam(required = false) String q,
                        @RequestParam(required = false) String zone,
                        @RequestParam(required = false) ItemState etat,
                        @RequestParam(required = false) String motCle,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "10") int size,
                        @RequestParam(defaultValue = "date") String sort,
                        Principal principal, HttpServletResponse response, Model model) {
        Page<Listing> results = listings.search(blankToNull(q), blankToNull(zone), etat, blankToNull(motCle),
                ListingPages.of(page, size, sort));
        HttpCache.listings(response, principal != null);
        model.addAttribute("annonces", results.getContent());
        model.addAttribute("page", results);
        model.addAttribute("sort", sort);
        model.addAttribute("q", q);
        model.addAttribute("zone", zone);
        model.addAttribute("etat", etat);
        model.addAttribute("motCle", motCle);
        model.addAttribute("etats", ItemState.values());
        return "annonces";
    }

    @GetMapping({"/annonces/{id:[0-9]+}", "/annonces/{id:[0-9]+}/"})
    public String detail(@PathVariable Long id, Principal principal, HttpServletResponse response, Model model) {
        Listing listing = find(id);
        HttpCache.listings(response, principal != null);
        model.addAttribute("annonce", listing);
        model.addAttribute("datePublication", DATE_FORMAT.format(listing.getPublishedAt()));
        model.addAttribute("proprietaire", principal != null && listing.isOwnedBy(principal.getName()));
        model.addAttribute("favori", principal != null
                && favorites.existsByPersonIdAndListingId(current(principal).getId(), id));
        return "detail";
    }

    @PostMapping({"/annonces/{id:[0-9]+}/favoris", "/annonces/{id:[0-9]+}/favoris/"})
    public String addFavorite(@PathVariable Long id, Principal principal) {
        Listing listing = find(id);
        Person person = current(principal);
        if (!favorites.existsByPersonIdAndListingId(person.getId(), id)) {
            favorites.save(new Favorite(person, listing));
        }
        return "redirect:/annonces/" + id;
    }

    @PostMapping({"/annonces/{id:[0-9]+}/favoris/supprimer", "/annonces/{id:[0-9]+}/favoris/supprimer/"})
    public String removeFavorite(@PathVariable Long id, @RequestParam(required = false) String retour,
                                 Principal principal) {
        favorites.deleteByPersonIdAndListingId(current(principal).getId(), id);
        return "espace".equals(retour) ? "redirect:/mon-espace" : "redirect:/annonces/" + id;
    }

    @GetMapping({"/annonces/nouvelle", "/annonces/nouvelle/"})
    public String form(Model model) {
        return showForm(model, new ListingForm(), "/annonces");
    }

    @PostMapping({"/annonces", "/annonces/"})
    public String create(@Valid @ModelAttribute("annonce") ListingForm form,
                         BindingResult errors, Principal principal, Model model) {
        if (errors.hasErrors()) {
            return showForm(model, form, "/annonces");
        }
        Listing listing = listings.save(form.toListing(current(principal)));
        notifications.notifyMatchingSearches(listing);
        return "redirect:/annonces/" + listing.getId();
    }

    @GetMapping({"/annonces/{id:[0-9]+}/modifier", "/annonces/{id:[0-9]+}/modifier/"})
    public String editForm(@PathVariable Long id, Principal principal, Model model) {
        Listing listing = findOwned(id, principal);
        return showForm(model, ListingForm.from(listing), "/annonces/" + id);
    }

    @PostMapping({"/annonces/{id:[0-9]+}", "/annonces/{id:[0-9]+}/"})
    public String update(@PathVariable Long id, @Valid @ModelAttribute("annonce") ListingForm form,
                         BindingResult errors, Principal principal, Model model) {
        Listing listing = findOwned(id, principal);
        if (errors.hasErrors()) {
            return showForm(model, form, "/annonces/" + id);
        }
        form.applyTo(listing);
        listings.save(listing);
        return "redirect:/annonces/" + id;
    }

    @PostMapping({"/annonces/{id:[0-9]+}/supprimer", "/annonces/{id:[0-9]+}/supprimer/"})
    public String delete(@PathVariable Long id, Principal principal) {
        listings.delete(findOwned(id, principal));
        return "redirect:/annonces";
    }

    private Person current(Principal principal) {
        return people.findByEmailIgnoreCase(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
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

    private String showForm(Model model, ListingForm form, String action) {
        model.addAttribute("annonce", form);
        model.addAttribute("action", action);
        model.addAttribute("etats", ItemState.values());
        model.addAttribute("modes", DeliveryMode.values());
        return "formulaire";
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
