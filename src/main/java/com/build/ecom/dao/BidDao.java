package com.build.ecom.dao;

import com.build.ecom.Models.Bidder.Bid;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO cho bảng bids và auto_bids.
 * Chứa toàn bộ câu lệnh SQL thao tác với bảng bids và auto_bids.
 * Nhận Connection từ bên ngoài để hỗ trợ quản lý transaction linh hoạt.
 */
public class BidDao {

    /**
     * Chèn một lượt đặt giá mới vào bảng bids.
     */
    public boolean insertBid(Connection conn, int auctionId, int bidderId,
                              String bidderName, double amount) throws SQLException {
        String sql = "INSERT INTO bids (auction_id, bidder_id, bidder_name, amount) VALUES (?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, auctionId);
            ps.setInt(2, bidderId);
            ps.setString(3, bidderName);
            ps.setDouble(4, amount);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Đặt is_winning = 0 cho tất cả các bid hiện đang thắng trong phòng đấu giá.
     * Gọi trước khi cập nhật bid thắng mới.
     */
    public boolean resetWinningBids(Connection conn, int auctionId) throws SQLException {
        String sql = "UPDATE bids SET is_winning = 0 WHERE auction_id = ? AND is_winning = 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, auctionId);
            ps.executeUpdate();
            return true;
        }
    }

    /**
     * Đặt is_winning = 1 cho bid có giá khớp của một bidder trong phòng đấu giá.
     */
    public boolean setWinningBid(Connection conn, int auctionId, int bidderId, double amount) throws SQLException {
        String sql = "UPDATE bids SET is_winning = 1 WHERE auction_id = ? AND bidder_id = ? AND amount = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, auctionId);
            ps.setInt(2, bidderId);
            ps.setDouble(3, amount);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Lấy lịch sử đặt giá của một bidder, sắp xếp mới nhất trước.
     */
    public List<Bid> getBidsByBidder(Connection conn, int bidderId) throws SQLException {
        List<Bid> list = new ArrayList<>();
        String sql = """
            SELECT b.*, p.name as product_name
            FROM bids b
            JOIN auctions a ON b.auction_id = a.id
            JOIN products p ON a.product_id = p.id
            WHERE b.bidder_id = ?
            ORDER BY b.bid_time DESC
        """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bidderId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                Bid bid = new Bid();
                bid.setId(rs.getInt("id"));
                bid.setAuctionId(rs.getInt("auction_id"));
                bid.setProductName(rs.getString("product_name"));
                bid.setBidderId(rs.getInt("bidder_id"));
                try { bid.setBidderName(rs.getString("bidder_name")); } catch (Exception ignored) {}
                bid.setAmount(rs.getDouble("amount"));
                try { bid.setWinning(rs.getInt("is_winning") == 1); } catch (Exception ignored) {}
                String bidTimeStr = rs.getString("bid_time");
                if (bidTimeStr != null) {
                    bid.setBidTime(LocalDateTime.parse(bidTimeStr.replace(" ", "T")));
                }
                list.add(bid);
            }
        }
        return list;
    }

    /**
     * Lấy danh sách tất cả bid của một phòng đấu giá, sắp xếp theo giá giảm dần.
     */
    public List<Bid> getBidsForAuction(Connection conn, int auctionId) throws SQLException {
        List<Bid> list = new ArrayList<>();
        String sql = """
            SELECT b.*, u.name as bidder_name_join
            FROM bids b
            JOIN users u ON b.bidder_id = u.id
            WHERE b.auction_id = ?
            ORDER BY b.amount DESC
        """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, auctionId);
            ResultSet rs = ps.executeQuery();
            boolean first = true;
            while (rs.next()) {
                Bid bid = new Bid();
                bid.setId(rs.getInt("id"));
                bid.setAuctionId(auctionId);
                bid.setBidderId(rs.getInt("bidder_id"));
                // Ưu tiên bidder_name trong bảng bids, fallback sang JOIN users
                String storedName = "";
                try { storedName = rs.getString("bidder_name"); } catch (Exception ignored) {}
                if (storedName == null || storedName.isBlank()) {
                    storedName = rs.getString("bidder_name_join");
                }
                bid.setBidderName(storedName);
                bid.setAmount(rs.getDouble("amount"));
                bid.setWinning(first);
                first = false;
                String bidTimeStr = rs.getString("bid_time");
                if (bidTimeStr != null) {
                    bid.setBidTime(LocalDateTime.parse(bidTimeStr.replace(" ", "T")));
                }
                list.add(bid);
            }
        }
        return list;
    }

    /**
     * Lấy tên người dùng theo ID (dùng để lấy tên cho auto-bid).
     * @return tên user, hoặc "AutoBidder" nếu không tìm thấy.
     */
    public String getUserNameById(Connection conn, int userId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT name FROM users WHERE id=?")) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            return rs.next() ? rs.getString("name") : "AutoBidder";
        }
    }

    /**
     * Lấy người thắng cuộc (bid cao nhất) của một phòng đấu giá.
     * @return mảng [bidderId, bidderName], hoặc null nếu không có bid.
     */
    public Object[] getTopBidder(Connection conn, int auctionId) throws SQLException {
        String sql = "SELECT bidder_id, bidder_name FROM bids WHERE auction_id=? ORDER BY amount DESC LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, auctionId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return new Object[]{ rs.getInt("bidder_id"), rs.getString("bidder_name") };
            }
        }
        return null;
    }

    // ── AutoBid Helper Methods ───────────────────────────────────────────────

    public static class AutoBidRecord {
        public int bidderId;
        public double maxBid;
        public double increment;

        public AutoBidRecord(int bidderId, double maxBid, double increment) {
            this.bidderId = bidderId;
            this.maxBid = maxBid;
            this.increment = increment;
        }
    }

    public List<AutoBidRecord> getActiveAutoBids(Connection conn, int auctionId, int currentBidderId, double currentPrice) throws SQLException {
        List<AutoBidRecord> list = new ArrayList<>();
        String sql = "SELECT bidder_id, max_bid, increment FROM auto_bids " +
                     "WHERE auction_id=? AND bidder_id!=? AND max_bid > ? " +
                     "ORDER BY max_bid DESC, registered_at ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, auctionId);
            ps.setInt(2, currentBidderId);
            ps.setDouble(3, currentPrice);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new AutoBidRecord(
                        rs.getInt("bidder_id"),
                        rs.getDouble("max_bid"),
                        rs.getDouble("increment")
                    ));
                }
            }
        }
        return list;
    }

    public boolean deleteAutoBid(Connection conn, int auctionId, int bidderId) throws SQLException {
        String sql = "DELETE FROM auto_bids WHERE auction_id=? AND bidder_id=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, auctionId);
            ps.setInt(2, bidderId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean registerAutoBid(Connection conn, int auctionId, int bidderId, double maxBid, double increment) throws SQLException {
        String sql = "INSERT INTO auto_bids (auction_id, bidder_id, max_bid, increment) VALUES (?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, auctionId);
            ps.setInt(2, bidderId);
            ps.setDouble(3, maxBid);
            ps.setDouble(4, increment);
            return ps.executeUpdate() > 0;
        }
    }
}
