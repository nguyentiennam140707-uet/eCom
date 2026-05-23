package com.build.ecom.common.model;

/**
 * Factory Method pattern: tạo Item object dựa trên type.
 * Thể hiện Polymorphism: client chỉ cần gọi ItemFactory.createItem(type, ...)
 * mà không cần biết class cụ thể.
 *
 * Usage:
 *   Item item = ItemFactory.createItem("ELECTRONICS", "Laptop", ..., "Dell", 24);
 *   System.out.println(item.printInfo());  // Polymorphism!
 *   System.out.println(item.calculateFee());
 */
public final class ItemFactory {

    private ItemFactory() {} // Prevent instantiation

    /**
     * Tạo Electronics item.
     */
    public static Electronics createElectronics(String name, String description, String category,
                                                  double basePrice, int sellerId,
                                                  String brand, int warrantyMonths) {
        return new Electronics(name, description, category, basePrice, sellerId, brand, warrantyMonths);
    }

    /**
     * Tạo Art item.
     */
    public static Art createArt(String name, String description, String category,
                                 double basePrice, int sellerId,
                                 String artist, String medium) {
        return new Art(name, description, category, basePrice, sellerId, artist, medium);
    }

    /**
     * Tạo Vehicle item.
     */
    public static Vehicle createVehicle(String name, String description, String category,
                                         double basePrice, int sellerId,
                                         String make, String model, int year) {
        return new Vehicle(name, description, category, basePrice, sellerId, make, model, year);
    }

    /**
     * Factory Method: tạo Item theo type string.
     * Thể hiện Polymorphism - trả về abstract type Item.
     *
     * @param type "ELECTRONICS", "ART", "VEHICLE"
     * @return Item subclass instance
     * @throws IllegalArgumentException nếu type không hợp lệ
     */
    public static Item createItem(String type, String name, String description, String category,
                                   double basePrice, int sellerId) {
        if (type == null) {
            throw new IllegalArgumentException("Item type cannot be null");
        }
        return switch (type.toUpperCase()) {
            case "ELECTRONICS" -> new Electronics(name, description, category, basePrice, sellerId, "", 0);
            case "ART"         -> new Art(name, description, category, basePrice, sellerId, "", "");
            case "VEHICLE"     -> new Vehicle(name, description, category, basePrice, sellerId, "", "", 0);
            default -> throw new IllegalArgumentException("Unknown item type: " + type);
        };
    }
}