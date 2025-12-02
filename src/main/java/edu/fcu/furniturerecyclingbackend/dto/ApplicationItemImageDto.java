package edu.fcu.furniturerecyclingbackend.dto;

import java.util.UUID;

public class ApplicationItemImageDto {
    private UUID imageId;
    private String imageUrl;
    private String imageName;

    public UUID getImageId() { return imageId; }
    public void setImageId(UUID imageId) { this.imageId = imageId; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public String getImageName() { return imageName; }
    public void setImageName(String imageName) { this.imageName = imageName; }
}

