package com.build.ecom.Models;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;


public class Bidder extends User {
    private double balance ;
    private double maxAutoBid;       // Giá tối đa auto-bidding (0 = tắt)
    private double autoBidIncrement; // Bước giá auto-bidding
    private final List<String> bidHistory;   // Lưu id các BidTransaction
    private final List<String> watchlist;
    public Bidder(String username, String email, String password) {
        super(username, email, hashPassword(password), UserRole.BIDDER);
        this.balance = 0.0;
        this.maxAutoBid = 0.0;
        this.autoBidIncrement = 0.0;
        this.bidHistory = new ArrayList<>();
        this.watchlist = new ArrayList<>();
    }

    public Bidder(String id, LocalDateTime createdAt,
                  String username, String email,
                  String passwordHash, boolean active,
                  double balance, List<String> bidHistory,
                  List<String> watchlist) {

        super(id, createdAt, username, email,   // ← 4 field của Entity + User
                passwordHash, UserRole.BIDDER, active);

        this.balance = balance;
        this.bidHistory = new ArrayList<>(bidHistory);
        this.watchlist  = new ArrayList<>(watchlist);
    }
    public void deposit(double amount) {
        if (amount <= 0) throw new IllegalArgumentException("Số tiền nạp phải > 0.");
        this.balance += amount;
    }
    public void withdraw(double amount) {
        if (amount > balance) throw new IllegalStateException("Số dư không đủ.");
        this.balance -= amount;
    }
    public void addtowatchlist(String auctionId) {
        if(!watchlist.contains(auctionId))
            watchlist.add(auctionId);;
    }
    public void removefromwatchlist(String auctionId) {
        if(watchlist.contains(auctionId))
            watchlist.remove(auctionId);
    }
    public double getbalance() {
        return balance;
    }
    public List<String> getwatchlist() {
        return Collections.unmodifiableList(watchlist);
    }
    public double getmaxAutoBid() {
        return maxAutoBid;
    }
    public double getautoBidIncrement() {
        return autoBidIncrement;
    }
    public List<String> getWatchlist() {
        return Collections.unmodifiableList(watchlist);
    }
    public void disableAutoBid() {
        this.maxAutoBid       = 0.0;
        this.autoBidIncrement = 0.0;
    }

    @Override
    public void printInfo() {

        }
    }


