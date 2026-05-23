package com.build.ecom.common.model;

import java.time.LocalDateTime;

/**
 * Đại diện cho một giao dịch bid trong hệ thống.
 * Thay thế Map<String, Object> - type-safe và rõ ràng hơn.
 * Thể hiện OOP: Encapsulation.
 */
public class BidTransaction extends Entity {
    private int auctionId;
    private int bidderId;
    private String bidderName;
    private double amount;
    private boolean winning;
    private String bidTime;
    private String productName;

    public BidTransaction() {}

    public BidTransaction(int auctionId, int bidderId, String bidderName, double amount) {
        this.auctionId = auctionId;
        this.bidderId = bidderId;
        this.bidderName = bidderName;
        this.amount = amount;
        this.winning = false;
        this.bidTime = LocalDateTime.now().toString();
    }

    // ── Getters & Setters ──

    public int getAuctionId() { return auctionId; }
    public void setAuctionId(int auctionId) { this.auctionId = auctionId; }

    public int getBidderId() { return bidderId; }
    public void setBidderId(int bidderId) { this.bidderId = bidderId; }

    public String getBidderName() { return bidderName; }
    public void setBidderName(String bidderName) { this.bidderName = bidderName; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public boolean isWinning() { return winning; }
    public void setWinning(boolean winning) { this.winning = winning; }

    public String getBidTime() { return bidTime; }
    public void setBidTime(String bidTime) { this.bidTime = bidTime; }

    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }

    @Override
    public String toString() {
        return String.format("Bid #%d: %s bided %.0fđ on auction #%d%s",
                getId(), bidderName, amount, auctionId, winning ? " [WINNING]" : "");
    }
}