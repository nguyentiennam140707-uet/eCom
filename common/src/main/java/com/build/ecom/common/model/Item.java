package com.build.ecom.common.model;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

/**
 * Abstract class cho các loại item trong hệ thống đấu giá.
 * Kế thừa Entity, thể hiện OOP: Encapsulation + Abstraction.
 *
 * Subclasses: Electronics, Art, Vehicle
 * Áp dụng Factory Method pattern để tạo item theo type.
 *
 * @see Electronics
 * @see Art
 * @see Vehicle
 * @see ItemFactory
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "itemType")
@JsonSubTypes({
    @JsonSubTypes.Type(value = Electronics.class, name = "ELECTRONICS"),
    @JsonSubTypes.Type(value = Art.class, name = "ART"),
    @JsonSubTypes.Type(value = Vehicle.class, name = "VEHICLE")
})
public abstract class Item extends Entity {
    private String name;
    private String description;
    private String category;
    private double basePrice;
    private int sellerId;
    private String condition;
    private String imagePath;

    public Item() {}

    public Item(String name, String description, String category, double basePrice, int sellerId) {
        this.name = name;
        this.description = description;
        this.category = category;
        this.basePrice = basePrice;
        this.sellerId = sellerId;
    }

    // ── Abstract methods (Polymorphism) ──

    /**
     * Hiển thị thông tin chi tiết của item.
     * Mỗi subclass sẽ có cách hiển thị riêng.
     */
    public abstract String printInfo();

    /**
     * Tính phí bán hàng cho item.
     * Electronics: 5%, Art: 8%, Vehicle: 3%
     */
    public abstract double calculateFee();

    /**
     * Lấy loại item (dùng cho serialization và Factory).
     * @return "ELECTRONICS", "ART", "VEHICLE"
     */
    public abstract String getItemType();

    /**
     * Lấy emoji đại diện cho loại item.
     */
    public abstract String getEmoji();

    // ── Common getters/setters (Encapsulation) ──

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public double getBasePrice() { return basePrice; }
    public void setBasePrice(double basePrice) { this.basePrice = basePrice; }

    public int getSellerId() { return sellerId; }
    public void setSellerId(int sellerId) { this.sellerId = sellerId; }

    public String getCondition() { return condition; }
    public void setCondition(String condition) { this.condition = condition; }

    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }

    @Override
    public String toString() {
        return String.format("[%s] %s - %s (%.0fđ)", getItemType(), name, category, basePrice);
    }
}