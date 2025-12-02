package edu.fcu.furniturerecyclingbackend.repository;

import edu.fcu.furniturerecyclingbackend.model.ApplicationItemImage;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface ApplicationItemImageRepository extends JpaRepository<ApplicationItemImage, UUID> {
    List<ApplicationItemImage> findByApplicationItem_ItemId(UUID itemId);
}
