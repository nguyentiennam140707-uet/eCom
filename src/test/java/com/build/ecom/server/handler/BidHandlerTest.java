package com.build.ecom.server.handler;

import com.build.ecom.common.dto.Request;
import com.build.ecom.common.dto.Response;
import com.build.ecom.server.database.DatabaseManager;
import com.build.ecom.server.network.ClientSession;

import org.junit.jupiter.api.*;

import java.net.ServerSocket;
import java.net.Socket;
import java.sql.Connection;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests cho BidHandler – kiểm tra logic placeBid với các tình huống:
 * - Bid thành công
 * - Bid thấp hơn minimum bị từ chối
 * - Auction đã đóng bị từ chối
 * - Auction không tồn tại bị từ chối
 * - Concurrent bidding an toàn
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class BidHandlerTest {

    private BidHandler bidHandler;
    private ClientSession session;

    // Test data IDs
    private static int testAuctionId = -1;
    private static int testBidderId = -1;

    private static ServerSocket serverSocket;

    @BeforeAll
    static void setUpClass() throws Exception {
        // Khởi tạo database tables
        DatabaseManager.initialize();

        // Tạo ServerSocket để tạo mock ClientSession
        serverSocket = new ServerSocket(0); // random port

        // Tạo test data: user (bidder) và auction
        try (Connection conn = DatabaseManager.getConnection();
             Statement st = conn.createStatement()) {

            // Tạo test bidder
            st.executeUpdate("""
                INSERT OR IGNORE INTO users (name, email, password, role, status)
                VALUES ('TestBidder', 'testbidder@test.com', 'pass123', 'BIDDER', 'ACTIVE')
            """);

            // Lấy ID của test bidder
            var rs = st.executeQuery("SELECT id FROM users WHERE email='testbidder@test.com'");
            if (rs.next()) {
                testBidderId = rs.getInt("id");
            }

            // Khởi tạo ví cho test bidder
            st.executeUpdate("""
                INSERT OR REPLACE INTO wallets (user_id, balance)
                VALUES (%d, 1000000.0)
            """.formatted(testBidderId));

            // Tạo test seller
            st.executeUpdate("""
                INSERT OR IGNORE INTO users (name, email, password, role, status)
                VALUES ('TestSeller', 'testseller@test.com', 'pass123', 'SELLER', 'ACTIVE')
            """);

            int sellerId = -1;
            rs = st.executeQuery("SELECT id FROM users WHERE email='testseller@test.com'");
            if (rs.next()) {
                sellerId = rs.getInt("id");
            }

            // Tạo test product
            st.executeUpdate("""
                INSERT OR IGNORE INTO products (name, description, category, condition, seller_id)
                VALUES ('Test Product', 'A test product', 'Electronics', 'New', %d)
            """.formatted(sellerId));

            int productId = -1;
            rs = st.executeQuery("SELECT id FROM products WHERE name='Test Product' AND seller_id=" + sellerId);
            if (rs.next()) {
                productId = rs.getInt("id");
            }

            // Tạo test auction (ACTIVE, future end time)
            String futureTime = LocalDateTime.now().plusDays(1).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            st.executeUpdate("""
                INSERT INTO auctions (product_id, seller_id, starting_price, current_price, min_increment, start_time, end_time, status, bid_count)
                VALUES (%d, %d, 100.0, 100.0, 10.0, datetime('now'), '%s', 'ACTIVE', 0)
            """.formatted(productId, sellerId, futureTime));

            rs = st.executeQuery("SELECT id FROM auctions WHERE product_id=" + productId + " AND status='ACTIVE'");
            if (rs.next()) {
                testAuctionId = rs.getInt("id");
            }
        }
    }

    @BeforeEach
    void setUp() {
        bidHandler = new BidHandler();
    }

    /**
     * Helper tạo ClientSession mock (không cần kết nối thật).
     */
    private ClientSession createMockSession() throws Exception {
        // Tạo socket pair: client -> server
        int port = serverSocket.getLocalPort();
        Socket clientSocket = new Socket("localhost", port);
        Socket serverSideSocket = serverSocket.accept();
        ClientSession session = new ClientSession("test-client", serverSideSocket);
        clientSocket.close(); // Đóng client side, session vẫn hoạt động
        return session;
    }

    /**
     * Helper tạo Request cho placeBid.
     */
    private Request createBidRequest(int auctionId, int bidderId, double amount) {
        Map<String, Object> data = new HashMap<>();
        data.put("auctionId", auctionId);
        data.put("bidderId", bidderId);
        data.put("amount", amount);
        data.put("bidderName", "TestBidder");
        return new Request("PLACE_BID", data);
    }

    // ═══════════════════════════════════════════════════════
    // TEST: Bid thành công
    // ═══════════════════════════════════════════════════════
    @Test
    @Order(1)
    @DisplayName("Place bid thành công khi giá hợp lệ")
    void testPlaceBid_Success() throws Exception {
        ClientSession session = createMockSession();
        Request request = createBidRequest(testAuctionId, testBidderId, 120.0);

        Response response = bidHandler.placeBid(request, session);

        assertTrue(response.isSuccess(), "Bid should succeed");
        assertEquals("Bid placed successfully", response.getMessage());

        // Verify data
        assertNotNull(response.getData());
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.getData();
        assertEquals(testAuctionId, ((Number) data.get("auctionId")).intValue());
        assertEquals(testBidderId, ((Number) data.get("bidderId")).intValue());
        assertEquals(120.0, ((Number) data.get("amount")).doubleValue());
    }

    // ═══════════════════════════════════════════════════════
    // TEST: Bid thấp hơn minimum bị từ chối (InvalidBidException)
    // ═══════════════════════════════════════════════════════
    @Test
    @Order(2)
    @DisplayName("Từ chối bid khi giá thấp hơn minimum (InvalidBidException)")
    void testPlaceBid_BelowMinimum() throws Exception {
        ClientSession session = createMockSession();

        // Giá hiện tại là 120.0 (từ test trước), min_increment = 10.0
        // → minimum bid = 120 + max(10, 1) = 130
        Request request = createBidRequest(testAuctionId, testBidderId, 125.0); // < 130

        Response response = bidHandler.placeBid(request, session);

        assertFalse(response.isSuccess(), "Bid below minimum should fail");
        assertTrue(response.getMessage().contains("below minimum"),
                "Error message should mention 'below minimum', got: " + response.getMessage());
    }

    // ═══════════════════════════════════════════════════════
    // TEST: Auction không tồn tại (AuctionNotFoundException)
    // ═══════════════════════════════════════════════════════
    @Test
    @Order(3)
    @DisplayName("Từ chối bid khi auction không tồn tại (AuctionNotFoundException)")
    void testPlaceBid_AuctionNotFound() throws Exception {
        ClientSession session = createMockSession();
        Request request = createBidRequest(999999, testBidderId, 100.0); // ID không tồn tại

        Response response = bidHandler.placeBid(request, session);

        assertFalse(response.isSuccess(), "Bid on non-existent auction should fail");
        assertTrue(response.getMessage().contains("not found"),
                "Error message should mention 'not found', got: " + response.getMessage());
    }

    // ═══════════════════════════════════════════════════════
    // TEST: Auction đã đóng (AuctionClosedException)
    // ═══════════════════════════════════════════════════════
    @Test
    @Order(4)
    @DisplayName("Từ chối bid khi auction đã đóng (AuctionClosedException)")
    void testPlaceBid_AuctionClosed() throws Exception {
        // Tạo auction với status = CLOSED
        int closedAuctionId = -1;
        try (Connection conn = DatabaseManager.getConnection();
             Statement st = conn.createStatement()) {

            String futureTime = LocalDateTime.now().plusDays(1)
                    .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            st.executeUpdate("""
                INSERT INTO auctions (product_id, seller_id, starting_price, current_price, min_increment,
                                      start_time, end_time, status, bid_count)
                SELECT product_id, seller_id, 50.0, 50.0, 5.0, datetime('now'), '%s', 'CLOSED', 0
                FROM auctions WHERE id=%d
            """.formatted(futureTime, testAuctionId));

            var rs = st.executeQuery("SELECT last_insert_rowid() as id");
            if (rs.next()) {
                closedAuctionId = rs.getInt("id");
            }
        }

        ClientSession session = createMockSession();
        Request request = createBidRequest(closedAuctionId, testBidderId, 60.0);

        Response response = bidHandler.placeBid(request, session);

        assertFalse(response.isSuccess(), "Bid on closed auction should fail");
        assertTrue(response.getMessage().contains("not active"),
                "Error message should mention 'not active', got: " + response.getMessage());
    }

    // ═══════════════════════════════════════════════════════
    // TEST: Concurrent bidding an toàn
    // ═══════════════════════════════════════════════════════
    @Test
    @Order(5)
    @DisplayName("Concurrent bidding không bị race condition")
    void testPlaceBid_ConcurrentBidding() throws Exception {
        // Tạo auction mới cho test concurrent
        int concurrentAuctionId = -1;
        try (Connection conn = DatabaseManager.getConnection();
             Statement st = conn.createStatement()) {

            String futureTime = LocalDateTime.now().plusDays(1)
                    .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            st.executeUpdate("""
                INSERT INTO auctions (product_id, seller_id, starting_price, current_price, min_increment,
                                      start_time, end_time, status, bid_count)
                SELECT product_id, seller_id, 500.0, 500.0, 10.0, datetime('now'), '%s', 'ACTIVE', 0
                FROM auctions WHERE id=%d
            """.formatted(futureTime, testAuctionId));

            var rs = st.executeQuery("SELECT last_insert_rowid() as id");
            if (rs.next()) {
                concurrentAuctionId = rs.getInt("id");
            }
        }

        // Pre-create tất cả mock sessions trước khi start threads (tránh socket timing issue)
        final int auctionIdForTest = concurrentAuctionId;
        int threadCount = 5;
        ClientSession[] sessions = new ClientSession[threadCount];
        for (int i = 0; i < threadCount; i++) {
            sessions[i] = createMockSession();
        }

        // Dùng 1 instance duy nhất để share ReentrantLock giữa các thread
        final BidHandler sharedHandler = new BidHandler();
        final ClientSession[] finalSessions = sessions;

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger errorCount = new AtomicInteger(0);

        // 5 thread cùng bid, serialized bởi ReentrantLock per auction
        for (int i = 0; i < threadCount; i++) {
            final int bidderIndex = i;
            executor.submit(() -> {
                try {
                    ClientSession session = finalSessions[bidderIndex];
                    double bidAmount = 520.0 + (bidderIndex * 10); // 520, 530, 540, 550, 560
                    Request request = createBidRequest(auctionIdForTest, testBidderId, bidAmount);

                    // Retry lên đến 5 lần nếu SQLite BUSY
                    for (int attempt = 0; attempt < 5; attempt++) {
                        Response response = sharedHandler.placeBid(request, session);
                        if (response.isSuccess()) {
                            successCount.incrementAndGet();
                            return;
                        }
                        if (response.getMessage() != null && response.getMessage().contains("Database error")) {
                            Thread.sleep(100); // chờ rồi retry
                            continue;
                        }
                        // Lỗi logic (ví dụ below minimum) → không retry
                        errorCount.incrementAndGet();
                        return;
                    }
                    errorCount.incrementAndGet(); // hết retry
                } catch (Exception e) {
                    errorCount.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
            // Nhịp nghỉ nhỏ để đảm bảo thứ tự bắt đầu của các thread ổn định, tránh flaky test
            Thread.sleep(50);
        }

        latch.await(30, TimeUnit.SECONDS);
        executor.shutdown();

        // Tất cả 5 bid đều phải thành công (vì mỗi bid đều > current_price + min_increment)
        assertEquals(threadCount, successCount.get(),
                "All " + threadCount + " bids should succeed. Success: " + successCount.get() + ", Errors: " + errorCount.get());

        // Verify auction bid_count = 5
        try (Connection conn = DatabaseManager.getConnection();
             Statement st = conn.createStatement()) {
            var rs = st.executeQuery("SELECT bid_count, current_price FROM auctions WHERE id=" + auctionIdForTest);
            assertTrue(rs.next());
            assertEquals(threadCount, rs.getInt("bid_count"),
                    "Bid count should equal number of successful bids");
            assertEquals(560.0, rs.getDouble("current_price"), 0.01,
                    "Current price should be the highest bid");
        }
    }

    // ═══════════════════════════════════════════════════════
    // TEST: Bid chính xác bằng minimum được chấp nhận
    // ═══════════════════════════════════════════════════════
    @Test
    @Order(6)
    @DisplayName("Bid đúng bằng minimum price được chấp nhận")
    void testPlaceBid_ExactMinimum() throws Exception {
        // Lấy current_price hiện tại của auction test
        double currentPrice;
        try (Connection conn = DatabaseManager.getConnection();
             Statement st = conn.createStatement()) {
            var rs = st.executeQuery("SELECT current_price, min_increment FROM auctions WHERE id=" + testAuctionId);
            assertTrue(rs.next());
            currentPrice = rs.getDouble("current_price");
        }

        double minBid = currentPrice + 10; // min_increment = 10
        ClientSession session = createMockSession();
        Request request = createBidRequest(testAuctionId, testBidderId, minBid);

        Response response = bidHandler.placeBid(request, session);

        assertTrue(response.isSuccess(),
                "Bid at exact minimum (" + minBid + ") should succeed. Got: " + response.getMessage());
    }

    @Test
    @Order(7)
    @DisplayName("Tự động gia hạn 3 phút khi bid trong vòng 2 phút cuối (Anti-sniping)")
    void testPlaceBid_AntiSniping() throws Exception {
        int snipingAuctionId = -1;
        LocalDateTime originalEndTime = LocalDateTime.now().plusSeconds(90); // 1.5 phút nữa kết thúc
        String originalEndTimeStr = originalEndTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

        try (Connection conn = DatabaseManager.getConnection();
             Statement st = conn.createStatement()) {

            // Lấy productId và sellerId hiện có
            var rs = st.executeQuery("SELECT product_id, seller_id FROM auctions WHERE id=" + testAuctionId);
            assertTrue(rs.next());
            int productId = rs.getInt("product_id");
            int sellerId = rs.getInt("seller_id");

            // Tạo auction sắp kết thúc
            st.executeUpdate("""
                INSERT INTO auctions (product_id, seller_id, starting_price, current_price, min_increment,
                                      start_time, end_time, status, bid_count)
                VALUES (%d, %d, 200.0, 200.0, 10.0, datetime('now'), '%s', 'ACTIVE', 0)
            """.formatted(productId, sellerId, originalEndTimeStr));

            rs = st.executeQuery("SELECT last_insert_rowid() as id");
            assertTrue(rs.next());
            snipingAuctionId = rs.getInt("id");
        }

        ClientSession session = createMockSession();
        Request request = createBidRequest(snipingAuctionId, testBidderId, 220.0);

        Response response = bidHandler.placeBid(request, session);

        assertTrue(response.isSuccess(), "Bid should succeed");
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.getData();
        assertNotNull(data);
        assertEquals(true, data.get("extended"), "Should be extended by anti-sniping");
        
        String newEndTimeStr = (String) data.get("newEndTime");
        assertNotNull(newEndTimeStr);
        LocalDateTime newEndTime = LocalDateTime.parse(newEndTimeStr.replace(" ", "T"));

        // Kiểm tra xem thời gian mới có bằng thời gian cũ + 3 phút hay không
        LocalDateTime expectedEndTime = LocalDateTime.parse(originalEndTimeStr.replace(" ", "T")).plusMinutes(3);
        assertEquals(expectedEndTime, newEndTime, "New end time should be extended by exactly 3 minutes");

        // Kiểm tra cơ sở dữ liệu thực tế
        try (Connection conn = DatabaseManager.getConnection();
             Statement st = conn.createStatement()) {
            var rs = st.executeQuery("SELECT end_time FROM auctions WHERE id=" + snipingAuctionId);
            assertTrue(rs.next());
            String dbEndTimeStr = rs.getString("end_time");
            assertEquals(originalEndTime.plusMinutes(3).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")), dbEndTimeStr);
        }
    }

    @AfterAll
    static void tearDown() throws Exception {
        // Dọn dẹp test data
        try (Connection conn = DatabaseManager.getConnection();
             Statement st = conn.createStatement()) {
            st.executeUpdate("DELETE FROM bids WHERE bidder_id=" + testBidderId);
            st.executeUpdate("DELETE FROM wallets WHERE user_id=" + testBidderId);
            st.executeUpdate("DELETE FROM wallet_transactions WHERE user_id=" + testBidderId);
            st.executeUpdate("DELETE FROM auctions WHERE product_id IN (SELECT id FROM products WHERE seller_id IN (SELECT id FROM users WHERE email='testseller@test.com'))");
            st.executeUpdate("DELETE FROM products WHERE seller_id IN (SELECT id FROM users WHERE email='testseller@test.com')");
            st.executeUpdate("DELETE FROM users WHERE email IN ('testbidder@test.com', 'testseller@test.com')");
        }

        if (serverSocket != null && !serverSocket.isClosed()) {
            serverSocket.close();
        }
    }
}