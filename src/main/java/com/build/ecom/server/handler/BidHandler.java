package com.build.ecom.server.handler;

import com.build.ecom.common.constant.ServerConstants;
import com.build.ecom.common.dto.Request;
import com.build.ecom.common.dto.Response;
import com.build.ecom.server.database.DatabaseManager;
import com.build.ecom.server.network.ClientConnectionManager;
import com.build.ecom.server.network.ClientSession;

import com.build.ecom.server.exception.AuctionClosedException;
import com.build.ecom.server.exception.AuctionNotFoundException;
import com.build.ecom.server.exception.InvalidBidException;

import java.sql.*;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.util.*;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Bộ xử lý các request liên quan đến đặt giá (Bid).
 * Chơi quả ReentrantLock theo từng phiên đấu giá (per-auction) để tránh đè data (race condition) lúc ae cùng lao vào bid giật giật.
 * Có broadcast realtime luôn khi có bid mới tinh.
 */
public class BidHandler {

    // Lock riêng cho mỗi phiên đấu giá để né vụ đè dữ liệu (lost update), bidding song song bao an toàn
    private final Map<Integer, ReentrantLock> auctionLocks = new ConcurrentHashMap<>();
    private final AutoBidHandler autoBidHandler = new AutoBidHandler();
    private final NumberFormat fmt = NumberFormat.getInstance(new Locale("vi", "VN"));

    private ReentrantLock getLockForAuction(int auctionId) {
        return auctionLocks.computeIfAbsent(auctionId, k -> new ReentrantLock());
    }

    /**
     * PLACE_BID: Đặt giá thầu cho một phiên.
     * Đã làm thread-safe siêu an toàn bằng ReentrantLock per auction và chơi quả DB transaction.
     * Xong xuôi thì hét lên (broadcast) BID_UPDATE cho cả lũ đang xem cùng biết.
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
            conn.setAutoCommit(false); // Bắt đầu giao dịch (transaction)

            try {
                // 1. Check xem phiên đấu giá này có tồn tại và đang chạy ko cái đã
                PreparedStatement ps = conn.prepareStatement(
                        "SELECT current_price, min_increment, end_time, status FROM auctions WHERE id=?"
                );
                // Lưu ý: Con hàng SQLite cùi bắp ko hỗ trợ SELECT FOR UPDATE. Dùng ReentrantLock gánh còng lưng rồi nha.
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

                // 2. Tự biên tự diễn tự mua hàng của mình à? Cút ngay ko cho tự thổi giá nhé!
                PreparedStatement psSeller = conn.prepareStatement(
                        "SELECT seller_id FROM auctions WHERE id=?"
                );
                psSeller.setInt(1, auctionId);
                ResultSet rsSeller = psSeller.executeQuery();
                if (rsSeller.next()) {
                    int sellerId = rsSeller.getInt("seller_id");
                    if (sellerId == bidderId) {
                        conn.rollback();
                        return Response.error("Người bán không được đặt giá cho sản phẩm của chính mình");
                    }
                }

                // 3. Check trạng thái xem có còn ACTIVE ko
                if (!"ACTIVE".equals(status)) {
                    conn.rollback();
                    throw new AuctionClosedException("Auction #" + auctionId + " is not active (status: " + status + ")");
                }

                LocalDateTime now = LocalDateTime.now();
                LocalDateTime endTime = LocalDateTime.parse(endTimeStr.replace(" ", "T"));
                if (now.isAfter(endTime)) {
                    conn.rollback();
                    return Response.error("Auction has ended");
                }

                // Quả logic Anti-sniping (chống bắn tỉa phút chót): nếu còn dưới 2 phút (120s) thì tự gia hạn thêm
                boolean extended = false;
                LocalDateTime newEndTime = endTime;
                java.time.Duration duration = java.time.Duration.between(now, endTime);
                if (duration.toSeconds() < 120) {
                    newEndTime = endTime.plusMinutes(3);
                    extended = true;
                    // Bơm giờ mới (end_time) vào DB luôn
                    String newEndTimeStr = newEndTime.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                    try (PreparedStatement updateEndTime = conn.prepareStatement(
                            "UPDATE auctions SET end_time = ? WHERE id = ?"
                    )) {
                        updateEndTime.setString(1, newEndTimeStr);
                        updateEndTime.setInt(2, auctionId);
                        updateEndTime.executeUpdate();
                    }
                    System.out.println("[Anti-Sniping] Gia hạn thêm 3 phút cho auction ID: " + auctionId);
                }

                // 3. Check xem giá bid mới có hợp lệ (lớn hơn giá hiện tại + bước giá tối thiểu) ko
                double minBid = currentPrice + Math.max(minIncrement, 1);
                if (amount < minBid) {
                    conn.rollback();
                    throw new InvalidBidException("Bid amount " + amount + " is below minimum " + minBid);
                }

                // 3.5. Check xem ví còn tiền ko, nghèo thì ko cho đú nhé
                double walletBalance = getWalletBalance(conn, bidderId);
                if (walletBalance < amount) {
                    conn.rollback();
                    throw new InvalidBidException("Số dư ví không đủ. Cần " + amount + "đ nhưng chỉ có " + walletBalance + "đ");
                }

                // Trả lại tiền cọc cho ông đang giữ top cũ (bị outbid tội nghiệp)
                double refundAmount = currentPrice; // giá hiện tại = số tiền bidder trước đang giữ
                if (refundAmount > 0) {
                    try (PreparedStatement getWinner = conn.prepareStatement(
                            "SELECT DISTINCT bidder_id FROM bids WHERE auction_id=? AND is_winning=1 AND bidder_id!=?")) {
                        getWinner.setInt(1, auctionId);
                        getWinner.setInt(2, bidderId);
                        ResultSet winnerRs = getWinner.executeQuery();
                        if (winnerRs.next()) {
                            int prevWinnerId = winnerRs.getInt("bidder_id");
                            refundToWallet(conn, prevWinnerId, refundAmount,
                                    "Hoàn tiền do bị outbid trong phiên đấu giá #" + auctionId);
                        }
                    }
                }

                // Trừ tiền cọc của ông thần bid hiện tại cái đã
                deductFromWallet(conn, bidderId, amount, "Đặt giá " + amount + "đ cho phiên đấu giá #" + auctionId);

                // 4. Nhét bản ghi bid mới vào DB
                String bidderNameToUse = bidderName != null ? bidderName : "Bidder";
                PreparedStatement insertBid = conn.prepareStatement(
                        "INSERT INTO bids (auction_id, bidder_id, bidder_name, amount) VALUES (?,?,?,?)"
                );
                insertBid.setInt(1, auctionId);
                insertBid.setInt(2, bidderId);
                insertBid.setString(3, bidderNameToUse);
                insertBid.setDouble(4, amount);
                insertBid.executeUpdate();

                // 5. Đánh dấu mấy quả bid trước đó là tạch (không winning nữa)
                PreparedStatement updatePrevBids = conn.prepareStatement(
                        "UPDATE bids SET is_winning = 0 WHERE auction_id = ? AND is_winning = 1"
                );
                updatePrevBids.setInt(1, auctionId);
                updatePrevBids.executeUpdate();

                // 6. Set quả bid mới toanh này làm winning (top 1)
                PreparedStatement updateNewBid = conn.prepareStatement(
                        "UPDATE bids SET is_winning = 1 WHERE auction_id = ? AND bidder_id = ? AND amount = ?"
                );
                updateNewBid.setInt(1, auctionId);
                updateNewBid.setInt(2, bidderId);
                updateNewBid.setDouble(3, amount);
                updateNewBid.executeUpdate();

                // 7. Cập nhật lại thông tin phiên: đẩy giá hiện tại lên, tăng bộ đếm lượt bid
                PreparedStatement updateAuction = conn.prepareStatement(
                        "UPDATE auctions SET current_price=?, bid_count = bid_count + 1 WHERE id=?"
                );
                updateAuction.setDouble(1, amount);
                updateAuction.setInt(2, auctionId);
                updateAuction.executeUpdate();

                // 7.5. Xử lý auto-bids (phải đấm TRƯỚC khi commit để ôm chung transaction cho an toàn)
                autoBidHandler.processAutoBids(conn, auctionId, amount, bidderId);

                // 7.6. Check quả mua đứt (Buy Now): nếu bid bằng hoặc to hơn giá mua đứt
                double buyNowPrice = 0;
                try (PreparedStatement getBuyNow = conn.prepareStatement(
                        "SELECT buy_now_price FROM auctions WHERE id=?")) {
                    getBuyNow.setInt(1, auctionId);
                    ResultSet buyNowRs = getBuyNow.executeQuery();
                    if (buyNowRs.next()) {
                        buyNowPrice = buyNowRs.getDouble("buy_now_price");
                    }
                }

                boolean isBuyNow = buyNowPrice > 0 && amount >= buyNowPrice;

                int sellerId = 0;
                try (PreparedStatement getSeller = conn.prepareStatement(
                        "SELECT seller_id FROM auctions WHERE id=?")) {
                    getSeller.setInt(1, auctionId);
                    ResultSet sellerRs = getSeller.executeQuery();
                    if (sellerRs.next()) sellerId = sellerRs.getInt("seller_id");
                }

                if (isBuyNow) {
                    // Chốt đơn mua đứt luôn: set trạng thái thành SOLD, gán winner_id
                    try (PreparedStatement soldUpdate = conn.prepareStatement(
                            "UPDATE auctions SET status='SOLD', winner_id=? WHERE id=?")) {
                        soldUpdate.setInt(1, bidderId);
                        soldUpdate.setInt(2, auctionId);
                        soldUpdate.executeUpdate();
                    }

                    // Bơm tiền cho người bán (đớp 10% phí sàn nhé ae)
                    double commission = amount * 0.10;
                    double sellerAmount = amount - commission;
                    if (sellerId > 0) {
                        addToWallet(conn, sellerId, sellerAmount,
                                "Nhận tiền bán đấu giá #" + auctionId + " (trừ phí sàn " + fmt.format((long) commission) + "đ)");
                    }

                    // Lên đơn hàng (order) mới tinh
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

                conn.commit(); // Commit transaction

                // 8. Broadcast
                Map<String, Object> bidData = new HashMap<>();
                bidData.put("auctionId", auctionId);
                bidData.put("bidderId", bidderId);
                bidData.put("bidderName", bidderNameToUse);
                bidData.put("amount", amount);
                bidData.put("bidTime", LocalDateTime.now().toString());
                bidData.put("extended", extended);
                bidData.put("newEndTime", newEndTime.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));

                if (isBuyNow) {
                    // Broadcast auction ended (SOLD)
                    Map<String, Object> endData = new HashMap<>(bidData);
                    endData.put("status", "SOLD");
                    endData.put("winnerId", bidderId);
                    endData.put("winnerName", bidderNameToUse);
                    Response endResponse = new Response(true, "Auction sold via Buy Now", endData);
                    endResponse.setAction(ServerConstants.BROADCAST_AUCTION_END);
                    ClientConnectionManager.getInstance().broadcastToAll(endResponse);
                } else {
                    // Bắn tín hiệu update bid như bình thường cho ae xem cùng biết
                    Response broadcastResponse = new Response(true, "New bid placed", bidData);
                    broadcastResponse.setAction(ServerConstants.BROADCAST_BID_UPDATE);
                    ClientConnectionManager.getInstance().broadcastToAuctionViewers(auctionId, broadcastResponse);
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

    // ── Wallet helpers ──
    private double getWalletBalance(Connection conn, int userId) throws SQLException {
        PreparedStatement ps = conn.prepareStatement("SELECT balance FROM wallets WHERE user_id=?");
        ps.setInt(1, userId);
        ResultSet rs = ps.executeQuery();
        if (rs.next()) return rs.getDouble("balance");
        // Tạo ví mới nếu chưa có
        PreparedStatement insert = conn.prepareStatement("INSERT INTO wallets (user_id, balance) VALUES (?, 0)");
        insert.setInt(1, userId);
        insert.executeUpdate();
        return 0;
    }

    private void deductFromWallet(Connection conn, int userId, double amount, String desc) throws SQLException {
        PreparedStatement ps = conn.prepareStatement("UPDATE wallets SET balance = balance - ? WHERE user_id=?");
        ps.setDouble(1, amount);
        ps.setInt(2, userId);
        ps.executeUpdate();

        PreparedStatement log = conn.prepareStatement(
                "INSERT INTO wallet_transactions (user_id, type, amount, description) VALUES (?,?,?,?)");
        log.setInt(1, userId);
        log.setString(2, "BID_DEDUCT");
        log.setDouble(3, amount);
        log.setString(4, desc);
        log.executeUpdate();
    }

    private void refundToWallet(Connection conn, int userId, double amount, String desc) throws SQLException {
        PreparedStatement ps = conn.prepareStatement("UPDATE wallets SET balance = balance + ? WHERE user_id=?");
        ps.setDouble(1, amount);
        ps.setInt(2, userId);
        ps.executeUpdate();

        PreparedStatement log = conn.prepareStatement(
                "INSERT INTO wallet_transactions (user_id, type, amount, description) VALUES (?,?,?,?)");
        log.setInt(1, userId);
        log.setString(2, "REFUND");
        log.setDouble(3, amount);
        log.setString(4, desc);
        log.executeUpdate();
    }

    private void addToWallet(Connection conn, int userId, double amount, String desc) throws SQLException {
        // Tạo ví nếu chưa có
        PreparedStatement check = conn.prepareStatement("SELECT balance FROM wallets WHERE user_id=?");
        check.setInt(1, userId);
        ResultSet rs = check.executeQuery();
        if (!rs.next()) {
            PreparedStatement create = conn.prepareStatement("INSERT INTO wallets (user_id, balance) VALUES (?, 0)");
            create.setInt(1, userId);
            create.executeUpdate();
        }

        PreparedStatement ps = conn.prepareStatement("UPDATE wallets SET balance = balance + ? WHERE user_id=?");
        ps.setDouble(1, amount);
        ps.setInt(2, userId);
        ps.executeUpdate();

        PreparedStatement log = conn.prepareStatement(
                "INSERT INTO wallet_transactions (user_id, type, amount, description) VALUES (?,?,?,?)");
        log.setInt(1, userId);
        log.setString(2, "SALE_INCOME");
        log.setDouble(3, amount);
        log.setString(4, desc);
        log.executeUpdate();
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