package com.build.ecom.server.observer;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Subject (Observable) cho Auction events.
 * Quản lý danh sách observers và dispatch events.
 * Thread-safe sử dụng ConcurrentHashMap.newKeySet().
 *
 * Áp dụng Observer Pattern (GoF) - Subject role.
 *
 * Usage:
 *   AuctionSubject subject = AuctionSubject.getInstance();
 *   subject.registerObserver(observer);
 *   subject.notifyObservers("BID_UPDATE", auctionId, data);
 */
public class AuctionSubject {

    private static final AuctionSubject INSTANCE = new AuctionSubject();

    // Set các observer đang đăng ký (thread-safe)
    private final Set<AuctionObserver> observers = ConcurrentHashMap.newKeySet();

    private AuctionSubject() {}

    public static AuctionSubject getInstance() {
        return INSTANCE;
    }

    /**
     * Đăng ký observer mới.
     */
    public void registerObserver(AuctionObserver observer) {
        observers.add(observer);
        System.out.println("[OBSERVER] Registered. Total: " + observers.size());
    }

    /**
     * Hủy đăng ký observer.
     */
    public void removeObserver(AuctionObserver observer) {
        observers.remove(observer);
        System.out.println("[OBSERVER] Removed. Total: " + observers.size());
    }

    /**
     * Thông báo cho tất cả observers khi có sự kiện auction.
     *
     * @param event     loại sự kiện
     * @param auctionId ID auction
     * @param data      dữ liệu sự kiện
     */
    public void notifyObservers(String event, int auctionId, Map<String, Object> data) {
        for (AuctionObserver observer : observers) {
            try {
                observer.onAuctionEvent(event, auctionId, data);
            } catch (Exception e) {
                System.err.println("[OBSERVER] Error notifying observer: " + e.getMessage());
            }
        }
    }

    /**
     * Lấy số lượng observer hiện tại.
     */
    public int getObserverCount() {
        return observers.size();
    }
}