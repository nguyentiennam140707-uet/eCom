package com.build.ecom.server.observer;

import java.util.Map;

/**
 * Observer interface cho Auction events.
 * Các observer sẽ được notify khi có sự kiện xảy ra trong auction:
 * - BID_UPDATE: khi có bid mới
 * - AUCTION_END: khi auction kết thúc
 * - ANTI_SNIPING: khi auction bị gia hạn do anti-sniping
 *
 * Áp dụng Observer Pattern (GoF).
 */
public interface AuctionObserver {

    /**
     * Được gọi khi có sự kiện mới trong auction.
     *
     * @param event     loại sự kiện (BID_UPDATE, AUCTION_END, ANTI_SNIPING)
     * @param auctionId ID của auction
     * @param data      dữ liệu sự kiện (key-value)
     */
    void onAuctionEvent(String event, int auctionId, Map<String, Object> data);
}