package com.build.ecom.common.model;

/**
 * Item loại điện tử (laptop, điện thoại, TV...).
 * Phí bán hàng: 5% basePrice.
 */
public class Electronics extends Item {
    private String brand;
    private int warrantyMonths;

    public Electronics() {}

    public Electronics(String name, String description, String category,
                       double basePrice, int sellerId, String brand, int warrantyMonths) {
        super(name, description, category, basePrice, sellerId);
        this.brand = brand;
        this.warrantyMonths = warrantyMonths;
    }

    @Override
    public String printInfo() {
        return String.format("📱 %s - %s | Bảo hành: %d tháng | Giá: %.0fđ",
                getName(), brand, warrantyMonths, getBasePrice());
    }

    @Override
    public double calculateFee() {
        return getBasePrice() * 0.05; // 5%
    }

    @Override
    public String getItemType() {
        return "ELECTRONICS";
    }

    @Override
    public String getEmoji() {
        return "📱";
    }

    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }

    public int getWarrantyMonths() { return warrantyMonths; }
    public void setWarrantyMonths(int warrantyMonths) { this.warrantyMonths = warrantyMonths; }
}