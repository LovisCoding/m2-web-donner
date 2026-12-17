package fr.donner.web;

import fr.donner.domain.DeliveryMode;
import fr.donner.domain.ItemState;
import fr.donner.domain.Listing;
import fr.donner.domain.Person;
import fr.donner.repo.ListingRepository;
import fr.donner.repo.PersonRepository;
import jakarta.validation.Valid;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import org.springframework.data.domain.Sort;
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

    public ListingController(ListingRepository listings, PersonRepository people) {
        this.listings = listings;
        this.people = people;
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
                        Model model) {
        var results = listings.search(blankToNull(q), blankToNull(zone), etat, blankToNull(motCle),
                Sort.by(Sort.Direction.DESC, "publishedAt"));
        model.addAttribute("annonces", results);
        model.addAttribute("q", q);
        model.addAttribute("zone", zone);
        model.addAttribute("etat", etat);
        model.addAttribute("motCle", motCle);
        model.addAttribute("etats", ItemState.values());
        return "annonces";
    }

    @GetMapping({"/annonces/{id:[0-9]+}", "/annonces/{id:[0-9]+}/"})
    public String detail(@PathVariable Long id, Model model) {
        Listing listing = listings.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        model.addAttribute("annonce", listing);
        model.addAttribute("datePublication", DATE_FORMAT.format(listing.getPublishedAt()));
        return "detail";
    }

    @GetMapping({"/annonces/nouvelle", "/annonces/nouvelle/"})
    public String form(Model model) {
        model.addAttribute("annonce", new ListingForm());
        addFormOptions(model);
        return "formulaire";
    }

    @PostMapping("/annonces")
    public String create(@Valid @ModelAttribute("annonce") ListingForm form,
                         BindingResult errors, Model model) {
        if (errors.hasErrors()) {
            addFormOptions(model);
            return "formulaire";
        }
        Person owner = people.findByEmailIgnoreCase(form.getOwnerEmail().trim())
                .orElseGet(() -> people.save(new Person(form.getOwnerName().trim(), form.getOwnerEmail().trim())));
        Listing listing = listings.save(new Listing(form.getTitle(), form.getDescription(), form.getState(),
                form.getArea(), form.getDeliveryMode(), owner, form.keywordSet()));
        return "redirect:/annonces/" + listing.getId();
    }

    private void addFormOptions(Model model) {
        model.addAttribute("etats", ItemState.values());
        model.addAttribute("modes", DeliveryMode.values());
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
