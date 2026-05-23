package com.build.ecom.common.constant;

/**
 * Các hằng số dùng chung giữa Server và Client.
 */
public final class ServerConstants {

    private ServerConstants() {} // Prevent instantiation

    // ── Network ──
    public static final int SERVER_PORT = 9999;
    public static final String SERVER_HOST = "localhost";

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

    public static final String ACTION_GET_STATS       = "GET_STATS";
    public static final String ACTION_MARK_PAID       = "MARK_PAID";
    public static final String ACTION_CANCEL_AUCTION  = "CANCEL_AUCTION";
    public static final String ACTION_REGISTER_AUTO_BID = "REGISTER_AUTO_BID";

    // ── Auction viewer subscribe/unsubscribe ──
    public static final String ACTION_VIEW_AUCTION  = "VIEW_AUCTION";
    public static final String ACTION_LEAVE_AUCTION = "LEAVE_AUCTION";

    // ── Broadcast actions (Server → Client) ──
    public static final String BROADCAST_BID_UPDATE      = "BID_UPDATE";
    public static final String BROADCAST_AUCTION_END     = "AUCTION_END";
    public static final String BROADCAST_NEW_AUCTION     = "NEW_AUCTION";
    public static final String BROADCAST_ANTI_SNIPING    = "ANTI_SNIPING";

    // ── Auction status constants ──
    /** Auction được tạo, chưa đến startTime */
    public static final String STATUS_OPEN = "OPEN";
    /** Auction đang diễn ra (từ startTime đến endTime) */
    public static final String STATUS_RUNNING = "RUNNING";
    /** Alias: ACTIVE = RUNNING (backward compatible) */
    public static final String STATUS_ACTIVE = "ACTIVE";
    /** Auction đã kết thúc, có winner */
    public static final String STATUS_FINISHED = "FINISHED";
    /** Người thắng đã thanh toán */
    public static final String STATUS_PAID = "PAID";
    /** Auction bị hủy (không có bid / seller hủy) */
    public static final String STATUS_CANCELLED = "CANCELLED";

    // ── Anti-sniping config ──
    /** Số giây cuối để kích hoạt anti-sniping (VD: 30 giây cuối) */
    public static final int ANTI_SNIPING_THRESHOLD_SECONDS = 30;
    /** Số giây gia hạn khi anti-sniping bị kích hoạt */
    public static final int ANTI_SNIPING_EXTENSION_SECONDS = 60;
}
