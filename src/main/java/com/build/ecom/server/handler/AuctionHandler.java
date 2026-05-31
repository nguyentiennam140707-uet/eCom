package com.build.ecom.server.handler;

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
     * GET_ACTIVE_AUCTIONS: lấy các auction đang active.
     */
    public Response getActiveAuctions(Request request) {
        String sql = """
            SELECT a.*, p.name AS product_name, p.category AS category,
                   u.name AS seller_name, COUNT(b.id) AS bid_count
            FROM auctions a
            JOIN products p ON a.product_id = p.id
            JOIN users u ON a.seller_id = u.id
            LEFT JOIN bids b ON b.auction_id = a.id
            WHERE a.status='ACTIVE' AND a.end_time > datetime('now','localtime')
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
     * CREATE_AUCTION: tạo auction mới.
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

        String sql = """
            INSERT INTO auctions (product_id, seller_id, starting_price, current_price,
                min_increment, buy_now_price, start_time, end_time, status)
            VALUES (?,?,?,?,?,?,?,?, 'ACTIVE')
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
            ps.executeUpdate();

            ResultSet keys = ps.getGeneratedKeys();
            int auctionId = keys.next() ? keys.getInt(1) : -1;

            // Phát sóng (Broadcast) sự kiện có phiên đấu giá mới tới TOÀN BỘ clients đang online
            try {
                Response broadcastResp = Response.ok("Một phiên đấu giá mới vừa được đăng bán!", Map.of("auctionId", auctionId));
                broadcastResp.setAction(com.build.ecom.common.constant.ServerConstants.BROADCAST_NEW_AUCTION);
                com.build.ecom.server.network.ClientConnectionManager.getInstance().broadcastToAll(broadcastResp);
                System.out.println("[SERVER-BROADCAST] Đã phát sóng phiên đấu giá mới thành công (ID: " + auctionId + ")");
            } catch (Exception ex) {
                System.err.println("[SERVER-BROADCAST] Lỗi phát sóng đấu giá mới: " + ex.getMessage());
            }

            return Response.ok("Auction created", Map.of("auctionId", auctionId));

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
                    "SELECT COALESCE(SUM(current_price),0) FROM auctions WHERE status='SOLD' OR (status='FINISHED' AND winner_id IS NOT NULL)");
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