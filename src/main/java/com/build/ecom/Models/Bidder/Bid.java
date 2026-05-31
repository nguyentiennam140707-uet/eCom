package com.build.ecom.Models.Bidder;

import com.build.ecom.Models.Entity;

import java.time.LocalDateTime;

public class Bid extends Entity {
    private int auctionId;
    private String productName;
    private int bidderId;
    private String bidderName;
    private double amount;
    private LocalDateTime bidTime;
    private boolean isWinning;
    private String auctionStatus;
    private LocalDateTime auctionEndTime;
    private double auctionCurrentPrice;

    public Bid() {}

    public Bid(int auctionId, int bidderId, double amount) {
        this.auctionId = auctionId;
        this.bidderId = bidderId;
        this.amount = amount;
        this.bidTime = LocalDateTime.now();
    }

    // Getters & Setters

    public int getAuctionId() { return auctionId; }
    public void setAuctionId(int auctionId) { this.auctionId = auctionId; }

    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }

    public int getBidderId() { return bidderId; }
    public void setBidderId(int bidderId) { this.bidderId = bidderId; }

    public String getBidderName() { return bidderName; }
    public void setBidderName(String bidderName) { this.bidderName = bidderName; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public LocalDateTime getBidTime() { return bidTime; }
    public void setBidTime(LocalDateTime bidTime) { this.bidTime = bidTime; }

    public boolean isWinning() { return isWinning; }
    public void setWinning(boolean winning) { isWinning = winning; }

    public String getAuctionStatus() { return auctionStatus; }
    public void setAuctionStatus(String auctionStatus) { this.auctionStatus = auctionStatus; }

    public LocalDateTime getAuctionEndTime() { return auctionEndTime; }
    public void setAuctionEndTime(LocalDateTime auctionEndTime) { this.auctionEndTime = auctionEndTime; }

    public double getAuctionCurrentPrice() { return auctionCurrentPrice; }
    public void setAuctionCurrentPrice(double auctionCurrentPrice) { this.auctionCurrentPrice = auctionCurrentPrice; }
}
