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
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests cho UserHandler – kiểm tra logic login, register:
 * - Login đúng email/password/role
 * - Login sai password
 * - Login sai email
 * - Login thiếu field
 * - Register thành công
 * - Register trùng email
 * - Register password quá ngắn
 * - Register thiếu field
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class UserHandlerTest {

    private UserHandler userHandler;

    private static ServerSocket serverSocket;

    // Test constants
    private static final String TEST_EMAIL = "usertest@unittest.com";
    private static final String TEST_PASSWORD = "testpass123";
    private static final String TEST_NAME = "UnitTestUser";
    private static final String TEST_ROLE = "BIDDER";

    @BeforeAll
    static void setUpClass() throws Exception {
        // Khởi tạo database tables
        DatabaseManager.initialize();

        // Tạo ServerSocket cho mock session
        serverSocket = new ServerSocket(0);

        // Tạo test user cho login tests
        try (Connection conn = DatabaseManager.getConnection();
             Statement st = conn.createStatement()) {
            st.executeUpdate(String.format("""
                INSERT OR IGNORE INTO users (name, email, password, role, status)
                VALUES ('%s', '%s', '%s', '%s', 'ACTIVE')
            """, TEST_NAME, TEST_EMAIL, TEST_PASSWORD, TEST_ROLE));
        }
    }

    @BeforeEach
    void setUp() {
        userHandler = new UserHandler();
    }

    /**
     * Helper tạo ClientSession mock.
     */
    private ClientSession createMockSession() throws Exception {
        int port = serverSocket.getLocalPort();
        Socket clientSocket = new Socket("localhost", port);
        Socket serverSideSocket = serverSocket.accept();
        ClientSession session = new ClientSession("test-client", serverSideSocket);
        clientSocket.close();
        return session;
    }

    /**
     * Helper tạo login Request.
     */
    private Request createLoginRequest(String email, String password, String role) {
        Map<String, Object> data = new HashMap<>();
        if (email != null) data.put("email", email);
        if (password != null) data.put("password", password);
        if (role != null) data.put("role", role);
        return new Request("LOGIN", data);
    }

    /**
     * Helper tạo register Request.
     */
    private Request createRegisterRequest(String name, String email, String password, String role) {
        Map<String, Object> data = new HashMap<>();
        if (name != null) data.put("name", name);
        if (email != null) data.put("email", email);
        if (password != null) data.put("password", password);
        if (role != null) data.put("role", role);
        return new Request("REGISTER", data);
    }

    // ═══════════════════════════════════════════════════════
    // TEST: Login đúng email/password/role
    // ═══════════════════════════════════════════════════════
    @Test
    @Order(1)
    @DisplayName("Login thành công với email/password/role đúng")
    void testLogin_Success() throws Exception {
        ClientSession session = createMockSession();
        Request request = createLoginRequest(TEST_EMAIL, TEST_PASSWORD, TEST_ROLE);

        Response response = userHandler.login(request, session);

        assertTrue(response.isSuccess(), "Login should succeed");
        assertEquals("Login successful", response.getMessage());

        // Verify user data
        assertNotNull(response.getData());
        @SuppressWarnings("unchecked")
        Map<String, Object> userData = (Map<String, Object>) response.getData();
        assertEquals(TEST_EMAIL, userData.get("email"));
        assertEquals(TEST_NAME, userData.get("name"));
        assertEquals(TEST_ROLE, userData.get("role"));

        // Verify session được cập nhật
        assertEquals(TEST_NAME, session.getUserName());
        assertEquals(TEST_ROLE, session.getUserRole());
        assertTrue(session.getUserId() > 0, "Session userId should be set");
    }

    // ═══════════════════════════════════════════════════════
    // TEST: Login sai password
    // ═══════════════════════════════════════════════════════
    @Test
    @Order(2)
    @DisplayName("Login thất bại khi sai password")
    void testLogin_WrongPassword() throws Exception {
        ClientSession session = createMockSession();
        Request request = createLoginRequest(TEST_EMAIL, "wrongpassword", TEST_ROLE);

        Response response = userHandler.login(request, session);

        assertFalse(response.isSuccess(), "Login with wrong password should fail");
        assertEquals("Email, password or role incorrect", response.getMessage());

        // Session không được cập nhật
        assertEquals(-1, session.getUserId(), "Session userId should not be set on failed login");
    }

    // ═══════════════════════════════════════════════════════
    // TEST: Login sai email
    // ═══════════════════════════════════════════════════════
    @Test
    @Order(3)
    @DisplayName("Login thất bại khi email không tồn tại")
    void testLogin_WrongEmail() throws Exception {
        ClientSession session = createMockSession();
        Request request = createLoginRequest("nonexistent@test.com", TEST_PASSWORD, TEST_ROLE);

        Response response = userHandler.login(request, session);

        assertFalse(response.isSuccess(), "Login with non-existent email should fail");
        assertEquals("Email, password or role incorrect", response.getMessage());
    }

    // ═══════════════════════════════════════════════════════
    // TEST: Login thiếu field
    // ═══════════════════════════════════════════════════════
    @Test
    @Order(4)
    @DisplayName("Login thất bại khi thiếu email/password/role")
    void testLogin_MissingFields() throws Exception {
        ClientSession session = createMockSession();

        // Thiếu email
        Request noEmail = createLoginRequest(null, TEST_PASSWORD, TEST_ROLE);
        Response resp1 = userHandler.login(noEmail, session);
        assertFalse(resp1.isSuccess(), "Login without email should fail");

        // Thiếu password
        Request noPassword = createLoginRequest(TEST_EMAIL, null, TEST_ROLE);
        Response resp2 = userHandler.login(noPassword, session);
        assertFalse(resp2.isSuccess(), "Login without password should fail");

        // Thiếu role
        Request noRole = createLoginRequest(TEST_EMAIL, TEST_PASSWORD, null);
        Response resp3 = userHandler.login(noRole, session);
        assertFalse(resp3.isSuccess(), "Login without role should fail");
    }

    // ═══════════════════════════════════════════════════════
    // TEST: Login sai role
    // ═══════════════════════════════════════════════════════
    @Test
    @Order(5)
    @DisplayName("Login thất bại khi role không khớp")
    void testLogin_WrongRole() throws Exception {
        ClientSession session = createMockSession();
        // User là BIDDER nhưng login với role SELLER
        Request request = createLoginRequest(TEST_EMAIL, TEST_PASSWORD, "SELLER");

        Response response = userHandler.login(request, session);

        assertFalse(response.isSuccess(), "Login with wrong role should fail");
        assertEquals("Email, password or role incorrect", response.getMessage());
    }

    // ═══════════════════════════════════════════════════════
    // TEST: Register thành công
    // ═══════════════════════════════════════════════════════
    @Test
    @Order(6)
    @DisplayName("Register thành công với thông tin hợp lệ")
    void testRegister_Success() throws Exception {
        ClientSession session = createMockSession();
        String newEmail = "newuser_" + System.currentTimeMillis() + "@unittest.com";
        Request request = createRegisterRequest("NewUser", newEmail, "password123", "BIDDER");

        Response response = userHandler.register(request, session);

        assertTrue(response.isSuccess(), "Registration should succeed");
        assertEquals("Registration successful", response.getMessage());

        // Cleanup: xóa user vừa tạo
        try (Connection conn = DatabaseManager.getConnection();
             Statement st = conn.createStatement()) {
            st.executeUpdate("DELETE FROM users WHERE email='" + newEmail + "'");
        }
    }

    // ═══════════════════════════════════════════════════════
    // TEST: Register trùng email
    // ═══════════════════════════════════════════════════════
    @Test
    @Order(7)
    @DisplayName("Register thất bại khi email đã tồn tại")
    void testRegister_DuplicateEmail() throws Exception {
        ClientSession session = createMockSession();
        // Dùng email đã tồn tại từ @BeforeAll
        Request request = createRegisterRequest("DuplicateUser", TEST_EMAIL, "password123", "BIDDER");

        Response response = userHandler.register(request, session);

        assertFalse(response.isSuccess(), "Registration with duplicate email should fail");
        assertEquals("Email already exists", response.getMessage());
    }

    // ═══════════════════════════════════════════════════════
    // TEST: Register password quá ngắn
    // ═══════════════════════════════════════════════════════
    @Test
    @Order(8)
    @DisplayName("Register thất bại khi password ngắn hơn 6 ký tự")
    void testRegister_ShortPassword() throws Exception {
        ClientSession session = createMockSession();
        String email = "shortpw_" + System.currentTimeMillis() + "@unittest.com";
        Request request = createRegisterRequest("ShortPW", email, "12345", "BIDDER"); // < 6 chars

        Response response = userHandler.register(request, session);

        assertFalse(response.isSuccess(), "Registration with short password should fail");
        assertEquals("Password must be at least 6 characters", response.getMessage());
    }

    // ═══════════════════════════════════════════════════════
    // TEST: Register thiếu field
    // ═══════════════════════════════════════════════════════
    @Test
    @Order(9)
    @DisplayName("Register thất bại khi thiếu required fields")
    void testRegister_MissingFields() throws Exception {
        ClientSession session = createMockSession();

        // Thiếu name
        Request noName = createRegisterRequest(null, "test@test.com", "password123", "BIDDER");
        Response resp1 = userHandler.register(noName, session);
        assertFalse(resp1.isSuccess(), "Register without name should fail");

        // Thiếu email
        Request noEmail = createRegisterRequest("Test", null, "password123", "BIDDER");
        Response resp2 = userHandler.register(noEmail, session);
        assertFalse(resp2.isSuccess(), "Register without email should fail");

        // Thiếu password
        Request noPassword = createRegisterRequest("Test", "test2@test.com", null, "BIDDER");
        Response resp3 = userHandler.register(noPassword, session);
        assertFalse(resp3.isSuccess(), "Register without password should fail");

        // Thiếu role
        Request noRole = createRegisterRequest("Test", "test3@test.com", "password123", null);
        Response resp4 = userHandler.register(noRole, session);
        assertFalse(resp4.isSuccess(), "Register without role should fail");
    }

    // ═══════════════════════════════════════════════════════
    // TEST: Login case-insensitive cho role
    // ═══════════════════════════════════════════════════════
    @Test
    @Order(10)
    @DisplayName("Login chấp nhận role viết hoa/thường (case-insensitive)")
    void testLogin_CaseInsensitiveRole() throws Exception {
        ClientSession session = createMockSession();
        // Role trong DB là "BIDDER", thử login với "bidder" (lowercase)
        Request request = createLoginRequest(TEST_EMAIL, TEST_PASSWORD, "bidder");

        Response response = userHandler.login(request, session);

        assertTrue(response.isSuccess(), "Login with lowercase role should succeed (handler converts to uppercase)");
    }

    @AfterAll
    static void tearDown() throws Exception {
        // Dọn dẹp test data
        try (Connection conn = DatabaseManager.getConnection();
             Statement st = conn.createStatement()) {
            st.executeUpdate("DELETE FROM users WHERE email='" + TEST_EMAIL + "'");
        }

        if (serverSocket != null && !serverSocket.isClosed()) {
            serverSocket.close();
        }
    }
}