package com.build.ecom.Services;

import com.build.ecom.Models.Bidder.Bid;
import com.build.ecom.Services.Interfaces.IBidService;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class LocalBidService implements IBidService {

    /**
     * Place a bid on an auction.
     * Returns true if successful, false if bid is too low or auction has ended.
     */
    @Override
    public boolean placeBid(int auctionId, int bidderId, double amount) throws SQLException {
        Connection conn = DatabaseService.getConnection();

        // Get current price & status
        PreparedStatement ps = conn.prepareStatement(
                "SELECT current_price, min_increment, end_time, status FROM auctions WHERE id=?"
        );
        ps.setInt(1, auctionId);
        ResultSet rs = ps.executeQuery();
        if (!rs.next()) return false;

        double currentPrice = rs.getDouble("current_price");
        double minIncrement = rs.getDouble("min_increment");
        String status = rs.getString("status");
        String endTimeStr = rs.getString("end_time");
        LocalDateTime endTime = LocalDateTime.parse(endTimeStr.replace(" ", "T"));

        LocalDateTime now = LocalDateTime.now();
        if (!"ACTIVE".equals(status) || now.isAfter(endTime)) return false;
        if (amount < currentPrice + Math.max(minIncrement, 1)) return false;

        // Logic Anti-sniping: nếu thời gian còn lại < 2 phút (120 giây)
        boolean extended = false;
        LocalDateTime newEndTime = endTime;
        java.time.Duration duration = java.time.Duration.between(now, endTime);
        if (duration.toSeconds() < 120) {
            newEndTime = endTime.plusMinutes(3);
            extended = true;
            // Cập nhật end_time mới vào cơ sở dữ liệu
            String newEndTimeStr = newEndTime.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            try (PreparedStatement updateEndTime = conn.prepareStatement(
                    "UPDATE auctions SET end_time = ? WHERE id = ?"
            )) {
                updateEndTime.setString(1, newEndTimeStr);
                updateEndTime.setInt(2, auctionId);
                updateEndTime.executeUpdate();
            }
            System.out.println("[Local Anti-Sniping] Gia hạn thêm 3 phút cho auction ID: " + auctionId);
        }

        // Insert bid
        PreparedStatement insertBid = conn.prepareStatement(
                "INSERT INTO bids (auction_id, bidder_id, amount) VALUES (?,?,?)"
        );
        insertBid.setInt(1, auctionId);
        insertBid.setInt(2, bidderId);
        insertBid.setDouble(3, amount);
        insertBid.executeUpdate();

        // Update auction current price
        PreparedStatement updateAuction = conn.prepareStatement(
                "UPDATE auctions SET current_price=? WHERE id=?"
        );
        updateAuction.setDouble(1, amount);
        updateAuction.setInt(2, auctionId);
        updateAuction.executeUpdate();

        return true;
    }

    @Override
    public List<Bid> getBidsByBidder(int bidderId) throws SQLException {
        List<Bid> list = new ArrayList<>();
        String sql = """
            SELECT b.*, p.name as product_name
            FROM bids b
            JOIN auctions a ON b.auction_id = a.id
            JOIN products p ON a.product_id = p.id
            WHERE b.bidder_id=?
            ORDER BY b.bid_time DESC
        """;
        try (Connection conn = DatabaseService.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bidderId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                Bid bid = new Bid();
                bid.setId(rs.getInt("id"));
                bid.setAuctionId(rs.getInt("auction_id"));
                bid.setProductName(rs.getString("product_name"));
                bid.setBidderId(rs.getInt("bidder_id"));
                bid.setAmount(rs.getDouble("amount"));
                String bidTimeStr = rs.getString("bid_time");
                if (bidTimeStr != null) {
                    bid.setBidTime(LocalDateTime.parse(bidTimeStr.replace(" ", "T")));
                }
                list.add(bid);
            }
        }
        return list;
    }

    @Override
    public List<Bid> getBidsForAuction(int auctionId) throws SQLException {
        List<Bid> list = new ArrayList<>();
        String sql = """
            SELECT b.*, u.name as bidder_name
            FROM bids b
            JOIN users u ON b.bidder_id = u.id
            WHERE b.auction_id=?
            ORDER BY b.amount DESC
        """;
        try (Connection conn = DatabaseService.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, auctionId);
            ResultSet rs = ps.executeQuery();
            boolean first = true;
            while (rs.next()) {
                Bid bid = new Bid();
                bid.setId(rs.getInt("id"));
                bid.setAuctionId(auctionId);
                bid.setBidderId(rs.getInt("bidder_id"));
                bid.setBidderName(rs.getString("bidder_name"));
                bid.setAmount(rs.getDouble("amount"));
                bid.setWinning(first);
                first = false;
                list.add(bid);
            }
        }
        return list;
    }

    @Override
    public boolean registerAutoBid(int auctionId, int bidderId, double maxBid, double increment) throws SQLException {
        throw new SQLException("Auto-bidding is only supported in Socket (Online) mode");
    }
}
