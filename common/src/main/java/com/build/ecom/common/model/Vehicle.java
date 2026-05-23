package com.build.ecom.common.model;

/**
 * Item loại xe cộ (ô tô, xe máy...).
 * Phí bán hàng: 3% basePrice.
 */
public class Vehicle extends Item {
    private String make;    // Hãng: Toyota, Honda...
    private String model;   // Dòng: Camry, Civic...
    private int year;       // Năm sản xuất

    public Vehicle() {}

    public Vehicle(String name, String description, String category,
                   double basePrice, int sellerId, String make, String model, int year) {
        super(name, description, category, basePrice, sellerId);
        this.make = make;
        this.model = model;
        this.year = year;
    }

    @Override
    public String printInfo() {
        return String.format("🚗 %s %s (%d) - %s | Giá: %.0fđ",
                make, model, year, getCategory(), getBasePrice());
    }

    @Override
    public double calculateFee() {
        return getBasePrice() * 0.03; // 3%
    }

    @Override
    public String getItemType() {
        return "VEHICLE";
    }

    @Override
    public String getEmoji() {
        return "🚗";
    }

    public String getMake() { return make; }
    public void setMake(String make) { this.make = make; }

    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }

    public int getYear() { return year; }
    public void setYear(int year) { this.year = year; }
}