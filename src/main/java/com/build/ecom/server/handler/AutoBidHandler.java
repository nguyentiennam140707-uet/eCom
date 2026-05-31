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

            // Kiểm tra người bán không được đặt auto-bid cho sản phẩm của chính mình
            PreparedStatement checkSeller = conn.prepareStatement(
                    "SELECT seller_id FROM auctions WHERE id=?");
            checkSeller.setInt(1, auctionId);
            ResultSet sellerRs = checkSeller.executeQuery();
            if (sellerRs.next()) {
                int sellerId = sellerRs.getInt("seller_id");
                if (sellerId == bidderId) {
                    return Response.error("Người bán không được đặt giá cho sản phẩm của chính mình");
                }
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
     * Sử dụng vòng lặp while(true) thay vì đệ quy để tránh StackOverflowError.
     */
    public void processAutoBids(Connection conn, int auctionId, double initialPrice, int initialBidderId) throws SQLException {
        double lastPrice = initialPrice;
        int lastBidderId = initialBidderId;

        while (true) {
            // 1. Quét tìm auto-bid có max_bid > lastPrice và bidder_id != lastBidderId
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
                    // 2. Nếu không tìm thấy robot nào thỏa mãn -> break
                    if (!rs.next()) break;

                    autoBidderId = rs.getInt("bidder_id");
                    maxBid = rs.getDouble("max_bid");
                    increment = rs.getDouble("increment");
                }
            }

            // 3. Tính toán giá bid tiếp theo
            double autoBidAmount = Math.min(lastPrice + increment, maxBid);
            if (autoBidAmount <= lastPrice) break;

            // Lấy tên bidder
            String bidderName = "AutoBidder";
            try (PreparedStatement getName = conn.prepareStatement("SELECT name FROM users WHERE id=?")) {
                getName.setInt(1, autoBidderId);
                try (ResultSet nameRs = getName.executeQuery()) {
                    if (nameRs.next()) bidderName = nameRs.getString("name");
                }
            }

            // 4. Insert auto-bid vào bảng bids
            try (PreparedStatement insertBid = conn.prepareStatement(
                    "INSERT INTO bids (auction_id, bidder_id, bidder_name, amount) VALUES (?,?,?,?)")) {
                insertBid.setInt(1, auctionId);
                insertBid.setInt(2, autoBidderId);
                insertBid.setString(3, bidderName + " [Auto]");
                insertBid.setDouble(4, autoBidAmount);
                insertBid.executeUpdate();
            }

            // Cập nhật is_winning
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

            // 5. Cập nhật bảng auctions
            try (PreparedStatement updateAuction = conn.prepareStatement(
                    "UPDATE auctions SET current_price=?, bid_count = bid_count + 1 WHERE id=?")) {
                updateAuction.setDouble(1, autoBidAmount);
                updateAuction.setInt(2, auctionId);
                updateAuction.executeUpdate();
            }

            // 6. Xóa auto-bid nếu đã đạt max
            if (autoBidAmount >= maxBid) {
                try (PreparedStatement deleteAuto = conn.prepareStatement(
                        "DELETE FROM auto_bids WHERE auction_id=? AND bidder_id=?")) {
                    deleteAuto.setInt(1, auctionId);
                    deleteAuto.setInt(2, autoBidderId);
                    deleteAuto.executeUpdate();
                }
            }

            // 7. Broadcast cập nhật giá thời gian thực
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

            // 8. Cập nhật cho lượt lặp tiếp theo
            lastPrice = autoBidAmount;
            lastBidderId = autoBidderId;

            // Delay 1 giây giữa mỗi lần auto bid để client kịp hiển thị
            try { Thread.sleep(1000); } catch (InterruptedException e) { Thread.currentThread().interrupt(); break; }
        }
    }
}
