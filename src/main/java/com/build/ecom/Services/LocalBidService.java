package com.build.ecom.Services;

import com.build.ecom.Controllers.Client.ClientController;
import com.build.ecom.Models.Bidder.Bid;
import com.build.ecom.Services.Interfaces.IBidService;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class LocalBidService implements IBidService {

    @Override
    public boolean placeBid(int auctionId, int bidderId, double amount) throws SQLException {
        Connection conn = DatabaseService.getConnection();

        PreparedStatement ps = conn.prepareStatement(
                "SELECT current_price, min_increment, end_time, status FROM auctions WHERE id=?");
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

        // Kiểm tra người bán không được bid sản phẩm của chính mình
        try (PreparedStatement checkSeller = conn.prepareStatement(
                "SELECT seller_id FROM auctions WHERE id=?")) {
            checkSeller.setInt(1, auctionId);
            ResultSet sellerRs = checkSeller.executeQuery();
            if (sellerRs.next() && sellerRs.getInt("seller_id") == bidderId) {
                throw new SQLException("Người bán không được đặt giá cho sản phẩm của chính mình");
            }
        }

        if (amount < currentPrice + Math.max(minIncrement, 1)) return false;

        // Kiểm tra ví tiền
        double walletBalance = getWalletBalance(conn, bidderId);
        if (walletBalance < amount) {
            throw new SQLException("Không đủ số dư. Cần " + String.format("%,.0f", amount) + "đ nhưng ví chỉ có " + String.format("%,.0f", walletBalance) + "đ");
        }

        // Hoàn tiền cho bidder đang winning (nếu có)
        try (PreparedStatement getWinner = conn.prepareStatement(
                "SELECT DISTINCT bidder_id FROM bids WHERE auction_id=? AND is_winning=1 AND bidder_id!=?")) {
            getWinner.setInt(1, auctionId);
            getWinner.setInt(2, bidderId);
            ResultSet winnerRs = getWinner.executeQuery();
            if (winnerRs.next()) {
                int prevWinnerId = winnerRs.getInt("bidder_id");
                refundToWallet(conn, prevWinnerId, currentPrice,
                        "Hoàn tiền do bị outbid trong phiên #" + auctionId);
            }
        }

        // Trừ tiền từ ví bidder hiện tại
        deductFromWallet(conn, bidderId, amount, "Đặt giá " + amount + "đ cho phiên #" + auctionId);

        // Anti-sniping
        boolean extended = false;
        LocalDateTime newEndTime = endTime;
        java.time.Duration duration = java.time.Duration.between(now, endTime);
        if (duration.toSeconds() < 120) {
            newEndTime = endTime.plusMinutes(3);
            extended = true;
            String newEndTimeStr = newEndTime.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            try (PreparedStatement updateEndTime = conn.prepareStatement(
                    "UPDATE auctions SET end_time = ? WHERE id = ?")) {
                updateEndTime.setString(1, newEndTimeStr);
                updateEndTime.setInt(2, auctionId);
                updateEndTime.executeUpdate();
            }
        }

        // Insert bid
        PreparedStatement insertBid = conn.prepareStatement(
                "INSERT INTO bids (auction_id, bidder_id, amount) VALUES (?,?,?)");
        insertBid.setInt(1, auctionId);
        insertBid.setInt(2, bidderId);
        insertBid.setDouble(3, amount);
        insertBid.executeUpdate();

        // Update is_winning
        try (PreparedStatement updatePrev = conn.prepareStatement(
                "UPDATE bids SET is_winning = 0 WHERE auction_id = ? AND is_winning = 1")) {
            updatePrev.setInt(1, auctionId);
            updatePrev.executeUpdate();
        }
        try (PreparedStatement updateNew = conn.prepareStatement(
                "UPDATE bids SET is_winning = 1 WHERE auction_id = ? AND bidder_id = ? AND amount = ?")) {
            updateNew.setInt(1, auctionId);
            updateNew.setInt(2, bidderId);
            updateNew.setDouble(3, amount);
            updateNew.executeUpdate();
        }

        // Update auction current price
        PreparedStatement updateAuction = conn.prepareStatement(
                "UPDATE auctions SET current_price=?, bid_count = bid_count + 1 WHERE id=?");
        updateAuction.setDouble(1, amount);
        updateAuction.setInt(2, auctionId);
        updateAuction.executeUpdate();

        // Auto-bids
        processAutoBids(conn, auctionId, amount, bidderId);

        // Buy Now
        double buyNowPrice = 0;
        try (PreparedStatement getBuyNow = conn.prepareStatement(
                "SELECT buy_now_price FROM auctions WHERE id=?")) {
            getBuyNow.setInt(1, auctionId);
            ResultSet buyNowRs = getBuyNow.executeQuery();
            if (buyNowRs.next()) {
                buyNowPrice = buyNowRs.getDouble("buy_now_price");
            }
        }

        if (buyNowPrice > 0 && amount >= buyNowPrice) {
            int sellerId = 0;
            try (PreparedStatement getSeller = conn.prepareStatement(
                    "SELECT seller_id FROM auctions WHERE id=?")) {
                getSeller.setInt(1, auctionId);
                ResultSet sellerRs = getSeller.executeQuery();
                if (sellerRs.next()) sellerId = sellerRs.getInt("seller_id");
            }

            try (PreparedStatement soldUpdate = conn.prepareStatement(
                    "UPDATE auctions SET status='SOLD', winner_id=? WHERE id=?")) {
                soldUpdate.setInt(1, bidderId);
                soldUpdate.setInt(2, auctionId);
                soldUpdate.executeUpdate();
            }

            try (PreparedStatement createOrder = conn.prepareStatement(
                    "INSERT INTO orders (auction_id, buyer_id, seller_id, final_price, status) VALUES (?,?,?,?,?)")) {
                createOrder.setInt(1, auctionId);
                createOrder.setInt(2, bidderId);
                createOrder.setInt(3, sellerId);
                createOrder.setDouble(4, amount);
                createOrder.setString(5, "PENDING");
                createOrder.executeUpdate();
            }
        }

        // Refresh topbar wallet
        try { ClientController.refreshWalletBalance(); } catch (Exception ignored) {}

        return true;
    }

    @Override
    public List<Bid> getBidsByBidder(int bidderId) throws SQLException {
        List<Bid> list = new ArrayList<>();
        String sql = """
            SELECT b.*, p.name as product_name, a.status as auction_status, a.end_time as auction_end_time, a.current_price as auction_current_price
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
                bid.setWinning(rs.getInt("is_winning") == 1);
                bid.setAuctionStatus(rs.getString("auction_status"));
                String endTimeStr = rs.getString("auction_end_time");
                if (endTimeStr != null) {
                    bid.setAuctionEndTime(LocalDateTime.parse(endTimeStr.replace(" ", "T")));
                }
                bid.setAuctionCurrentPrice(rs.getDouble("auction_current_price"));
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
        Connection conn = DatabaseService.getConnection();

        try (PreparedStatement check = conn.prepareStatement(
                "SELECT status, current_price, min_increment FROM auctions WHERE id=?")) {
            check.setInt(1, auctionId);
            ResultSet rs = check.executeQuery();
            if (!rs.next()) throw new SQLException("Auction not found");

            String status = rs.getString("status");
            double currentPrice = rs.getDouble("current_price");
            double minIncrement = rs.getDouble("min_increment");

            if (!"ACTIVE".equals(status)) throw new SQLException("Auction is not active");

            // Kiểm tra người bán không được đặt auto-bid cho sản phẩm của chính mình
            try (PreparedStatement checkSeller = conn.prepareStatement(
                    "SELECT seller_id FROM auctions WHERE id=?")) {
                checkSeller.setInt(1, auctionId);
                ResultSet sellerRs = checkSeller.executeQuery();
                if (sellerRs.next() && sellerRs.getInt("seller_id") == bidderId) {
                    throw new SQLException("Người bán không được đặt giá cho sản phẩm của chính mình");
                }
            }

            if (maxBid <= currentPrice) throw new SQLException("Max bid must be higher than current price");
            if (increment < minIncrement) throw new SQLException("Increment must be >= min_increment");
        }

        try (PreparedStatement del = conn.prepareStatement(
                "DELETE FROM auto_bids WHERE auction_id=? AND bidder_id=?")) {
            del.setInt(1, auctionId);
            del.setInt(2, bidderId);
            del.executeUpdate();
        }

        try (PreparedStatement ins = conn.prepareStatement(
                "INSERT INTO auto_bids (auction_id, bidder_id, max_bid, increment) VALUES (?,?,?,?)")) {
            ins.setInt(1, auctionId);
            ins.setInt(2, bidderId);
            ins.setDouble(3, maxBid);
            ins.setDouble(4, increment > 0 ? increment : 1000);
            ins.executeUpdate();
        }

        return true;
    }

    // ── Wallet helpers ──
    private double getWalletBalance(Connection conn, int userId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT balance FROM wallets WHERE user_id=?")) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getDouble("balance");
        }
        try (PreparedStatement ins = conn.prepareStatement("INSERT INTO wallets (user_id, balance) VALUES (?, 0)")) {
            ins.setInt(1, userId);
            ins.executeUpdate();
        }
        return 0;
    }

    private void deductFromWallet(Connection conn, int userId, double amount, String desc) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("UPDATE wallets SET balance = balance - ? WHERE user_id=?")) {
            ps.setDouble(1, amount);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
        try (PreparedStatement log = conn.prepareStatement(
                "INSERT INTO wallet_transactions (user_id, type, amount, description) VALUES (?,?,?,?)")) {
            log.setInt(1, userId);
            log.setString(2, "BID_DEDUCT");
            log.setDouble(3, amount);
            log.setString(4, desc);
            log.executeUpdate();
        }
    }

    private void refundToWallet(Connection conn, int userId, double amount, String desc) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("UPDATE wallets SET balance = balance + ? WHERE user_id=?")) {
            ps.setDouble(1, amount);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
        try (PreparedStatement log = conn.prepareStatement(
                "INSERT INTO wallet_transactions (user_id, type, amount, description) VALUES (?,?,?,?)")) {
            log.setInt(1, userId);
            log.setString(2, "REFUND");
            log.setDouble(3, amount);
            log.setString(4, desc);
            log.executeUpdate();
        }
    }

    // ── Auto-bid ──
    private void processAutoBids(Connection conn, int auctionId, double lastPrice, int lastBidderId) throws SQLException {
        while (true) {
            int autoBidderId = -1;
            double maxBid = 0;
            double increment = 0;

            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT bidder_id, max_bid, increment FROM auto_bids " +
                    "WHERE auction_id=? AND bidder_id!=? AND max_bid > ? " +
                    "ORDER BY max_bid DESC, registered_at ASC")) {
                ps.setInt(1, auctionId);
                ps.setInt(2, lastBidderId);
                ps.setDouble(3, lastPrice);

                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) break;
                    autoBidderId = rs.getInt("bidder_id");
                    maxBid = rs.getDouble("max_bid");
                    increment = rs.getDouble("increment");
                }
            }

            double autoBidAmount = Math.min(lastPrice + increment, maxBid);
            if (autoBidAmount <= lastPrice) break;

            String bidderName = "AutoBidder";
            try (PreparedStatement getName = conn.prepareStatement("SELECT name FROM users WHERE id=?")) {
                getName.setInt(1, autoBidderId);
                try (ResultSet nameRs = getName.executeQuery()) {
                    if (nameRs.next()) bidderName = nameRs.getString("name");
                }
            }

            try (PreparedStatement insertBid = conn.prepareStatement(
                    "INSERT INTO bids (auction_id, bidder_id, amount) VALUES (?,?,?)")) {
                insertBid.setInt(1, auctionId);
                insertBid.setInt(2, autoBidderId);
                insertBid.setDouble(3, autoBidAmount);
                insertBid.executeUpdate();
            }

            try (PreparedStatement updateAuction = conn.prepareStatement(
                    "UPDATE auctions SET current_price=? WHERE id=?")) {
                updateAuction.setDouble(1, autoBidAmount);
                updateAuction.setInt(2, auctionId);
                updateAuction.executeUpdate();
            }

            if (autoBidAmount >= maxBid) {
                try (PreparedStatement deleteAuto = conn.prepareStatement(
                        "DELETE FROM auto_bids WHERE auction_id=? AND bidder_id=?")) {
                    deleteAuto.setInt(1, auctionId);
                    deleteAuto.setInt(2, autoBidderId);
                    deleteAuto.executeUpdate();
                }
            }

            System.out.println("[Local Auto-Bid] Auction #" + auctionId + ": " + bidderName
                    + " auto-bid " + autoBidAmount + " (max=" + maxBid + ")");

            lastPrice = autoBidAmount;
            lastBidderId = autoBidderId;

            try { Thread.sleep(1000); } catch (InterruptedException e) { Thread.currentThread().interrupt(); break; }
        }
    }
}