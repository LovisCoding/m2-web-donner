package fr.donner.repo;

import fr.donner.domain.ItemLot;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ItemLotRepository extends JpaRepository<ItemLot, Long> {

    List<ItemLot> findByOwnerIdOrderByIdDesc(Long ownerId);
}
