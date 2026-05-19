package com.build.ecom.common.model;

public class Product {
    private int id;
    private String name;
    private String description;
    private String category;
    private String condition;
    private String imagePath;
    private int sellerId;
    private String sellerName;

    public Product() {}

    public Product(int id, String name, String category, String condition, int sellerId) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.condition = condition;
        this.sellerId = sellerId;
    }

    // Getters & Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getCondition() { return condition; }
    public void setCondition(String condition) { this.condition = condition; }

    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }

    public int getSellerId() { return sellerId; }
    public void setSellerId(int sellerId) { this.sellerId = sellerId; }

    public String getSellerName() { return sellerName; }
    public void setSellerName(String sellerName) { this.sellerName = sellerName; }

    // Emoji by category (dùng cho ProductCard)
    public String getCategoryEmoji() {
        return switch (category) {
            case "Điện tử" -> "📱";
            case "Thời trang" -> "👗";
            case "Đồ gia dụng" -> "🏠";
            case "Xe cộ" -> "🚗";
            case "Game & Hobby" -> "🎮";
            default -> "📦";
        };
    }
}
