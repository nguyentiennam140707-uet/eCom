package com.build.ecom.server.handler;

import com.build.ecom.common.constant.ServerConstants;
import com.build.ecom.common.dto.Request;
import com.build.ecom.common.dto.Response;
import com.build.ecom.server.database.DatabaseManager;
import com.build.ecom.server.network.ClientConnectionManager;

import java.sql.*;
import java.util.*;

/**
 * Xử lý Auto-Bidding: bidder đặt maxBid và increment,
 * hệ thống tự động bid khi có bidder khác bid cao hơn.
 */
public class AutoBidHandler {

    /**
     * REGISTER_AUTO_BID: đăng ký auto-bid cho auction.
     */
    public Response registerAutoBid(Request request) {
        Map<String, Object> data = request.getData();
        int auctionId = ((Number) data.get("auctionId")).intValue();
        int bidderId = ((Number) data.get("bidderId")).intValue();
        double maxBid = ((Number) data.get("maxBid")).doubleValue();
        double increment = data.get("increment") != null
                ? ((Number) data.get("increment")).doubleValue() : 1000;

        try (Connection conn = DatabaseManager.getConnection()) {
            // Kiểm tra auction tồn tại và active
            PreparedStatement checkAuction = conn.prepareStatement(
                    "SELECT status, current_price, min_increment FROM auctions WHERE id=?");
            checkAuction.setInt(1, auctionId);
            ResultSet rs = checkAuction.executeQuery();
            if (!rs.next()) {
                return Response.error("Auction not found");
            }
            String status = rs.getString("status");
            double currentPrice = rs.getDouble("current_price");
            double minIncrement = rs.getDouble("min_increment");

            if (!"ACTIVE".equals(status) && !"RUNNING".equals(status)) {
                return Response.error("Auction is not active");
            }
            if (maxBid <= currentPrice) {
                return Response.error("Max bid must be higher than current price (" + currentPrice + ")");
            }
            if (increment < minIncrement) {
                return Response.error("Bước nhảy tự động (" + increment + ") không được nhỏ hơn bước nhảy tối thiểu của phòng đấu giá (" + minIncrement + ")");
            }

            // Upsert auto-bid: xóa cũ nếu có, insert mới
            PreparedStatement deleteOld = conn.prepareStatement(
                    "DELETE FROM auto_bids WHERE auction_id=? AND bidder_id=?");
            deleteOld.setInt(1, auctionId);
            deleteOld.setInt(2, bidderId);
            deleteOld.executeUpdate();

            PreparedStatement insertAuto = conn.prepareStatement(
                    "INSERT INTO auto_bids (auction_id, bidder_id, max_bid, increment) VALUES (?,?,?,?)");
            insertAuto.setInt(1, auctionId);
            insertAuto.setInt(2, bidderId);
            insertAuto.setDouble(3, maxBid);
            insertAuto.setDouble(4, increment > 0 ? increment : Math.max(minIncrement, 1));
            insertAuto.executeUpdate();

            return Response.ok("Auto-bid registered: max=" + maxBid + ", increment=" + increment,
                    Map.of("auctionId", auctionId, "maxBid", maxBid, "increment", increment));

        } catch (SQLException e) {
            return Response.error("Database error: " + e.getMessage());
        }
    }

    /**
     * Xử lý auto-bids khi có bid mới.
     * Được gọi từ BidHandler.placeBid() sau khi bid thành công.
     */
    public void processAutoBids(Connection conn, int auctionId, double currentPrice, int currentBidderId) throws SQLException {
        // Lấy tất cả auto-bids cho auction này, trừ bidder vừa bid
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT bidder_id, max_bid, increment FROM auto_bids " +
                "WHERE auction_id=? AND bidder_id!=? AND max_bid > ? " +
                "ORDER BY max_bid DESC, registered_at ASC")) {
            ps.setInt(1, auctionId);
            ps.setInt(2, currentBidderId);
            ps.setDouble(3, currentPrice);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return; // Không có auto-bid nào đủ

                int autoBidderId = rs.getInt("bidder_id");
                double maxBid = rs.getDouble("max_bid");
                double increment = rs.getDouble("increment");

                // Tính giá auto-bid: currentPrice + increment, không vượt maxBid
                double autoBidAmount = Math.min(currentPrice + increment, maxBid);

                if (autoBidAmount <= currentPrice) return; // Không đủ

                // Lấy tên bidder
                String bidderName = "AutoBidder";
                try (PreparedStatement getName = conn.prepareStatement("SELECT name FROM users WHERE id=?")) {
                    getName.setInt(1, autoBidderId);
                    try (ResultSet nameRs = getName.executeQuery()) {
                        if (nameRs.next()) bidderName = nameRs.getString("name");
                    }
                }

                // Insert auto-bid
                try (PreparedStatement insertBid = conn.prepareStatement(
                        "INSERT INTO bids (auction_id, bidder_id, bidder_name, amount) VALUES (?,?,?,?)")) {
                    insertBid.setInt(1, auctionId);
                    insertBid.setInt(2, autoBidderId);
                    insertBid.setString(3, bidderName + " [Auto]");
                    insertBid.setDouble(4, autoBidAmount);
                    insertBid.executeUpdate();
                }

                // Cập nhật winning
                try (PreparedStatement updatePrev = conn.prepareStatement(
                        "UPDATE bids SET is_winning = 0 WHERE auction_id = ? AND is_winning = 1")) {
                    updatePrev.setInt(1, auctionId);
                    updatePrev.executeUpdate();
                }

                try (PreparedStatement updateNew = conn.prepareStatement(
                        "UPDATE bids SET is_winning = 1 WHERE auction_id = ? AND bidder_id = ? AND amount = ?")) {
                    updateNew.setInt(1, auctionId);
                    updateNew.setInt(2, autoBidderId);
                    updateNew.setDouble(3, autoBidAmount);
                    updateNew.executeUpdate();
                }

                // Cập nhật auction
                try (PreparedStatement updateAuction = conn.prepareStatement(
                        "UPDATE auctions SET current_price=?, bid_count = bid_count + 1 WHERE id=?")) {
                    updateAuction.setDouble(1, autoBidAmount);
                    updateAuction.setInt(2, auctionId);
                    updateAuction.executeUpdate();
                }

                // Xóa auto-bid nếu đã đạt max
                if (autoBidAmount >= maxBid) {
                    try (PreparedStatement deleteAuto = conn.prepareStatement(
                            "DELETE FROM auto_bids WHERE auction_id=? AND bidder_id=?")) {
                        deleteAuto.setInt(1, auctionId);
                        deleteAuto.setInt(2, autoBidderId);
                        deleteAuto.executeUpdate();
                    }
                }

                // Broadcast auto-bid
                Map<String, Object> bidData = new HashMap<>();
                bidData.put("auctionId", auctionId);
                bidData.put("bidderId", autoBidderId);
                bidData.put("bidderName", bidderName + " [Auto]");
                bidData.put("amount", autoBidAmount);
                bidData.put("bidTime", java.time.LocalDateTime.now().toString());
                bidData.put("isAutoBid", true);

                Response broadcastResponse = new Response(true, "New bid placed", bidData);
                broadcastResponse.setAction(ServerConstants.BROADCAST_BID_UPDATE);
                ClientConnectionManager.getInstance().broadcastToAuctionViewers(auctionId, broadcastResponse);

                System.out.println("[AUTO-BID] Auction #" + auctionId + ": " + bidderName
                        + " auto-bid " + autoBidAmount + " (max=" + maxBid + ")");

                // Đệ quy: kiểm tra nếu có bidder khác auto-bid cao hơn
                processAutoBids(conn, auctionId, autoBidAmount, autoBidderId);
            }
        }
    }
}
