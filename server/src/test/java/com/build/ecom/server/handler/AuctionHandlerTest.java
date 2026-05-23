package com.build.ecom.server.handler;

import com.build.ecom.common.dto.Request;
import com.build.ecom.common.dto.Response;
import com.build.ecom.server.database.DatabaseManager;

import org.junit.jupiter.api.*;

import java.sql.Connection;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests cho AuctionHandler:
 * - Tạo auction (status OPEN/RUNNING)
 * - Lấy auction theo ID
 * - Lấy active auctions
 * - Lấy seller auctions
 * - Mark paid
 * - Cancel auction
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class AuctionHandlerTest {

    private AuctionHandler auctionHandler;
    private static int testSellerId = -1;
    private static int testProductId = -1;
    private static int testAuctionId = -1;

    @BeforeAll
    static void setUpClass() throws Exception {
        DatabaseManager.initialize();

        try (Connection conn = DatabaseManager.getConnection();
             Statement st = conn.createStatement()) {

            // Tạo test seller
            st.executeUpdate("""
                INSERT OR IGNORE INTO users (name, email, password, role, status)
                VALUES ('AuctionTestSeller', 'auctiontest_seller@test.com', 'pass123', 'SELLER', 'ACTIVE')
            """);
            var rs = st.executeQuery("SELECT id FROM users WHERE email='auctiontest_seller@test.com'");
            if (rs.next()) testSellerId = rs.getInt("id");

            // Tạo test product
            st.executeUpdate("""
                INSERT OR IGNORE INTO products (name, description, category, condition, seller_id)
                VALUES ('Auction Test Product', 'Desc', 'Electronics', 'New', %d)
            """.formatted(testSellerId));
            rs = st.executeQuery("SELECT id FROM products WHERE name='Auction Test Product' AND seller_id=" + testSellerId);
            if (rs.next()) testProductId = rs.getInt("id");
        }
    }

    @BeforeEach
    void setUp() {
        auctionHandler = new AuctionHandler();
    }

    private Request createAuctionRequest(int productId, int sellerId, double startPrice,
                                          String startTime, String endTime) {
        Map<String, Object> data = new HashMap<>();
        data.put("productId", productId);
        data.put("sellerId", sellerId);
        data.put("startingPrice", startPrice);
        data.put("minIncrement", 10.0);
        data.put("buyNowPrice", 0.0);
        data.put("startTime", startTime);
        data.put("endTime", endTime);
        return new Request("CREATE_AUCTION", data);
    }

    // ═══════════════════════════════════════════════════════
    // TEST: Tạo auction thành công
    // ═══════════════════════════════════════════════════════
    @Test
    @Order(1)
    @DisplayName("Tạo auction thành công với status OPEN/RUNNING")
    void testCreateAuction_Success() {
        String startTime = LocalDateTime.now().minusHours(1)
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        String endTime = LocalDateTime.now().plusDays(3)
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

        Request request = createAuctionRequest(testProductId, testSellerId, 1000.0, startTime, endTime);
        Response response = auctionHandler.createAuction(request);

        assertTrue(response.isSuccess(), "Create auction should succeed: " + response.getMessage());
        assertNotNull(response.getData());

        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.getData();
        assertTrue(((Number) data.get("auctionId")).intValue() > 0);
        testAuctionId = ((Number) data.get("auctionId")).intValue();
    }

    // ═══════════════════════════════════════════════════════
    // TEST: Lấy auction theo ID
    // ═══════════════════════════════════════════════════════
    @Test
    @Order(2)
    @DisplayName("Lấy auction theo ID thành công")
    void testGetAuctionById_Success() {
        Map<String, Object> data = new HashMap<>();
        data.put("auctionId", testAuctionId);
        Request request = new Request("GET_AUCTION_BY_ID", data);

        Response response = auctionHandler.getAuctionById(request);

        assertTrue(response.isSuccess(), "Get auction by ID should succeed");
        @SuppressWarnings("unchecked")
        Map<String, Object> auctionData = (Map<String, Object>) response.getData();
        assertEquals(testAuctionId, ((Number) auctionData.get("id")).intValue());
        assertEquals("Auction Test Product", auctionData.get("productName"));
    }

    // ═══════════════════════════════════════════════════════
    // TEST: Lấy auction không tồn tại
    // ═══════════════════════════════════════════════════════
    @Test
    @Order(3)
    @DisplayName("Lấy auction không tồn tại trả về error")
    void testGetAuctionById_NotFound() {
        Map<String, Object> data = new HashMap<>();
        data.put("auctionId", 999999);
        Request request = new Request("GET_AUCTION_BY_ID", data);

        Response response = auctionHandler.getAuctionById(request);

        assertFalse(response.isSuccess(), "Get non-existent auction should fail");
    }

    // ═══════════════════════════════════════════════════════
    // TEST: Lấy active auctions
    // ═══════════════════════════════════════════════════════
    @Test
    @Order(4)
    @DisplayName("Lấy danh sách active auctions")
    void testGetActiveAuctions() {
        Request request = new Request("GET_ACTIVE_AUCTIONS", null);
        Response response = auctionHandler.getActiveAuctions(request);

        assertTrue(response.isSuccess(), "Get active auctions should succeed");
        assertNotNull(response.getData());
    }

    // ═══════════════════════════════════════════════════════
    // TEST: Lấy seller auctions
    // ═══════════════════════════════════════════════════════
    @Test
    @Order(5)
    @DisplayName("Lấy danh sách auction theo seller")
    void testGetSellerAuctions() {
        Map<String, Object> data = new HashMap<>();
        data.put("sellerId", testSellerId);
        data.put("status", "ALL");
        Request request = new Request("GET_SELLER_AUCTIONS", data);

        Response response = auctionHandler.getSellerAuctions(request);

        assertTrue(response.isSuccess(), "Get seller auctions should succeed");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> auctions = (List<Map<String, Object>>) response.getData();
        assertFalse(auctions.isEmpty(), "Should have at least 1 auction");
    }

    // ═══════════════════════════════════════════════════════
    // TEST: Cancel auction (không có bid)
    // ═══════════════════════════════════════════════════════
    @Test
    @Order(6)
    @DisplayName("Hủy auction không có bid")
    void testCancelAuction_NoBids() {
        // Tạo auction mới để hủy
        String startTime = LocalDateTime.now().minusHours(1)
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        String endTime = LocalDateTime.now().plusDays(1)
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        Request createReq = createAuctionRequest(testProductId, testSellerId, 500.0, startTime, endTime);
        Response createResp = auctionHandler.createAuction(createReq);
        assertTrue(createResp.isSuccess());

        @SuppressWarnings("unchecked")
        Map<String, Object> createData = (Map<String, Object>) createResp.getData();
        int auctionId = ((Number) createData.get("auctionId")).intValue();

        // Hủy auction
        Map<String, Object> cancelData = new HashMap<>();
        cancelData.put("auctionId", auctionId);
        Request cancelReq = new Request("CANCEL_AUCTION", cancelData);
        Response cancelResp = auctionHandler.cancelAuction(cancelReq);

        assertTrue(cancelResp.isSuccess(), "Cancel auction without bids should succeed: " + cancelResp.getMessage());
    }

    // ═══════════════════════════════════════════════════════
    // TEST: Mark paid trên auction không phải FINISHED → fail
    // ═══════════════════════════════════════════════════════
    @Test
    @Order(7)
    @DisplayName("Mark paid trên auction chưa FINISHED trả về error")
    void testMarkPaid_NotFinished() {
        Map<String, Object> data = new HashMap<>();
        data.put("auctionId", testAuctionId); // auction vẫn RUNNING/ACTIVE
        Request request = new Request("MARK_PAID", data);

        Response response = auctionHandler.markPaid(request);

        assertFalse(response.isSuccess(), "Mark paid on non-finished auction should fail");
    }

    @AfterAll
    static void tearDown() throws Exception {
        try (Connection conn = DatabaseManager.getConnection();
             Statement st = conn.createStatement()) {
            st.executeUpdate("DELETE FROM auctions WHERE seller_id=" + testSellerId);
            st.executeUpdate("DELETE FROM products WHERE seller_id=" + testSellerId);
            st.executeUpdate("DELETE FROM users WHERE email='auctiontest_seller@test.com'");
        }
    }
}