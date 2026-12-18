package fr.donner;

import fr.donner.domain.DeliveryMode;
import fr.donner.domain.ItemState;
import fr.donner.domain.Listing;
import fr.donner.domain.Person;
import fr.donner.repo.ListingRepository;
import fr.donner.repo.PersonRepository;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Demo accounts (password "password") and listings, created only when the database is empty. */
@Component
@ConditionalOnProperty(name = "donner.demo-data", havingValue = "true")
public class SeedData implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(SeedData.class);

    private final PersonRepository people;
    private final ListingRepository listings;
    private final PasswordEncoder encoder;

    public SeedData(PersonRepository people, ListingRepository listings, PasswordEncoder encoder) {
        this.people = people;
        this.listings = listings;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        if (people.count() > 0) {
            return;
        }
        String password = encoder.encode("password");
        List<Person> demo = people.saveAll(List.of(
                new Person("Camille Martin", "camille@example.fr", password),
                new Person("Yanis Bernard", "yanis@example.fr", password),
                new Person("Léa Petit", "lea@example.fr", password),
                new Person("Hugo Moreau", "hugo@example.fr", password),
                new Person("Inès Laurent", "ines@example.fr", password),
                new Person("Lucas Simon", "lucas@example.fr", password),
                new Person("Chloé Michel", "chloe@example.fr", password),
                new Person("Nathan Garcia", "nathan@example.fr", password)));

        listings.saveAll(List.of(
                new Listing("Chaise en bois", "Chaise solide, un peu rayée.", ItemState.BON, "Lyon",
                        DeliveryMode.MAIN_PROPRE, demo.get(0), Set.of("meuble", "cuisine")),
                new Listing("Vélo enfant", "Vélo 16 pouces avec petites roues.", ItemState.TRES_BON, "Rouen",
                        DeliveryMode.MAIN_PROPRE, demo.get(1), Set.of("vélo", "enfant")),
                new Listing("Livres de cuisine", "Lot de 5 livres de recettes.", ItemState.BON, "Le Havre",
                        DeliveryMode.LES_DEUX, demo.get(2), Set.of("livre", "cuisine")),
                new Listing("Lampe de bureau", "Fonctionne, ampoule fournie.", ItemState.NEUF, "Caen",
                        DeliveryMode.ENVOI, demo.get(3), Set.of("déco", "lumière")),
                new Listing("Machine à laver", "Ne vidange plus, à réparer.", ItemState.A_REPARER, "Le Havre",
                        DeliveryMode.MAIN_PROPRE, demo.get(4), Set.of("électroménager")),
                new Listing("Puzzle 1000 pièces", "Complet, boîte abîmée.", ItemState.BON, "Paris",
                        DeliveryMode.ENVOI, demo.get(5), Set.of("jeu")),
                new Listing("Table basse", "Table en verre, 90 x 50 cm.", ItemState.TRES_BON, "Lyon",
                        DeliveryMode.MAIN_PROPRE, demo.get(6), Set.of("meuble", "salon")),
                new Listing("Vêtements bébé", "Sac de vêtements 0-6 mois.", ItemState.BON, "Rouen",
                        DeliveryMode.LES_DEUX, demo.get(7), Set.of("enfant", "vêtements")),
                new Listing("Guitare classique", "Il manque une corde.", ItemState.A_REPARER, "Caen",
                        DeliveryMode.MAIN_PROPRE, demo.get(0), Set.of("musique")),
                new Listing("Étagère", "Étagère 4 niveaux, à monter.", ItemState.BON, "Le Havre",
                        DeliveryMode.MAIN_PROPRE, demo.get(1), Set.of("meuble"))));

        log.info("Données de démo créées : {} comptes (mot de passe « password ») et {} annonces",
                people.count(), listings.count());
    }
}
