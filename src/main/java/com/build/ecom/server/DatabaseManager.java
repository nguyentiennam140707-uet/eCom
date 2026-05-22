package com.build.ecom.server;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class DatabaseManager {
    private static final String DB_URL = "jdbc:sqlite:auction.db";

    static {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            System.err.println("Không tìm thấy Driver SQLite JDBC: " + e.getMessage());
        }

        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {

            // Bảng người dùng
            stmt.execute("CREATE TABLE IF NOT EXISTS users (" +
                    "username TEXT PRIMARY KEY, " +
                    "password TEXT NOT NULL, " +
                    "role TEXT NOT NULL)");

            // Bảng sản phẩm
            stmt.execute("CREATE TABLE IF NOT EXISTS products (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "name TEXT NOT NULL, " +
                    "current_price REAL NOT NULL, " +
                    "highest_bidder TEXT)");

            // Tự động kiểm tra/thêm cột end_time cho các sản phẩm
            try {
                stmt.execute("ALTER TABLE products ADD COLUMN end_time INTEGER DEFAULT 0");
            } catch (SQLException e) {
                // Cột đã tồn tại hoặc bảng trống, bỏ qua
            }

            // Bảng lịch sử đặt giá
            stmt.execute("CREATE TABLE IF NOT EXISTS bids (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "product_id INTEGER, " +
                    "bidder TEXT, " +
                    "amount REAL, " +
                    "bid_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

            // Bảng đơn hàng (Checkout / Orders)
            stmt.execute("CREATE TABLE IF NOT EXISTS orders (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "product_id INTEGER, " +
                    "buyer_username TEXT, " +
                    "seller_username TEXT, " +
                    "final_price REAL, " +
                    "address TEXT, " +
                    "phone TEXT, " +
                    "note TEXT, " +
                    "status TEXT DEFAULT 'PENDING', " +
                    "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

            // Bảng Watchlist (Sản phẩm quan tâm)
            stmt.execute("CREATE TABLE IF NOT EXISTS watchlist (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "username TEXT NOT NULL, " +
                    "product_id INTEGER NOT NULL, " +
                    "added_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                    "UNIQUE(username, product_id))");

            // Dữ liệu mẫu
            ResultSet rsUser = stmt.executeQuery("SELECT COUNT(*) FROM users");
            if (rsUser.next() && rsUser.getInt(1) == 0) {
                stmt.execute("INSERT INTO users VALUES ('admin1', 'admin123', 'ADMIN')");
                stmt.execute("INSERT INTO users VALUES ('bidder1', 'bidder123', 'CLIENT')");
                stmt.execute("INSERT INTO users VALUES ('seller1', 'seller123', 'CLIENT')");
            }

            ResultSet rsProd = stmt.executeQuery("SELECT COUNT(*) FROM products");
            if (rsProd.next() && rsProd.getInt(1) == 0) {
                // Thêm thời gian kết thúc mặc định cho các sản phẩm mẫu là 2 tiếng kể từ bây giờ
                long defaultEndTime = System.currentTimeMillis() + (2 * 60 * 60 * 1000);
                stmt.execute("INSERT INTO products (name, current_price, highest_bidder, end_time) VALUES ('Laptop Dell XPS 15', 1500.0, 'None', " + defaultEndTime + ")");
                stmt.execute("INSERT INTO products (name, current_price, highest_bidder, end_time) VALUES ('iPhone 15 Pro Max', 1200.0, 'None', " + defaultEndTime + ")");
                stmt.execute("INSERT INTO products (name, current_price, highest_bidder, end_time) VALUES ('iPad Pro M2', 800.0, 'None', " + defaultEndTime + ")");
            }

            System.out.println("[Database] Khởi tạo cơ sở dữ liệu SQLite thành công!");
        } catch (SQLException e) {
            System.err.println("[Database] Lỗi khi tạo bảng: " + e.getMessage());
        }
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL);
    }

    // Lớp chứa kết quả đặt giá có anti-sniping
    public static class BidResult {
        public boolean success;
        public boolean extended;
        public long newEndTime;

        public BidResult(boolean success, boolean extended, long newEndTime) {
            this.success = success;
            this.extended = extended;
            this.newEndTime = newEndTime;
        }
    }

    // =================== ĐẶT GIÁ ===================
    public static synchronized BidResult placeBid(int productId, String bidder, double amount) {
        long now = System.currentTimeMillis();
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            
            // 1. Kiểm tra giá hiện tại và thời gian kết thúc của sản phẩm
            String checkSql = "SELECT current_price, end_time FROM products WHERE id = ?";
            double currentPrice = -1;
            long endTime = 0;
            try (PreparedStatement ps = conn.prepareStatement(checkSql)) {
                ps.setInt(1, productId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        currentPrice = rs.getDouble("current_price");
                        endTime = rs.getLong("end_time");
                    } else {
                        conn.rollback();
                        return new BidResult(false, false, 0);
                    }
                }
            }

            // Kiểm tra xem phiên đấu giá đã kết thúc chưa
            if (endTime > 0 && now > endTime) {
                conn.rollback();
                return new BidResult(false, false, endTime);
            }

            // Kiểm tra xem giá mới có cao hơn giá hiện tại không
            if (amount <= currentPrice) {
                conn.rollback();
                return new BidResult(false, false, endTime);
            }

            // Logic Anti-sniping: nếu thời gian còn lại < 2 phút (120000 ms)
            boolean extended = false;
            long newEndTime = endTime;
            if (endTime > 0 && (endTime - now) < (2 * 60 * 1000)) {
                newEndTime = endTime + (3 * 60 * 1000); // Cộng thêm 3 phút
                extended = true;
                System.out.println("[Anti-Sniping] Gia hạn thêm 3 phút cho sản phẩm ID: " + productId);
            }

            // 2. Cập nhật thông tin giá, người đấu giá cao nhất và thời gian kết thúc mới vào database
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE products SET current_price=?, highest_bidder=?, end_time=? WHERE id=?")) {
                ps.setDouble(1, amount);
                ps.setString(2, bidder);
                ps.setLong(3, newEndTime);
                ps.setInt(4, productId);
                ps.executeUpdate();
            }

            // 3. Ghi lại lịch sử đặt giá vào bảng bids
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO bids (product_id, bidder, amount) VALUES (?,?,?)")) {
                ps.setInt(1, productId);
                ps.setString(2, bidder);
                ps.setDouble(3, amount);
                ps.executeUpdate();
            }

            conn.commit();
            return new BidResult(true, extended, newEndTime);
        } catch (SQLException e) {
            System.err.println("[Database] Lỗi đặt giá: " + e.getMessage());
            return new BidResult(false, false, 0);
        }
    }

    // =================== CHECKOUT / ĐẶT HÀNG ===================
    public static boolean createOrder(int productId, String buyer, String seller,
                                      double finalPrice, String address, String phone, String note) {
        String sql = "INSERT INTO orders (product_id, buyer_username, seller_username, final_price, address, phone, note) VALUES (?,?,?,?,?,?,?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            ps.setString(2, buyer);
            ps.setString(3, seller);
            ps.setDouble(4, finalPrice);
            ps.setString(5, address);
            ps.setString(6, phone);
            ps.setString(7, note);
            ps.executeUpdate();
            System.out.println("[Database] Tạo đơn hàng thành công cho buyer: " + buyer);
            return true;
        } catch (SQLException e) {
            System.err.println("[Database] Lỗi tạo đơn hàng: " + e.getMessage());
            return false;
        }
    }

    public static List<String[]> getOrdersBySeller(String seller) {
        List<String[]> list = new ArrayList<>();
        String sql = "SELECT o.id, p.name, o.buyer_username, o.final_price, o.address, o.phone, o.status, o.created_at " +
                     "FROM orders o JOIN products p ON o.product_id = p.id WHERE o.seller_username=? ORDER BY o.created_at DESC";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, seller);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new String[]{
                        rs.getString("id"), rs.getString("name"), rs.getString("buyer_username"),
                        String.valueOf(rs.getDouble("final_price")), rs.getString("address"),
                        rs.getString("phone"), rs.getString("status"), rs.getString("created_at")
                    });
                }
            }
        } catch (SQLException e) {
            System.err.println("[Database] Lỗi lấy đơn hàng seller: " + e.getMessage());
        }
        return list;
    }

    public static boolean updateOrderStatus(int orderId, String status) {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement("UPDATE orders SET status=? WHERE id=?")) {
            ps.setString(1, status); ps.setInt(2, orderId);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.err.println("[Database] Lỗi cập nhật trạng thái đơn: " + e.getMessage());
            return false;
        }
    }

    // =================== WATCHLIST ===================
    public static boolean addToWatchlist(String username, int productId) {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "INSERT OR IGNORE INTO watchlist (username, product_id) VALUES (?,?)")) {
            ps.setString(1, username); ps.setInt(2, productId);
            int rows = ps.executeUpdate();
            return rows > 0;
        } catch (SQLException e) {
            System.err.println("[Database] Lỗi thêm watchlist: " + e.getMessage());
            return false;
        }
    }

    public static boolean removeFromWatchlist(String username, int productId) {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "DELETE FROM watchlist WHERE username=? AND product_id=?")) {
            ps.setString(1, username); ps.setInt(2, productId);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.err.println("[Database] Lỗi xóa watchlist: " + e.getMessage());
            return false;
        }
    }

    public static List<String[]> getWatchlist(String username) {
        List<String[]> list = new ArrayList<>();
        String sql = "SELECT p.id, p.name, p.current_price, p.highest_bidder, w.added_at " +
                     "FROM watchlist w JOIN products p ON w.product_id = p.id WHERE w.username=? ORDER BY w.added_at DESC";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new String[]{
                        rs.getString("id"), rs.getString("name"),
                        String.valueOf(rs.getDouble("current_price")),
                        rs.getString("highest_bidder"), rs.getString("added_at")
                    });
                }
            }
        } catch (SQLException e) {
            System.err.println("[Database] Lỗi lấy watchlist: " + e.getMessage());
        }
        return list;
    }

    // =================== ADMIN THỐNG KÊ ===================
    public static int getTotalUsers()    { return queryCount("SELECT COUNT(*) FROM users"); }
    public static int getTotalProducts() { return queryCount("SELECT COUNT(*) FROM products"); }
    public static int getTotalBids()     { return queryCount("SELECT COUNT(*) FROM bids"); }
    public static int getTotalOrders()   { return queryCount("SELECT COUNT(*) FROM orders"); }

    public static double getTotalRevenue() {
        try (Connection conn = getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT SUM(final_price) FROM orders WHERE status='COMPLETED'")) {
            return rs.next() ? rs.getDouble(1) : 0.0;
        } catch (SQLException e) { return 0.0; }
    }

    public static List<String[]> getRecentBids(int limit) {
        List<String[]> list = new ArrayList<>();
        String sql = "SELECT b.bidder, p.name, b.amount, b.bid_time FROM bids b " +
                     "JOIN products p ON b.product_id = p.id ORDER BY b.bid_time DESC LIMIT ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new String[]{
                        rs.getString("bidder"), rs.getString("name"),
                        String.valueOf(rs.getDouble("amount")), rs.getString("bid_time")
                    });
                }
            }
        } catch (SQLException e) {
            System.err.println("[Database] Lỗi lấy recent bids: " + e.getMessage());
        }
        return list;
    }

    public static List<String[]> getAllProducts() {
        List<String[]> list = new ArrayList<>();
        try (Connection conn = getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, name, current_price, highest_bidder FROM products")) {
            while (rs.next()) {
                list.add(new String[]{
                    rs.getString("id"), rs.getString("name"),
                    String.valueOf(rs.getDouble("current_price")), rs.getString("highest_bidder")
                });
            }
        } catch (SQLException e) {
            System.err.println("[Database] Lỗi lấy products: " + e.getMessage());
        }
        return list;
    }

    private static int queryCount(String sql) {
        try (Connection conn = getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) { return 0; }
    }
}
