package com.build.ecom.Models.item;

import com.build.ecom.Models.Entity;

import java.time.LocalDateTime;

public abstract  class Item extends Entity {
    private String Name;
    private String description;
    private double startingPrice;   // giá khởi điểm
    private double currentPrice;
    private String sellerId;
    private ItemStatus status;

    public enum ItemStatus {
        AVAILABLE,   // chưa đưa vào phiên đấu giá
        IN_AUCTION,  // đang trong phiên đấu giá
        SOLD,        // đã bán thành công
        UNSOLD       // phiên kết thúc nhưng không ai đấu
    }
    protected Item(String name, String description, double startingPrice, ItemStatus status) {
        super();
        this.Name = name;
        this.description = description;
        if(startingPrice < 0) {
            throw new IllegalArgumentException("giá khởi điểm không hợp lệ");
        }
        this.startingPrice = startingPrice;
        this.status = status ;

    }
    protected Item(String id, LocalDateTime createdAt,
                   String name, String description,
                   double startingPrice, double currentPrice,
                   String sellerId, ItemStatus status) {
        super(id, createdAt);
        this.Name          = name;
        this.description   = description;
        this.startingPrice = startingPrice;
        this.currentPrice  = currentPrice;
        this.sellerId      = sellerId;
        this.status        = status;
    }
    public String getName() {
        return Name;
    }
    public String getDescription() {
        return description;
    }
    public double getStartingPrice() {
        return startingPrice;
    }
    public void markInAuction() {
        if (status != ItemStatus.AVAILABLE) {
            throw new IllegalStateException(
                    "Item phải ở trạng thái AVAILABLE mới đưa vào đấu giá.");
        }
        this.status = ItemStatus.IN_AUCTION;
    }
    public void endAuction() {
        this.status = ItemStatus.SOLD;
    }
    public boolean isAvailable() { return status == ItemStatus.AVAILABLE; }
    public boolean isInAuction() { return status == ItemStatus.IN_AUCTION; }
    public boolean isSold()      { return status == ItemStatus.SOLD; }
    public abstract String getCategory();

    @Override
    public String toString() {
        return String.format("[%s] %s | Khởi điểm: %.0f | Hiện tại: %.0f | %s",
                getCategory(), Name, startingPrice, currentPrice, status);
    }
}


}
