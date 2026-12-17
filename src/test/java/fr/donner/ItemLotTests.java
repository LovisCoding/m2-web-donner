package fr.donner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.donner.domain.DeliveryMode;
import fr.donner.domain.ItemLot;
import fr.donner.domain.ItemState;
import fr.donner.domain.Listing;
import fr.donner.domain.Person;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ItemLotTests {

    private final Person camille = new Person("Camille", "camille@example.fr");
    private final Person yanis = new Person("Yanis", "yanis@example.fr");

    @Test
    void acceptsOnlyListingsOfItsOwner() {
        ItemLot lot = new ItemLot("Déménagement", camille);
        Listing chaise = new Listing("Chaise", null, ItemState.BON, "Lyon", DeliveryMode.MAIN_PROPRE,
                camille, Set.of());
        Listing table = new Listing("Table", null, ItemState.BON, "Lyon", DeliveryMode.MAIN_PROPRE,
                yanis, Set.of());

        assertThat(lot.accepts(chaise)).isTrue();
        assertThat(lot.accepts(table)).isFalse();
        assertThatThrownBy(() -> lot.add(table)).isInstanceOf(IllegalArgumentException.class);
        assertThat(lot.getListings()).isEmpty();
    }
}
