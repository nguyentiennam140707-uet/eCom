package com.build.ecom.Models.Seller;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;

@JsonIgnoreProperties(ignoreUnknown = true)
public class Auction {
    private int id;
    private int productId;
    private String productName;
    private String category;
    private int sellerId;
    private String sellerName;
    private double startingPrice;
    private double currentPrice;
    @JsonProperty("minIncrement")
    private double minBidIncrement;
    private double buyNowPrice;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String status; // ACTIVE, ENDED, CANCELLED, SOLD
    private int bidCount;
    private Integer winnerId;
    private String winnerName;
    private String imagePath;

    public Auction() {}

    // Getters & Setters
    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getProductId() { return productId; }
    public void setProductId(int productId) { this.productId = productId; }

    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public int getSellerId() { return sellerId; }
    public void setSellerId(int sellerId) { this.sellerId = sellerId; }

    public String getSellerName() { return sellerName; }
    public void setSellerName(String sellerName) { this.sellerName = sellerName; }

    public double getStartingPrice() { return startingPrice; }
    public void setStartingPrice(double startingPrice) { this.startingPrice = startingPrice; }

    public double getCurrentPrice() { return currentPrice; }
    public void setCurrentPrice(double currentPrice) { this.currentPrice = currentPrice; }

    public double getMinBidIncrement() { return minBidIncrement; }
    public void setMinBidIncrement(double minBidIncrement) { this.minBidIncrement = minBidIncrement; }

    public double getBuyNowPrice() { return buyNowPrice; }
    public void setBuyNowPrice(double buyNowPrice) { this.buyNowPrice = buyNowPrice; }

    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }

    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public int getBidCount() { return bidCount; }
    public void setBidCount(int bidCount) { this.bidCount = bidCount; }

    public Integer getWinnerId() { return winnerId; }
    public void setWinnerId(Integer winnerId) { this.winnerId = winnerId; }

    public String getWinnerName() { return winnerName; }
    public void setWinnerName(String winnerName) { this.winnerName = winnerName; }

    public boolean isActive() {
        return "ACTIVE".equals(status) && endTime != null && LocalDateTime.now().isBefore(endTime);
    }

    /** Return emoji for displaying in product card based on category */
    public String getCategoryEmoji() {
        if (category == null) return "📦";
        return switch (category) {
            case "Điện tử"      -> "📱";
            case "Thời trang"   -> "👗";
            case "Đồ gia dụng" -> "🏠";
            case "Xe cộ"        -> "🚗";
            case "Game & Hobby" -> "🎮";
            default             -> "📦";
        };
    }
}
