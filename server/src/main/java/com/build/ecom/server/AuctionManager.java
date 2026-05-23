package com.build.ecom.server;

import com.build.ecom.common.constant.ServerConstants;
import com.build.ecom.common.dto.Response;
import com.build.ecom.server.database.DatabaseManager;
import com.build.ecom.server.network.ClientConnectionManager;
import com.build.ecom.server.observer.AuctionSubject;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Singleton quản lý lifecycle auctions.
 * Chạy scheduler định kỳ kiểm tra auction hết hạn, đóng lại, xác định winner.
 */
public class AuctionManager {

    private static final AuctionManager INSTANCE = new AuctionManager();
    private ScheduledExecutorService scheduler;
    private static final int CHECK_INTERVAL = 5; // seconds
    private final AuctionSubject auctionSubject = AuctionSubject.getInstance();

    private AuctionManager() {}

    public static AuctionManager getInstance() {
        return INSTANCE;
    }

    public void start() {
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "AuctionManager");
            t.setDaemon(true);
            return t;
        });
        scheduler.scheduleAtFixedRate(this::checkExpiredAuctions,
                CHECK_INTERVAL, CHECK_INTERVAL, TimeUnit.SECONDS);
        System.out.println("[AUCTION_MGR] Started (check every " + CHECK_INTERVAL + "s)");
    }

    public void stop() {
        if (scheduler != null) scheduler.shutdownNow();
        System.out.println("[AUCTION_MGR] Stopped.");
    }

    private void checkExpiredAuctions() {
        // 1. Chuyển OPEN → RUNNING khi startTime đến
        String openToRunningSql = """
            UPDATE auctions SET status = '%s'
            WHERE status = '%s' AND start_time <= datetime('now','localtime')
        """.formatted(ServerConstants.STATUS_RUNNING, ServerConstants.STATUS_OPEN);

        try (Connection conn = DatabaseManager.getConnection();
             Statement st = conn.createStatement()) {
            int activated = st.executeUpdate(openToRunningSql);
            if (activated > 0) {
                System.out.println("[AUCTION_MGR] " + activated + " auction(s) OPEN → RUNNING");
            }
        } catch (SQLException e) {
            System.err.println("[AUCTION_MGR] Error activating auctions: " + e.getMessage());
        }

        // 2. Đóng auction hết hạn (RUNNING/ACTIVE → FINISHED/CANCELLED)
        String expiredSql = """
            SELECT a.id, a.product_id, a.current_price, a.seller_id,
                   p.name AS product_name FROM auctions a
            JOIN products p ON a.product_id = p.id
            WHERE a.status IN ('RUNNING', 'ACTIVE')
              AND a.end_time <= datetime('now','localtime')
        """;

        try (Connection conn = DatabaseManager.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(expiredSql)) {

            while (rs.next()) {
                closeAuction(conn, rs.getInt("id"), rs.getInt("product_id"),
                        rs.getDouble("current_price"), rs.getInt("seller_id"),
                        rs.getString("product_name"));
            }
        } catch (SQLException e) {
            System.err.println("[AUCTION_MGR] Error checking expired: " + e.getMessage());
        }
    }

    private void closeAuction(Connection conn, int auctionId, int productId,
                               double currentPrice, int sellerId, String productName) {
        try {
            conn.setAutoCommit(false);

            // Find winner
            PreparedStatement fw = conn.prepareStatement(
                    "SELECT bidder_id, bidder_name FROM bids WHERE auction_id=? ORDER BY amount DESC LIMIT 1");
            fw.setInt(1, auctionId);
            ResultSet wr = fw.executeQuery();

            Integer winnerId = null;
            String winnerName = null;
            if (wr.next()) {
                winnerId = wr.getInt("bidder_id");
                winnerName = wr.getString("bidder_name");
            }

            // Update auction status
            if (winnerId != null) {
                PreparedStatement up = conn.prepareStatement(
                        "UPDATE auctions SET status='FINISHED', winner_id=? WHERE id=?");
                up.setInt(1, winnerId);
                up.setInt(2, auctionId);
                up.executeUpdate();

                // Create order
                PreparedStatement co = conn.prepareStatement(
                        "INSERT INTO orders (auction_id, buyer_id, seller_id, final_price, status) VALUES (?,?,?,?,?)");
                co.setInt(1, auctionId);
                co.setInt(2, winnerId);
                co.setInt(3, sellerId);
                co.setDouble(4, currentPrice);
                co.setString(5, "PENDING");
                co.executeUpdate();
            } else {
                PreparedStatement up = conn.prepareStatement(
                        "UPDATE auctions SET status='CANCELLED' WHERE id=?");
                up.setInt(1, auctionId);
                up.executeUpdate();
            }

            conn.commit();

            // Chuẩn bị data và notify observers (Observer Pattern)
            Map<String, Object> data = new HashMap<>();
            data.put("auctionId", auctionId);
            data.put("productName", productName);
            data.put("finalPrice", currentPrice);
            data.put("winnerId", winnerId);
            data.put("winnerName", winnerName);
            data.put("status", winnerId != null ? "FINISHED" : "CANCELLED");

            auctionSubject.notifyObservers(ServerConstants.BROADCAST_AUCTION_END, auctionId, data);

            System.out.println("[AUCTION_MGR] #" + auctionId + " closed"
                    + (winnerId != null ? " winner=" + winnerName : " no bids"));

        } catch (SQLException e) {
            try { conn.rollback(); } catch (SQLException ignored) {}
            System.err.println("[AUCTION_MGR] Close error: " + e.getMessage());
        }
    }
}