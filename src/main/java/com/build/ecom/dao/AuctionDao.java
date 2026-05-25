package com.build.ecom.dao;

import com.build.ecom.Models.Seller.Auction;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO cho bảng auctions.
 * Chứa toàn bộ câu lệnh SQL thao tác với bảng auctions.
 * Nhận Connection từ bên ngoài để hỗ trợ quản lý transaction linh hoạt.
 */
public class AuctionDao {

    // ── SQL fragment dùng chung ────────────────────────────────────────────────
    private static final String BASE_SELECT = """
        SELECT a.*, p.name AS product_name, p.category AS category,
               u.name AS seller_name, COUNT(b.id) AS bid_count
        FROM auctions a
        JOIN products p ON a.product_id = p.id
        JOIN users    u ON a.seller_id  = u.id
        LEFT JOIN bids b ON b.auction_id = a.id
    """;

    /**
     * Lấy tất cả phiên đấu giá, sắp xếp mới nhất trước.
     */
    public List<Auction> getAllAuctions(Connection conn) throws SQLException {
        String sql = BASE_SELECT + " GROUP BY a.id ORDER BY a.created_at DESC";
        return queryList(conn, sql, ps -> {});
    }

    /**
     * Lấy các phiên đấu giá đang hoạt động (status=ACTIVE và chưa hết hạn).
     */
    public List<Auction> getActiveAuctions(Connection conn) throws SQLException {
        String sql = BASE_SELECT
                + " WHERE a.status='ACTIVE' AND a.end_time > datetime('now','localtime')"
                + " GROUP BY a.id ORDER BY a.end_time ASC";
        return queryList(conn, sql, ps -> {});
    }

    /**
     * Lấy danh sách phiên đấu giá theo seller, có lọc theo trạng thái.
     * @param status truyền "ALL" để lấy tất cả, hoặc tên status cụ thể như "ACTIVE", "FINISHED".
     */
    public List<Auction> getAuctionsBySellerAndStatus(Connection conn, int sellerId, String status) throws SQLException {
        String sql = BASE_SELECT + " WHERE a.seller_id=?";
        if (status != null && !status.equalsIgnoreCase("ALL")) {
            sql += " AND a.status='" + status.toUpperCase() + "'";
        }
        sql += " GROUP BY a.id ORDER BY a.created_at DESC";

        final String finalSql = sql;
        return queryList(conn, finalSql, ps -> ps.setInt(1, sellerId));
    }

    /**
     * Lấy chi tiết một phiên đấu giá theo ID.
     * @return đối tượng Auction, hoặc null nếu không tìm thấy.
     */
    public Auction getAuctionById(Connection conn, int auctionId) throws SQLException {
        String sql = BASE_SELECT + " WHERE a.id=? GROUP BY a.id";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, auctionId);
            ResultSet rs = ps.executeQuery();
            return rs.next() ? mapAuction(rs) : null;
        }
    }

    /**
     * Tạo mới phiên đấu giá từ đối tượng Auction.
     * @return ID tự sinh của phiên đấu giá vừa tạo, hoặc -1 nếu thất bại.
     */
    public int createAuction(Connection conn, Auction a) throws SQLException {
        String sql = """
            INSERT INTO auctions (product_id, seller_id, starting_price, current_price,
                min_increment, buy_now_price, start_time, end_time)
            VALUES (?,?,?,?,?,?,?,?)
        """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, a.getProductId());
            ps.setInt(2, a.getSellerId());
            ps.setDouble(3, a.getStartingPrice());
            ps.setDouble(4, a.getStartingPrice()); // current_price khởi tạo = starting_price
            ps.setDouble(5, a.getMinBidIncrement());
            ps.setDouble(6, a.getBuyNowPrice());
            ps.setString(7, a.getStartTime().toString());
            ps.setString(8, a.getEndTime().toString());
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            return keys.next() ? keys.getInt(1) : -1;
        }
    }

    /**
     * Tạo mới phiên đấu giá từ các tham số rời (dùng cho Server Handler).
     * @return ID tự sinh, hoặc -1 nếu thất bại.
     */
    public int createAuction(Connection conn, int productId, int sellerId,
                               double startingPrice, double minIncrement, double buyNowPrice,
                               String startTime, String endTime) throws SQLException {
        String sql = """
            INSERT INTO auctions (product_id, seller_id, starting_price, current_price,
                min_increment, buy_now_price, start_time, end_time)
            VALUES (?,?,?,?,?,?,?,?)
        """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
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
            return keys.next() ? keys.getInt(1) : -1;
        }
    }

    /**
     * Cập nhật giá hiện tại và tăng bid_count thêm 1.
     */
    public boolean updateAuctionPrice(Connection conn, int auctionId, double price) throws SQLException {
        String sql = "UPDATE auctions SET current_price=?, bid_count = bid_count + 1 WHERE id=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDouble(1, price);
            ps.setInt(2, auctionId);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Cập nhật thời gian kết thúc phiên đấu giá (phục vụ Anti-Sniping).
     */
    public boolean updateAuctionEndTime(Connection conn, int auctionId, String endTimeStr) throws SQLException {
        String sql = "UPDATE auctions SET end_time=? WHERE id=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, endTimeStr);
            ps.setInt(2, auctionId);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Đóng phiên đấu giá: cập nhật status và winner_id.
     * @param status "FINISHED" nếu có người thắng, "CANCELLED" nếu không có bid nào.
     * @param winnerId ID người thắng, hoặc null nếu không có.
     */
    public boolean closeAuction(Connection conn, int auctionId, String status, Integer winnerId) throws SQLException {
        String sql = winnerId != null
                ? "UPDATE auctions SET status=?, winner_id=? WHERE id=?"
                : "UPDATE auctions SET status=? WHERE id=?";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            if (winnerId != null) {
                ps.setInt(2, winnerId);
                ps.setInt(3, auctionId);
            } else {
                ps.setInt(2, auctionId);
            }
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Lấy tổng số phiên đấu giá trong hệ thống.
     */
    public int getAuctionCount(Connection conn) throws SQLException {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM auctions")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    /**
     * Lấy tổng doanh thu từ các đơn hàng đã giao.
     */
    public double getTotalRevenue(Connection conn) throws SQLException {
        String sql = "SELECT COALESCE(SUM(final_price),0) FROM orders WHERE status='DELIVERED'";
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getDouble(1) : 0.0;
        }
    }

    /**
     * Lấy các phiên đấu giá đã hết hạn nhưng vẫn đang ở trạng thái ACTIVE.
     */
    public List<Auction> getExpiredAuctions(Connection conn) throws SQLException {
        String sql = """
            SELECT a.*, p.name AS product_name, p.category AS category,
                   u.name AS seller_name, 0 AS bid_count
            FROM auctions a
            JOIN products p ON a.product_id = p.id
            JOIN users    u ON a.seller_id  = u.id
            WHERE a.status = 'ACTIVE' AND a.end_time <= datetime('now','localtime')
        """;
        return queryList(conn, sql, ps -> {});
    }

    /**
     * Tạo đơn hàng mới sau khi đấu giá kết thúc thành công.
     */
    public boolean createOrder(Connection conn, int auctionId, int buyerId, int sellerId, double finalPrice, String status) throws SQLException {
        String sql = "INSERT INTO orders (auction_id, buyer_id, seller_id, final_price, status) VALUES (?,?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, auctionId);
            ps.setInt(2, buyerId);
            ps.setInt(3, sellerId);
            ps.setDouble(4, finalPrice);
            ps.setString(5, status);
            return ps.executeUpdate() > 0;
        }
    }

    // ── Internal helper ───────────────────────────────────────────────────────

    @FunctionalInterface
    private interface StatementSetter {
        void set(PreparedStatement ps) throws SQLException;
    }

    private List<Auction> queryList(Connection conn, String sql, StatementSetter setter) throws SQLException {
        List<Auction> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            setter.set(ps);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(mapAuction(rs));
        }
        return list;
    }

    // ── Mapper: ResultSet → Auction object ───────────────────────────────────

    public Auction mapAuction(ResultSet rs) throws SQLException {
        Auction a = new Auction();
        a.setId(rs.getInt("id"));
        a.setProductId(rs.getInt("product_id"));
        a.setProductName(rs.getString("product_name"));
        a.setCategory(rs.getString("category"));
        a.setSellerId(rs.getInt("seller_id"));
        a.setSellerName(rs.getString("seller_name"));
        a.setStartingPrice(rs.getDouble("starting_price"));
        a.setCurrentPrice(rs.getDouble("current_price"));
        a.setMinBidIncrement(rs.getDouble("min_increment"));
        a.setBuyNowPrice(rs.getDouble("buy_now_price"));
        a.setStatus(rs.getString("status"));
        try { a.setBidCount(rs.getInt("bid_count")); } catch (Exception ignored) {}

        int winnerId = rs.getInt("winner_id");
        a.setWinnerId(rs.wasNull() ? null : winnerId);

        try {
            a.setCreatedAt(rs.getString("created_at"));
        } catch (Exception ignored) {}

        String startStr = rs.getString("start_time");
        String endStr   = rs.getString("end_time");
        if (startStr != null) a.setStartTime(LocalDateTime.parse(startStr.replace(" ", "T")));
        if (endStr   != null) a.setEndTime(LocalDateTime.parse(endStr.replace(" ", "T")));
        return a;
    }
}
