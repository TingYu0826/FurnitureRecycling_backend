package edu.fcu.furniturerecyclingbackend.model;

import jakarta.persistence.*;
import lombok.Getter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Entity
@Table(name = "application_item_images")
public class ApplicationItemImage {
    // Getters and setters
    @Id
    @Column(name = "image_id", nullable = false)
    private UUID imageId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "item_id")
    private ApplicationItem applicationItem;

    @Column(name = "image_url", nullable = false)
    private String imageUrl;

    @Column(name = "image_name")
    private String imageName;

    @Column(name = "created_at")
    private OffsetDateTime createdAt;

    @Column(name = "updated_at")
    private OffsetDateTime updatedAt;

    public void setImageId(UUID imageId) { this.imageId = imageId; }

    public void setApplicationItem(ApplicationItem applicationItem) {
        this.applicationItem = applicationItem;
        if (applicationItem != null && !applicationItem.getImages().contains(this)) {
            applicationItem.getImages().add(this);
        }
    }

    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public void setImageName(String imageName) { this.imageName = imageName; }

    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }

    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
