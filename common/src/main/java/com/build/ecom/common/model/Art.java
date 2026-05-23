package com.build.ecom.common.model;

/**
 * Item loại nghệ thuật (tranh, tượng, nhiếp ảnh...).
 * Phí bán hàng: 8% basePrice.
 */
public class Art extends Item {
    private String artist;
    private String medium; // sơn dầu, acrylic, watercolor, sculpture...

    public Art() {}

    public Art(String name, String description, String category,
               double basePrice, int sellerId, String artist, String medium) {
        super(name, description, category, basePrice, sellerId);
        this.artist = artist;
        this.medium = medium;
    }

    @Override
    public String printInfo() {
        return String.format("🎨 %s - %s | Nghệ sĩ: %s | Giá: %.0fđ",
                getName(), medium, artist, getBasePrice());
    }

    @Override
    public double calculateFee() {
        return getBasePrice() * 0.08; // 8%
    }

    @Override
    public String getItemType() {
        return "ART";
    }

    @Override
    public String getEmoji() {
        return "🎨";
    }

    public String getArtist() { return artist; }
    public void setArtist(String artist) { this.artist = artist; }

    public String getMedium() { return medium; }
    public void setMedium(String medium) { this.medium = medium; }
}