package com.build.ecom.server.handler;

import com.build.ecom.common.constant.ServerConstants;
import com.build.ecom.common.dto.Request;
import com.build.ecom.common.dto.Response;
import com.build.ecom.server.database.DatabaseManager;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Xử lý các request liên quan đến Auction.
 */
public class AuctionHandler {

    /**
     * GET_AUCTIONS: lấy tất cả auctions.
     */
    public Response getAllAuctions(Request request) {
        String sql = """
            SELECT a.*, p.name AS product_name, p.category AS category,
                   u.name AS seller_name, COUNT(b.id) AS bid_count
            FROM auctions a
            JOIN products p ON a.product_id = p.id
            JOIN users u ON a.seller_id = u.id
            LEFT JOIN bids b ON b.auction_id = a.id
            GROUP BY a.id
            ORDER BY a.created_at DESC
        """;
        try {
            List<Map<String, Object>> auctions = queryAuctions(sql, null);
            return Response.ok("Auctions retrieved", auctions);
        } catch (SQLException e) {
            return Response.error("Database error: " + e.getMessage());
        }
    }

    /**
     * GET_ACTIVE_AUCTIONS: lấy các auction đang active (OPEN hoặc RUNNING).
     * OPEN: chưa đến startTime
     * RUNNING: đang diễn ra (từ startTime đến endTime)
     */
    public Response getActiveAuctions(Request request) {
        String sql = """
            SELECT a.*, p.name AS product_name, p.category AS category,
                   u.name AS seller_name, COUNT(b.id) AS bid_count
            FROM auctions a
            JOIN products p ON a.product_id = p.id
            JOIN users u ON a.seller_id = u.id
            LEFT JOIN bids b ON b.auction_id = a.id
            WHERE a.status IN ('OPEN', 'RUNNING', 'ACTIVE')
              AND a.end_time > datetime('now','localtime')
            GROUP BY a.id
            ORDER BY a.end_time ASC
        """;
        try {
            List<Map<String, Object>> auctions = queryAuctions(sql, null);
            return Response.ok("Active auctions retrieved", auctions);
        } catch (SQLException e) {
            return Response.error("Database error: " + e.getMessage());
        }
    }

    /**
     * GET_AUCTION_BY_ID: lấy chi tiết một auction.
     */
    public Response getAuctionById(Request request) {
        int auctionId = ((Number) request.getData().get("auctionId")).intValue();
        String sql = """
            SELECT a.*, p.name AS product_name, p.category AS category,
                   u.name AS seller_name, COUNT(b.id) AS bid_count
            FROM auctions a
            JOIN products p ON a.product_id = p.id
            JOIN users u ON a.seller_id = u.id
            LEFT JOIN bids b ON b.auction_id = a.id
            WHERE a.id = ?
            GROUP BY a.id
        """;
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, auctionId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return Response.ok("Auction found", mapAuction(rs));
            }
            return Response.error("Auction not found");

        } catch (SQLException e) {
            return Response.error("Database error: " + e.getMessage());
        }
    }

    /**
     * GET_SELLER_AUCTIONS: lấy auctions theo seller.
     */
    public Response getSellerAuctions(Request request) {
        Map<String, Object> data = request.getData();
        int sellerId = ((Number) data.get("sellerId")).intValue();
        String status = data.get("status") != null ? (String) data.get("status") : "ALL";

        String sql = """
            SELECT a.*, p.name AS product_name, p.category AS category,
                   u.name AS seller_name, COUNT(b.id) AS bid_count
            FROM auctions a
            JOIN products p ON a.product_id = p.id
            JOIN users u ON a.seller_id = u.id
            LEFT JOIN bids b ON b.auction_id = a.id
            WHERE a.seller_id = ?
        """;

        if (!"ALL".equalsIgnoreCase(status)) {
            sql += " AND a.status='" + status.toUpperCase() + "'";
        }
        sql += " GROUP BY a.id ORDER BY a.created_at DESC";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, sellerId);
            ResultSet rs = ps.executeQuery();
            List<Map<String, Object>> auctions = new ArrayList<>();
            while (rs.next()) {
                auctions.add(mapAuction(rs));
            }
            return Response.ok("Seller auctions retrieved", auctions);

        } catch (SQLException e) {
            return Response.error("Database error: " + e.getMessage());
        }
    }

    /**
     * CREATE_AUCTION: tạo auction mới với status OPEN.
     * Auction sẽ được chuyển sang RUNNING khi startTime đến (bởi AuctionManager scheduler).
     */
    public Response createAuction(Request request) {
        Map<String, Object> data = request.getData();
        int productId = ((Number) data.get("productId")).intValue();
        int sellerId = ((Number) data.get("sellerId")).intValue();
        double startingPrice = ((Number) data.get("startingPrice")).doubleValue();
        double minIncrement = data.get("minIncrement") != null
                ? ((Number) data.get("minIncrement")).doubleValue() : 1000;
        double buyNowPrice = data.get("buyNowPrice") != null
                ? ((Number) data.get("buyNowPrice")).doubleValue() : 0;
        String startTime = (String) data.get("startTime");
        String endTime = (String) data.get("endTime");

        // Xác định status ban đầu: nếu startTime đã qua → RUNNING, ngược lại → OPEN
        String initialStatus = ServerConstants.STATUS_OPEN;
        try {
            java.time.format.DateTimeFormatter dtf = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            java.time.LocalDateTime start = java.time.LocalDateTime.parse(startTime, dtf);
            if (java.time.LocalDateTime.now().isAfter(start)) {
                initialStatus = ServerConstants.STATUS_RUNNING;
            }
        } catch (Exception ignored) {}

        String sql = """
            INSERT INTO auctions (product_id, seller_id, starting_price, current_price,
                min_increment, buy_now_price, start_time, end_time, status)
            VALUES (?,?,?,?,?,?,?,?,?)
        """;
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, productId);
            ps.setInt(2, sellerId);
            ps.setDouble(3, startingPrice);
            ps.setDouble(4, startingPrice);
            ps.setDouble(5, minIncrement);
            ps.setDouble(6, buyNowPrice);
            ps.setString(7, startTime);
            ps.setString(8, endTime);
            ps.setString(9, initialStatus);
            ps.executeUpdate();

            ResultSet keys = ps.getGeneratedKeys();
            int auctionId = keys.next() ? keys.getInt(1) : -1;

            return Response.ok("Auction created (status: " + initialStatus + ")",
                    Map.of("auctionId", auctionId, "status", initialStatus));

        } catch (SQLException e) {
            return Response.error("Database error: " + e.getMessage());
        }
    }

    /**
     * MARK_PAID: đánh dấu auction đã thanh toán (FINISHED → PAID).
     * Chỉ seller hoặc admin mới có quyền.
     */
    public Response markPaid(Request request) {
        Map<String, Object> data = request.getData();
        int auctionId = ((Number) data.get("auctionId")).intValue();

        String sql = "UPDATE auctions SET status=? WHERE id=? AND status=?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, ServerConstants.STATUS_PAID);
            ps.setInt(2, auctionId);
            ps.setString(3, ServerConstants.STATUS_FINISHED);
            int rows = ps.executeUpdate();

            if (rows > 0) {
                // Cập nhật order status
                PreparedStatement updateOrder = conn.prepareStatement(
                        "UPDATE orders SET status='PAID' WHERE auction_id=?");
                updateOrder.setInt(1, auctionId);
                updateOrder.executeUpdate();

                return Response.ok("Auction marked as PAID", Map.of("auctionId", auctionId));
            }
            return Response.error("Auction not found or not in FINISHED status");

        } catch (SQLException e) {
            return Response.error("Database error: " + e.getMessage());
        }
    }

    /**
     * CANCEL_AUCTION: hủy auction (OPEN/RUNNING → CANCELLED).
     * Chỉ seller hoặc admin mới có quyền. Không hủy được auction đã có bid.
     */
    public Response cancelAuction(Request request) {
        Map<String, Object> data = request.getData();
        int auctionId = ((Number) data.get("auctionId")).intValue();

        try (Connection conn = DatabaseManager.getConnection()) {
            // Kiểm tra auction có bid chưa
            PreparedStatement checkBids = conn.prepareStatement(
                    "SELECT COUNT(*) FROM bids WHERE auction_id=?");
            checkBids.setInt(1, auctionId);
            ResultSet rs = checkBids.executeQuery();
            if (rs.next() && rs.getInt(1) > 0) {
                return Response.error("Cannot cancel auction with existing bids");
            }

            // Hủy auction
            PreparedStatement ps = conn.prepareStatement(
                    "UPDATE auctions SET status=? WHERE id=? AND status IN (?,?,?)");
            ps.setString(1, ServerConstants.STATUS_CANCELLED);
            ps.setInt(2, auctionId);
            ps.setString(3, ServerConstants.STATUS_OPEN);
            ps.setString(4, ServerConstants.STATUS_RUNNING);
            ps.setString(5, ServerConstants.STATUS_ACTIVE);
            int rows = ps.executeUpdate();

            if (rows > 0) {
                return Response.ok("Auction cancelled", Map.of("auctionId", auctionId));
            }
            return Response.error("Auction not found or cannot be cancelled");

        } catch (SQLException e) {
            return Response.error("Database error: " + e.getMessage());
        }
    }

    /**
     * GET_STATS: lấy thống kê tổng quan.
     */
    public Response getStats(Request request) {
        try (Connection conn = DatabaseManager.getConnection();
             Statement st = conn.createStatement()) {

            Map<String, Object> stats = new HashMap<>();

            ResultSet rs1 = st.executeQuery("SELECT COUNT(*) FROM users");
            stats.put("userCount", rs1.next() ? rs1.getInt(1) : 0);

            ResultSet rs2 = st.executeQuery("SELECT COUNT(*) FROM products");
            stats.put("productCount", rs2.next() ? rs2.getInt(1) : 0);

            ResultSet rs3 = st.executeQuery("SELECT COUNT(*) FROM auctions");
            stats.put("auctionCount", rs3.next() ? rs3.getInt(1) : 0);

            ResultSet rs4 = st.executeQuery(
                    "SELECT COALESCE(SUM(final_price),0) FROM orders WHERE status='DELIVERED'");
            stats.put("totalRevenue", rs4.next() ? rs4.getDouble(1) : 0);

            return Response.ok("Stats retrieved", stats);

        } catch (SQLException e) {
            return Response.error("Database error: " + e.getMessage());
        }
    }

    // ── Helpers ──

    private List<Map<String, Object>> queryAuctions(String sql, Connection existingConn) throws SQLException {
        try (Connection conn = existingConn != null ? existingConn : DatabaseManager.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            List<Map<String, Object>> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapAuction(rs));
            }
            return list;
        }
    }

    private Map<String, Object> mapAuction(ResultSet rs) throws SQLException {
        Map<String, Object> map = new HashMap<>();
        map.put("id", rs.getInt("id"));
        map.put("productId", rs.getInt("product_id"));
        map.put("productName", rs.getString("product_name"));
        map.put("category", rs.getString("category"));
        map.put("sellerId", rs.getInt("seller_id"));
        map.put("sellerName", rs.getString("seller_name"));
        map.put("startingPrice", rs.getDouble("starting_price"));
        map.put("currentPrice", rs.getDouble("current_price"));
        map.put("minIncrement", rs.getDouble("min_increment"));
        map.put("buyNowPrice", rs.getDouble("buy_now_price"));
        map.put("status", rs.getString("status"));
        try { map.put("bidCount", rs.getInt("bid_count")); } catch (Exception ignored) {}

        int winnerId = rs.getInt("winner_id");
        map.put("winnerId", rs.wasNull() ? null : winnerId);

        String startStr = rs.getString("start_time");
        String endStr = rs.getString("end_time");
        map.put("startTime", startStr != null ? startStr : "");
        map.put("endTime", endStr != null ? endStr : "");

        String createdAt = "";
        try { createdAt = rs.getString("created_at"); } catch (Exception ignored) {}
        map.put("createdAt", createdAt);

        return map;
    }
}