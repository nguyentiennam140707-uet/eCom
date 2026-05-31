package com.build.ecom.Services;

import com.build.ecom.client.network.SocketClient;
import com.build.ecom.common.constant.ServerConstants;
import com.build.ecom.common.dto.Request;
import com.build.ecom.common.dto.Response;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.sql.*;
import java.util.*;

/**
 * Client-side service cho ví tiền.
 * Hỗ trợ cả socket mode và local mode.
 */
public class WalletService {

    private static final SocketClient socket = SocketClient.getInstance();
    private static final ObjectMapper mapper = new ObjectMapper();

    /** Lấy số dư ví */
    public static double getBalance(int userId) {
        if (!ServiceProvider.isSocketMode()) {
            return getBalanceLocal(userId);
        }
        Map<String, Object> data = Map.of("userId", userId);
        Response resp = socket.sendRequest(new Request(ServerConstants.ACTION_GET_WALLET, data));
        if (resp.isSuccess() && resp.getData() instanceof Map<?, ?> map) {
            Object bal = map.get("balance");
            return bal instanceof Number ? ((Number) bal).doubleValue() : 0;
        }
        return 0;
    }

    /** Nạp tiền vào ví */
    public static String deposit(int userId, double amount) {
        if (!ServiceProvider.isSocketMode()) {
            return depositLocal(userId, amount);
        }
        Map<String, Object> data = new HashMap<>();
        data.put("userId", userId);
        data.put("amount", amount);
        Response resp = socket.sendRequest(new Request(ServerConstants.ACTION_DEPOSIT, data));
        if (resp.isSuccess()) {
            return "success";
        }
        return resp.getMessage();
    }

    /** Lấy lịch sử giao dịch ví */
    public static List<Map<String, Object>> getHistory(int userId) {
        if (!ServiceProvider.isSocketMode()) {
            return getHistoryLocal(userId);
        }
        Map<String, Object> data = Map.of("userId", userId);
        Response resp = socket.sendRequest(new Request(ServerConstants.ACTION_GET_WALLET_HISTORY, data));
        if (resp.isSuccess()) {
            try {
                return mapper.convertValue(resp.getData(), new TypeReference<List<Map<String, Object>>>() {});
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return List.of();
    }

    /** Lấy doanh thu seller */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> getSellerRevenue(int sellerId) {
        if (!ServiceProvider.isSocketMode()) {
            return getSellerRevenueLocal(sellerId);
        }
        Map<String, Object> data = Map.of("sellerId", sellerId);
        Response resp = socket.sendRequest(new Request(ServerConstants.ACTION_GET_SELLER_REVENUE, data));
        if (resp.isSuccess() && resp.getData() != null) {
            try {
                Object rawData = resp.getData();
                // resp.getData() thường đã là Map<String, Object> do Jackson deserialize
                if (rawData instanceof Map<?, ?> rawMap) {
                    Map<String, Object> result = new HashMap<>();
                    // Copy các key cơ bản (cast an toàn)
                    Object totalRev = rawMap.get("totalRevenue");
                    result.put("totalRevenue", totalRev instanceof Number ? ((Number) totalRev).doubleValue() : 0);
                    Object soldCnt = rawMap.get("soldCount");
                    result.put("soldCount", soldCnt instanceof Number ? ((Number) soldCnt).intValue() : 0);
                    
                    // Parse soldItems - có thể là List<Map> hoặc List<LinkedHashMap>
                    Object soldItemsObj = rawMap.get("soldItems");
                    List<Map<String, Object>> soldItems = new ArrayList<>();
                    if (soldItemsObj instanceof List<?> rawList) {
                        for (Object item : rawList) {
                            if (item instanceof Map<?, ?> itemMap) {
                                Map<String, Object> m = new HashMap<>();
                                itemMap.forEach((k, v) -> m.put(String.valueOf(k), v));
                                soldItems.add(m);
                            }
                        }
                    }
                    result.put("soldItems", soldItems);
                    return result;
                }
                // Fallback: thử convertValue
                return mapper.convertValue(rawData, new TypeReference<Map<String, Object>>() {});
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return Map.of("soldItems", List.of(), "totalRevenue", 0, "soldCount", 0);
    }

    // ── Local mode helpers ──

    private static double getBalanceLocal(int userId) {
        try (Connection conn = DatabaseService.getConnection()) {
            ensureWallet(conn, userId);
            PreparedStatement ps = conn.prepareStatement("SELECT balance FROM wallets WHERE user_id=?");
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getDouble("balance");
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    private static String depositLocal(int userId, double amount) {
        if (amount <= 0) return "Số tiền nạp phải lớn hơn 0";
        try (Connection conn = DatabaseService.getConnection()) {
            ensureWallet(conn, userId);
            PreparedStatement ps = conn.prepareStatement("UPDATE wallets SET balance = balance + ? WHERE user_id=?");
            ps.setDouble(1, amount);
            ps.setInt(2, userId);
            ps.executeUpdate();

            PreparedStatement log = conn.prepareStatement(
                    "INSERT INTO wallet_transactions (user_id, type, amount, description) VALUES (?,?,?,?)");
            log.setInt(1, userId);
            log.setString(2, "DEPOSIT");
            log.setDouble(3, amount);
            log.setString(4, "Nạp tiền vào ví");
            log.executeUpdate();
            return "success";
        } catch (SQLException e) {
            e.printStackTrace();
            return "Database error: " + e.getMessage();
        }
    }

    private static List<Map<String, Object>> getHistoryLocal(int userId) {
        List<Map<String, Object>> list = new ArrayList<>();
        try (Connection conn = DatabaseService.getConnection()) {
            PreparedStatement ps = conn.prepareStatement(
                    "SELECT * FROM wallet_transactions WHERE user_id=? ORDER BY created_at DESC LIMIT 50");
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                Map<String, Object> row = new HashMap<>();
                row.put("id", rs.getInt("id"));
                row.put("type", rs.getString("type"));
                row.put("amount", rs.getDouble("amount"));
                row.put("description", rs.getString("description"));
                row.put("createdAt", rs.getString("created_at"));
                list.add(row);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    private static Map<String, Object> getSellerRevenueLocal(int sellerId) {
        Map<String, Object> result = new HashMap<>();
        List<Map<String, Object>> soldItems = new ArrayList<>();
        double totalRevenue = 0;
        try (Connection conn = DatabaseService.getConnection()) {
            PreparedStatement ps = conn.prepareStatement(
                    "SELECT a.id, a.current_price, a.end_time, p.name as product_name, u.name as winner_name " +
                    "FROM auctions a JOIN products p ON a.product_id = p.id LEFT JOIN users u ON a.winner_id = u.id " +
                    "WHERE a.seller_id = ? AND (a.status = 'SOLD' OR (a.status = 'FINISHED' AND a.winner_id IS NOT NULL)) ORDER BY a.end_time DESC");
            ps.setInt(1, sellerId);
            ResultSet rs = ps.executeQuery();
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
        } catch (SQLException e) {
            e.printStackTrace();
        }
        result.put("soldItems", soldItems);
        result.put("totalRevenue", totalRevenue);
        result.put("soldCount", soldItems.size());
        return result;
    }

    private static void ensureWallet(Connection conn, int userId) throws SQLException {
        PreparedStatement ps = conn.prepareStatement("SELECT 1 FROM wallets WHERE user_id=?");
        ps.setInt(1, userId);
        ResultSet rs = ps.executeQuery();
        if (!rs.next()) {
            PreparedStatement insert = conn.prepareStatement("INSERT INTO wallets (user_id, balance) VALUES (?, 0)");
            insert.setInt(1, userId);
            insert.executeUpdate();
        }
    }
}
