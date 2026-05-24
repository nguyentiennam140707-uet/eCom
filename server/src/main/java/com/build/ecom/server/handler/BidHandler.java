package com.build.ecom.server.handler;

import com.build.ecom.common.constant.ServerConstants;
import com.build.ecom.common.dto.Request;
import com.build.ecom.common.dto.Response;
import com.build.ecom.server.database.DatabaseManager;
import com.build.ecom.server.network.ClientSession;

import com.build.ecom.server.exception.AuctionClosedException;
import com.build.ecom.server.exception.AuctionNotFoundException;
import com.build.ecom.server.exception.InvalidBidException;
import com.build.ecom.server.observer.AuctionEventBroadcaster;
import com.build.ecom.server.observer.AuctionSubject;

import java.sql.*;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Xử lý các request liên quan đến Bid.
 * Áp dụng ReentrantLock per-auction để tránh race condition khi nhiều bidder cùng bid.
 * Broadcast realtime khi có bid mới.
 */
public class BidHandler {

    // Lock per auction để tránh lost update (concurrent bidding an toàn)
    private final Map<Integer, ReentrantLock> auctionLocks = new ConcurrentHashMap<>();

    // Observer Subject để dispatch events
    private final AuctionSubject auctionSubject = AuctionSubject.getInstance();
    // Auto-bid handler
    private final AutoBidHandler autoBidHandler = new AutoBidHandler();

    private ReentrantLock getLockForAuction(int auctionId) {
        return auctionLocks.computeIfAbsent(auctionId, k -> new ReentrantLock());
    }

    /**
     * PLACE_BID: đặt giá cho auction.
     * Thread-safe: sử dụng ReentrantLock per auction + DB transaction.
     * Sau khi bid thành công, broadcast BID_UPDATE cho tất cả client đang xem auction.
     */
    public Response placeBid(Request request, ClientSession session) {
        Map<String, Object> data = request.getData();
        int auctionId = ((Number) data.get("auctionId")).intValue();
        int bidderId = ((Number) data.get("bidderId")).intValue();
        double amount = ((Number) data.get("amount")).doubleValue();
        String bidderName = (String) data.getOrDefault("bidderName", session.getUserName());

        ReentrantLock lock = getLockForAuction(auctionId);
        lock.lock();
        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false); // Bắt đầu transaction

            try {
                // 1. Kiểm tra auction tồn tại và đang active
                PreparedStatement ps = conn.prepareStatement(
                        "SELECT current_price, min_increment, end_time, status FROM auctions WHERE id=?"
                );
                // Note: SQLite không hỗ trợ FOR UPDATE. ReentrantLock per-auction đã đảm bảo an toàn.
                ps.setInt(1, auctionId);
                ResultSet rs = ps.executeQuery();

                if (!rs.next()) {
                    conn.rollback();
                    throw new AuctionNotFoundException("Auction #" + auctionId + " not found");
                }

                double currentPrice = rs.getDouble("current_price");
                double minIncrement = rs.getDouble("min_increment");
                String status = rs.getString("status");
                String endTimeStr = rs.getString("end_time");

                // 2. Kiểm tra auction còn active (RUNNING hoặc ACTIVE)
                if (!"ACTIVE".equals(status) && !"RUNNING".equals(status)) {
                    conn.rollback();
                    throw new AuctionClosedException("Auction #" + auctionId + " is not active (status: " + status + ")");
                }

                LocalDateTime endTime = LocalDateTime.parse(endTimeStr.replace(" ", "T"));
                if (LocalDateTime.now().isAfter(endTime)) {
                    conn.rollback();
                    return Response.error("Auction has ended");
                }

                // 3. Kiểm tra giá hợp lệ
                double minBid = currentPrice + Math.max(minIncrement, 1);
                if (amount < minBid) {
                    conn.rollback();
                    throw new InvalidBidException("Bid amount " + amount + " is below minimum " + minBid);
                }

                // 4. Insert bid
                String bidderNameToUse = bidderName != null ? bidderName : "Bidder";
                PreparedStatement insertBid = conn.prepareStatement(
                        "INSERT INTO bids (auction_id, bidder_id, bidder_name, amount) VALUES (?,?,?,?)"
                );
                insertBid.setInt(1, auctionId);
                insertBid.setInt(2, bidderId);
                insertBid.setString(3, bidderNameToUse);
                insertBid.setDouble(4, amount);
                insertBid.executeUpdate();

                // 5. Cập nhật tất cả bid trước đó là không winning
                PreparedStatement updatePrevBids = conn.prepareStatement(
                        "UPDATE bids SET is_winning = 0 WHERE auction_id = ? AND is_winning = 1"
                );
                updatePrevBids.setInt(1, auctionId);
                updatePrevBids.executeUpdate();

                // 6. Đặt bid mới là winning
                PreparedStatement updateNewBid = conn.prepareStatement(
                        "UPDATE bids SET is_winning = 1 WHERE auction_id = ? AND bidder_id = ? AND amount = ?"
                );
                updateNewBid.setInt(1, auctionId);
                updateNewBid.setInt(2, bidderId);
                updateNewBid.setDouble(3, amount);
                updateNewBid.executeUpdate();

                // 7. Anti-sniping: kiểm tra nếu bid nằm trong ngưỡng cuối → gia hạn endTime
                String newEndTimeStr = endTimeStr;
                long secondsUntilEnd = ChronoUnit.SECONDS.between(LocalDateTime.now(), endTime);
                if (secondsUntilEnd <= ServerConstants.ANTI_SNIPING_THRESHOLD_SECONDS) {
                    LocalDateTime extendedEndTime = endTime.plusSeconds(ServerConstants.ANTI_SNIPING_EXTENSION_SECONDS);
                    String extendedEndTimeFormatted = extendedEndTime.toString().replace("T", " ");
                    PreparedStatement extendAuction = conn.prepareStatement(
                            "UPDATE auctions SET end_time=? WHERE id=?"
                    );
                    extendAuction.setString(1, extendedEndTimeFormatted);
                    extendAuction.setInt(2, auctionId);
                    extendAuction.executeUpdate();
                    newEndTimeStr = extendedEndTime.toString();
                    System.out.println("[ANTI-SNIPING] Auction #" + auctionId + " extended by "
                            + ServerConstants.ANTI_SNIPING_EXTENSION_SECONDS + "s → " + extendedEndTime);
                }

                // 8. Cập nhật auction: current_price, bid_count
                try (PreparedStatement updateAuction = conn.prepareStatement(
                        "UPDATE auctions SET current_price=?, bid_count = bid_count + 1 WHERE id=?"
                )) {
                    updateAuction.setDouble(1, amount);
                    updateAuction.setInt(2, auctionId);
                    updateAuction.executeUpdate();
                }

                // 9. Auto-Bidding: xử lý auto-bids từ bidder khác (TRƯỚC commit để dùng chung Connection)
                autoBidHandler.processAutoBids(conn, auctionId, amount, bidderId);

                conn.commit(); // Commit transaction

                // 10. Notify observers: BID_UPDATE (thông qua Observer Pattern)
                Map<String, Object> bidData = new HashMap<>();
                bidData.put("auctionId", auctionId);
                bidData.put("bidderId", bidderId);
                bidData.put("bidderName", bidderNameToUse);
                bidData.put("amount", amount);
                bidData.put("bidTime", LocalDateTime.now().toString());
                bidData.put("newEndTime", newEndTimeStr);

                auctionSubject.notifyObservers(ServerConstants.BROADCAST_BID_UPDATE, auctionId, bidData);

                // 11. Notify observers: ANTI_SNIPING (nếu có gia hạn)
                if (secondsUntilEnd <= ServerConstants.ANTI_SNIPING_THRESHOLD_SECONDS) {
                    Map<String, Object> snipingData = new HashMap<>();
                    snipingData.put("auctionId", auctionId);
                    snipingData.put("newEndTime", newEndTimeStr);
                    snipingData.put("extensionSeconds", ServerConstants.ANTI_SNIPING_EXTENSION_SECONDS);
                    snipingData.put("triggeredBy", bidderNameToUse);
                    auctionSubject.notifyObservers(ServerConstants.BROADCAST_ANTI_SNIPING, auctionId, snipingData);
                }

                return Response.ok("Bid placed successfully", bidData);

            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (AuctionNotFoundException | AuctionClosedException | InvalidBidException e) {
            return Response.error(e.getMessage());
        } catch (SQLException e) {
            return Response.error("Database error: " + e.getMessage());
        } finally {
            lock.unlock();
        }
    }

    /**
     * GET_BIDS_BIDDER: lấy lịch sử bid của một bidder.
     */
    public Response getBidsByBidder(Request request) {
        int bidderId = ((Number) request.getData().get("bidderId")).intValue();
        String sql = """
            SELECT b.*, p.name as product_name
            FROM bids b
            JOIN auctions a ON b.auction_id = a.id
            JOIN products p ON a.product_id = p.id
            WHERE b.bidder_id = ?
            ORDER BY b.bid_time DESC
        """;
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, bidderId);
            ResultSet rs = ps.executeQuery();
            List<Map<String, Object>> bids = new ArrayList<>();
            while (rs.next()) {
                bids.add(mapBid(rs));
            }
            return Response.ok("Bid history retrieved", bids);

        } catch (SQLException e) {
            return Response.error("Database error: " + e.getMessage());
        }
    }

    /**
     * GET_BIDS_AUCTION: lấy tất cả bid cho một auction.
     */
    public Response getBidsForAuction(Request request) {
        int auctionId = ((Number) request.getData().get("auctionId")).intValue();
        String sql = """
            SELECT b.*, u.name as bidder_name
            FROM bids b
            JOIN users u ON b.bidder_id = u.id
            WHERE b.auction_id = ?
            ORDER BY b.amount DESC
        """;
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, auctionId);
            ResultSet rs = ps.executeQuery();
            List<Map<String, Object>> bids = new ArrayList<>();
            while (rs.next()) {
                bids.add(mapBid(rs));
            }
            return Response.ok("Auction bids retrieved", bids);

        } catch (SQLException e) {
            return Response.error("Database error: " + e.getMessage());
        }
    }

    // ── Helper ──
    private Map<String, Object> mapBid(ResultSet rs) throws SQLException {
        Map<String, Object> map = new HashMap<>();
        map.put("id", rs.getInt("id"));
        map.put("auctionId", rs.getInt("auction_id"));
        map.put("bidderId", rs.getInt("bidder_id"));

        String bidderName = "";
        try { bidderName = rs.getString("bidder_name"); } catch (Exception ignored) {}
        map.put("bidderName", bidderName);

        map.put("amount", rs.getDouble("amount"));

        try { map.put("isWinning", rs.getInt("is_winning") == 1); }
        catch (Exception ignored) { map.put("isWinning", false); }

        String bidTime = "";
        try { bidTime = rs.getString("bid_time"); } catch (Exception ignored) {}
        map.put("bidTime", bidTime);

        String productName = "";
        try { productName = rs.getString("product_name"); } catch (Exception ignored) {}
        map.put("productName", productName);

        return map;
    }
}