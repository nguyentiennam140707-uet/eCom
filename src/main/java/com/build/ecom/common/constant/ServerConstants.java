package com.build.ecom.common.constant;

/**
 * Các hằng số dùng chung giữa Server và Client.
 */
public final class ServerConstants {

    private ServerConstants() {} // Prevent instantiation

    // ── Network ──
    public static final int SERVER_PORT = 9999;
    public static final String SERVER_HOST = "192.168.61.3";

    // ── Action names (Client → Server) ──
    public static final String ACTION_LOGIN       = "LOGIN";
    public static final String ACTION_REGISTER    = "REGISTER";
    public static final String ACTION_GET_USERS   = "GET_USERS";
    public static final String ACTION_UPDATE_USER = "UPDATE_USER_STATUS";
    public static final String ACTION_DELETE_USER = "DELETE_USER";

    public static final String ACTION_GET_AUCTIONS        = "GET_AUCTIONS";
    public static final String ACTION_GET_ACTIVE_AUCTIONS = "GET_ACTIVE_AUCTIONS";
    public static final String ACTION_GET_AUCTION_BY_ID   = "GET_AUCTION_BY_ID";
    public static final String ACTION_CREATE_AUCTION      = "CREATE_AUCTION";
    public static final String ACTION_GET_SELLER_AUCTIONS = "GET_SELLER_AUCTIONS";

    public static final String ACTION_GET_PRODUCTS    = "GET_PRODUCTS";
    public static final String ACTION_CREATE_PRODUCT  = "CREATE_PRODUCT";

    public static final String ACTION_PLACE_BID       = "PLACE_BID";
    public static final String ACTION_GET_BIDS_BIDDER = "GET_BIDS_BIDDER";
    public static final String ACTION_GET_BIDS_AUCTION = "GET_BIDS_AUCTION";

    public static final String ACTION_GET_STATS = "GET_STATS";

    // ── Auto-Bidding ──
    public static final String ACTION_REGISTER_AUTO_BID = "REGISTER_AUTO_BID";

    // ── Wallet ──
    public static final String ACTION_GET_WALLET         = "GET_WALLET";
    public static final String ACTION_DEPOSIT            = "DEPOSIT";
    public static final String ACTION_GET_WALLET_HISTORY = "GET_WALLET_HISTORY";
    public static final String ACTION_GET_SELLER_REVENUE = "GET_SELLER_REVENUE";

    // ── Auction viewer subscribe/unsubscribe ──
    public static final String ACTION_VIEW_AUCTION  = "VIEW_AUCTION";
    public static final String ACTION_LEAVE_AUCTION = "LEAVE_AUCTION";

    // ── Broadcast actions (Server → Client) ──
    public static final String BROADCAST_BID_UPDATE    = "BID_UPDATE";
    public static final String BROADCAST_AUCTION_END   = "AUCTION_END";
    public static final String BROADCAST_NEW_AUCTION   = "NEW_AUCTION";
}
