package com.build.ecom.client.service;

import com.build.ecom.client.network.SocketClient;
import com.build.ecom.common.constant.ServerConstants;
import com.build.ecom.common.dto.Request;
import com.build.ecom.common.dto.Response;

import java.util.HashMap;
import java.util.Map;

/**
 * Service proxy phía client.
 * Cung cấp API đơn giản cho controllers gọi mà không cần biết về socket.
 * Mỗi method tạo Request, gửi qua SocketClient, trả về Response.
 */
public class ClientServiceProxy {

    private final SocketClient socketClient = SocketClient.getInstance();

    // ═══════════════════════════════════════════════════
    // Auth
    // ═══════════════════════════════════════════════════

    public Response login(String email, String password, String role) {
        Map<String, Object> data = new HashMap<>();
        data.put("email", email);
        data.put("password", password);
        data.put("role", role);
        return socketClient.sendRequest(new Request(ServerConstants.ACTION_LOGIN, data));
    }

    public Response register(String name, String email, String password, String role) {
        Map<String, Object> data = new HashMap<>();
        data.put("name", name);
        data.put("email", email);
        data.put("password", password);
        data.put("role", role);
        return socketClient.sendRequest(new Request(ServerConstants.ACTION_REGISTER, data));
    }

    // ═══════════════════════════════════════════════════
    // Users (Admin)
    // ═══════════════════════════════════════════════════

    public Response getAllUsers() {
        return socketClient.sendRequest(new Request(ServerConstants.ACTION_GET_USERS, null));
    }

    public Response updateUserStatus(int userId, String status) {
        Map<String, Object> data = new HashMap<>();
        data.put("userId", userId);
        data.put("status", status);
        return socketClient.sendRequest(new Request(ServerConstants.ACTION_UPDATE_USER, data));
    }

    public Response deleteUser(int userId) {
        Map<String, Object> data = new HashMap<>();
        data.put("userId", userId);
        return socketClient.sendRequest(new Request(ServerConstants.ACTION_DELETE_USER, data));
    }

    // ═══════════════════════════════════════════════════
    // Products
    // ═══════════════════════════════════════════════════

    public Response getAllProducts() {
        return socketClient.sendRequest(new Request(ServerConstants.ACTION_GET_PRODUCTS, null));
    }

    public Response createProduct(String name, String description, String category,
                                   String condition, String imagePath, int sellerId) {
        Map<String, Object> data = new HashMap<>();
        data.put("name", name);
        data.put("description", description);
        data.put("category", category);
        data.put("condition", condition);
        data.put("imagePath", imagePath);
        data.put("sellerId", sellerId);
        return socketClient.sendRequest(new Request(ServerConstants.ACTION_CREATE_PRODUCT, data));
    }

    // ═══════════════════════════════════════════════════
    // Auctions
    // ═══════════════════════════════════════════════════

    public Response getAllAuctions() {
        return socketClient.sendRequest(new Request(ServerConstants.ACTION_GET_AUCTIONS, null));
    }

    public Response getActiveAuctions() {
        return socketClient.sendRequest(new Request(ServerConstants.ACTION_GET_ACTIVE_AUCTIONS, null));
    }

    public Response getAuctionById(int auctionId) {
        Map<String, Object> data = new HashMap<>();
        data.put("auctionId", auctionId);
        return socketClient.sendRequest(new Request(ServerConstants.ACTION_GET_AUCTION_BY_ID, data));
    }

    public Response getSellerAuctions(int sellerId, String status) {
        Map<String, Object> data = new HashMap<>();
        data.put("sellerId", sellerId);
        data.put("status", status);
        return socketClient.sendRequest(new Request(ServerConstants.ACTION_GET_SELLER_AUCTIONS, data));
    }

    public Response createAuction(int productId, int sellerId, double startingPrice,
                                   double minIncrement, double buyNowPrice,
                                   String startTime, String endTime) {
        Map<String, Object> data = new HashMap<>();
        data.put("productId", productId);
        data.put("sellerId", sellerId);
        data.put("startingPrice", startingPrice);
        data.put("minIncrement", minIncrement);
        data.put("buyNowPrice", buyNowPrice);
        data.put("startTime", startTime);
        data.put("endTime", endTime);
        return socketClient.sendRequest(new Request(ServerConstants.ACTION_CREATE_AUCTION, data));
    }

    // ═══════════════════════════════════════════════════
    // Bids
    // ═══════════════════════════════════════════════════

    public Response placeBid(int auctionId, int bidderId, double amount, String bidderName) {
        Map<String, Object> data = new HashMap<>();
        data.put("auctionId", auctionId);
        data.put("bidderId", bidderId);
        data.put("amount", amount);
        data.put("bidderName", bidderName);
        return socketClient.sendRequest(new Request(ServerConstants.ACTION_PLACE_BID, data));
    }

    public Response getBidsByBidder(int bidderId) {
        Map<String, Object> data = new HashMap<>();
        data.put("bidderId", bidderId);
        return socketClient.sendRequest(new Request(ServerConstants.ACTION_GET_BIDS_BIDDER, data));
    }

    public Response getBidsForAuction(int auctionId) {
        Map<String, Object> data = new HashMap<>();
        data.put("auctionId", auctionId);
        return socketClient.sendRequest(new Request(ServerConstants.ACTION_GET_BIDS_AUCTION, data));
    }

    // ═══════════════════════════════════════════════════
    // Auction Viewer (subscribe/unsubscribe realtime)
    // ═══════════════════════════════════════════════════

    public Response viewAuction(int auctionId) {
        Map<String, Object> data = new HashMap<>();
        data.put("auctionId", auctionId);
        return socketClient.sendRequest(new Request(ServerConstants.ACTION_VIEW_AUCTION, data));
    }

    public Response leaveAuction(int auctionId) {
        Map<String, Object> data = new HashMap<>();
        data.put("auctionId", auctionId);
        return socketClient.sendRequest(new Request(ServerConstants.ACTION_LEAVE_AUCTION, data));
    }

    // ═══════════════════════════════════════════════════
    // Auction Lifecycle (Phase 4)
    // ═══════════════════════════════════════════════════

    public Response markPaid(int auctionId) {
        Map<String, Object> data = new HashMap<>();
        data.put("auctionId", auctionId);
        return socketClient.sendRequest(new Request(ServerConstants.ACTION_MARK_PAID, data));
    }

    public Response cancelAuction(int auctionId) {
        Map<String, Object> data = new HashMap<>();
        data.put("auctionId", auctionId);
        return socketClient.sendRequest(new Request(ServerConstants.ACTION_CANCEL_AUCTION, data));
    }

    public Response registerAutoBid(int auctionId, int bidderId, double maxBid, double increment) {
        Map<String, Object> data = new HashMap<>();
        data.put("auctionId", auctionId);
        data.put("bidderId", bidderId);
        data.put("maxBid", maxBid);
        data.put("increment", increment);
        return socketClient.sendRequest(new Request(ServerConstants.ACTION_REGISTER_AUTO_BID, data));
    }

    // ═══════════════════════════════════════════════════
    // Stats
    // ═══════════════════════════════════════════════════

    public Response getStats() {
        return socketClient.sendRequest(new Request(ServerConstants.ACTION_GET_STATS, null));
    }
}
