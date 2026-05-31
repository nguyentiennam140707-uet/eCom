package com.build.ecom.server.handler;

import com.build.ecom.common.dto.Request;
import com.build.ecom.common.dto.Response;
import com.build.ecom.server.database.DatabaseManager;

import java.sql.*;
import java.util.*;

/**
 * Xử lý ví tiền: xem số dư, nạp tiền, lịch sử giao dịch.
 */
public class WalletHandler {

    /** GET_WALLET: lấy thông tin ví của user */
    public Response getWallet(Request request) {
        int userId = ((Number) request.getData().get("userId")).intValue();
        try (Connection conn = DatabaseManager.getConnection()) {
            double balance = getOrCreateBalance(conn, userId);
            return Response.ok("Wallet retrieved", Map.of("userId", userId, "balance", balance));
        } catch (SQLException e) {
            return Response.error("Database error: " + e.getMessage());
        }
    }

    /** DEPOSIT: nạp tiền vào ví (mô phỏng) */
    public Response deposit(Request request) {
        Map<String, Object> data = request.getData();
        int userId = ((Number) data.get("userId")).intValue();
        double amount = ((Number) data.get("amount")).doubleValue();

        if (amount <= 0) return Response.error("Số tiền nạp phải lớn hơn 0");

        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                getOrCreateBalance(conn, userId);

                PreparedStatement ps = conn.prepareStatement(
                        "UPDATE wallets SET balance = balance + ? WHERE user_id = ?");
                ps.setDouble(1, amount);
                ps.setInt(2, userId);
                ps.executeUpdate();

                logTransaction(conn, userId, "DEPOSIT", amount, "Nạp tiền vào ví");

                conn.commit();

                double newBalance = getOrCreateBalance(conn, userId);
                return Response.ok("Nạp tiền thành công", Map.of("userId", userId, "balance", newBalance));
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            return Response.error("Database error: " + e.getMessage());
        }
    }

    /** GET_WALLET_HISTORY: lịch sử giao dịch ví */
    public Response getWalletHistory(Request request) {
        int userId = ((Number) request.getData().get("userId")).intValue();
        try (Connection conn = DatabaseManager.getConnection()) {
            PreparedStatement ps = conn.prepareStatement(
                    "SELECT * FROM wallet_transactions WHERE user_id=? ORDER BY created_at DESC LIMIT 50");
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            List<Map<String, Object>> history = new ArrayList<>();
            while (rs.next()) {
                Map<String, Object> row = new HashMap<>();
                row.put("id", rs.getInt("id"));
                row.put("type", rs.getString("type"));
                row.put("amount", rs.getDouble("amount"));
                row.put("description", rs.getString("description"));
                row.put("createdAt", rs.getString("created_at"));
                history.add(row);
            }
            return Response.ok("Wallet history retrieved", history);
        } catch (SQLException e) {
            return Response.error("Database error: " + e.getMessage());
        }
    }

    /** GET_SELLER_REVENUE: doanh thu của seller từ các đơn SOLD */
    public Response getSellerRevenue(Request request) {
        int sellerId = ((Number) request.getData().get("sellerId")).intValue();
        try (Connection conn = DatabaseManager.getConnection()) {
            // Lấy danh sách auction đã SOLD
            PreparedStatement ps = conn.prepareStatement(
                    "SELECT a.id, a.current_price, a.status, a.end_time, " +
                    "p.name as product_name, u.name as winner_name " +
                    "FROM auctions a " +
                    "JOIN products p ON a.product_id = p.id " +
                    "LEFT JOIN users u ON a.winner_id = u.id " +
                    "WHERE a.seller_id = ? AND (a.status = 'SOLD' OR (a.status = 'FINISHED' AND a.winner_id IS NOT NULL)) " +
                    "ORDER BY a.end_time DESC");
            ps.setInt(1, sellerId);
            ResultSet rs = ps.executeQuery();

            List<Map<String, Object>> soldItems = new ArrayList<>();
            double totalRevenue = 0;
            while (rs.next()) {
                Map<String, Object> item = new HashMap<>();
                item.put("auctionId", rs.getInt("id"));
                item.put("productName", rs.getString("product_name"));
                item.put("finalPrice", rs.getDouble("current_price"));
                item.put("winnerName", rs.getString("winner_name"));
                item.put("endTime", rs.getString("end_time"));
                soldItems.add(item);
                totalRevenue += rs.getDouble("current_price");
            }

            Map<String, Object> result = new HashMap<>();
            result.put("soldItems", soldItems);
            result.put("totalRevenue", totalRevenue);
            result.put("soldCount", soldItems.size());
            return Response.ok("Revenue retrieved", result);
        } catch (SQLException e) {
            return Response.error("Database error: " + e.getMessage());
        }
    }

    // ── Helpers ──

    /** Lấy hoặc tạo ví cho user (balance mặc định = 0) */
    private double getOrCreateBalance(Connection conn, int userId) throws SQLException {
        PreparedStatement ps = conn.prepareStatement("SELECT balance FROM wallets WHERE user_id=?");
        ps.setInt(1, userId);
        ResultSet rs = ps.executeQuery();
        if (rs.next()) {
            return rs.getDouble("balance");
        }
        // Tạo ví mới
        PreparedStatement insert = conn.prepareStatement("INSERT INTO wallets (user_id, balance) VALUES (?, 0)");
        insert.setInt(1, userId);
        insert.executeUpdate();
        return 0;
    }

    /** Ghi log giao dịch */
    private void logTransaction(Connection conn, int userId, String type, double amount, String desc) throws SQLException {
        PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO wallet_transactions (user_id, type, amount, description) VALUES (?,?,?,?)");
        ps.setInt(1, userId);
        ps.setString(2, type);
        ps.setDouble(3, amount);
        ps.setString(4, desc);
        ps.executeUpdate();
    }
}