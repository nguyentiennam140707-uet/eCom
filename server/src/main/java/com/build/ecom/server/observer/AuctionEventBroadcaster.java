package com.build.ecom.server.observer;

import com.build.ecom.common.constant.ServerConstants;
import com.build.ecom.common.dto.Response;
import com.build.ecom.server.network.ClientConnectionManager;

import java.util.Map;

/**
 * Concrete Observer: broadcast auction events tới clients qua socket.
 *
 * Khi nhận event từ AuctionSubject:
 * - BID_UPDATE → broadcast cho viewers của auction
 * - AUCTION_END → broadcast cho tất cả clients
 * - ANTI_SNIPING → broadcast cho viewers + cập nhật endTime mới
 *
 * Áp dụng Observer Pattern (GoF) - ConcreteObserver role.
 */
public class AuctionEventBroadcaster implements AuctionObserver {

    private static final AuctionEventBroadcaster INSTANCE = new AuctionEventBroadcaster();
    private final ClientConnectionManager connectionManager = ClientConnectionManager.getInstance();

    private AuctionEventBroadcaster() {}

    public static AuctionEventBroadcaster getInstance() {
        return INSTANCE;
    }

    @Override
    public void onAuctionEvent(String event, int auctionId, Map<String, Object> data) {
        switch (event) {
            case ServerConstants.BROADCAST_BID_UPDATE -> handleBidUpdate(auctionId, data);
            case ServerConstants.BROADCAST_AUCTION_END -> handleAuctionEnd(auctionId, data);
            case ServerConstants.BROADCAST_ANTI_SNIPING -> handleAntiSniping(auctionId, data);
            default -> System.out.println("[BROADCASTER] Unknown event: " + event);
        }
    }

    private void handleBidUpdate(int auctionId, Map<String, Object> data) {
        Response resp = new Response(true, "New bid placed", data);
        resp.setAction(ServerConstants.BROADCAST_BID_UPDATE);
        connectionManager.broadcastToAuctionViewers(auctionId, resp);
        System.out.println("[BROADCASTER] BID_UPDATE sent to viewers of auction #" + auctionId);
    }

    private void handleAuctionEnd(int auctionId, Map<String, Object> data) {
        Response resp = new Response(true, "Auction ended", data);
        resp.setAction(ServerConstants.BROADCAST_AUCTION_END);
        connectionManager.broadcastToAll(resp);
        System.out.println("[BROADCASTER] AUCTION_END broadcast for auction #" + auctionId);
    }

    private void handleAntiSniping(int auctionId, Map<String, Object> data) {
        Response resp = new Response(true, "Auction time extended (anti-sniping)", data);
        resp.setAction(ServerConstants.BROADCAST_ANTI_SNIPING);
        connectionManager.broadcastToAuctionViewers(auctionId, resp);
        System.out.println("[BROADCASTER] ANTI_SNIPING sent to viewers of auction #" + auctionId);
    }
}