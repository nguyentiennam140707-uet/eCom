package com.build.ecom.server;

import java.sql.*;

public class DatabaseManager {
    private static final String DB_URL = "jdbc:sqlite:auction.db";

    static {
        // Tự động tải driver SQLite
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            System.err.println("Không tìm thấy Driver SQLite JDBC: " + e.getMessage());
        }

        // Tự động khởi tạo cấu trúc bảng nếu chưa tồn tại
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            
            // Tạo bảng người dùng (Users)
            stmt.execute("CREATE TABLE IF NOT EXISTS users (" +
                    "username TEXT PRIMARY KEY, " +
                    "password TEXT NOT NULL, " +
                    "role TEXT NOT NULL)");

            // Tạo bảng sản phẩm (Products)
            stmt.execute("CREATE TABLE IF NOT EXISTS products (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "name TEXT NOT NULL, " +
                    "current_price REAL NOT NULL, " +
                    "highest_bidder TEXT)");

            // Tạo bảng lịch sử đấu giá (Bids)
            stmt.execute("CREATE TABLE IF NOT EXISTS bids (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "product_id INTEGER, " +
                    "bidder TEXT, " +
                    "amount REAL, " +
                    "bid_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

            // Thêm một số tài khoản và sản phẩm mẫu nếu bảng trống
            ResultSet rsUser = stmt.executeQuery("SELECT COUNT(*) FROM users");
            if (rsUser.next() && rsUser.getInt(1) == 0) {
                stmt.execute("INSERT INTO users (username, password, role) VALUES ('admin1', 'admin123', 'ADMIN')");
                stmt.execute("INSERT INTO users (username, password, role) VALUES ('bidder1', 'bidder123', 'CLIENT')");
                stmt.execute("INSERT INTO users (username, password, role) VALUES ('seller1', 'seller123', 'CLIENT')");
            }

            ResultSet rsProd = stmt.executeQuery("SELECT COUNT(*) FROM products");
            if (rsProd.next() && rsProd.getInt(1) == 0) {
                stmt.execute("INSERT INTO products (name, current_price, highest_bidder) VALUES ('Laptop Dell XPS 15', 1500.0, 'None')");
                stmt.execute("INSERT INTO products (name, current_price, highest_bidder) VALUES ('iPhone 15 Pro Max', 1200.0, 'None')");
                stmt.execute("INSERT INTO products (name, current_price, highest_bidder) VALUES ('iPad Pro M2', 800.0, 'None')");
            }
            
            System.out.println("[Database] Khởi tạo cơ sở dữ liệu SQLite thành công!");
        } catch (SQLException e) {
            System.err.println("[Database] Lỗi khi tạo bảng: " + e.getMessage());
        }
    }

    // Kết nối tới CSDL SQLite
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL);
    }

    // Nghiệp vụ Đặt giá (Bid) đồng thời an toàn đa luồng (synchronized) sử dụng Database Transaction
    public static synchronized boolean placeBid(int productId, String bidder, double amount) {
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false); // Bật giao dịch (Transaction)

            // 1. Kiểm tra giá hiện tại của sản phẩm
            String checkSql = "SELECT current_price FROM products WHERE id = ?";
            double currentPrice = -1;
            try (PreparedStatement checkStmt = conn.prepareStatement(checkSql)) {
                checkStmt.setInt(1, productId);
                try (ResultSet rs = checkStmt.executeQuery()) {
                    if (rs.next()) {
                        currentPrice = rs.getDouble("current_price");
                    } else {
                        conn.rollback();
                        return false; // Sản phẩm không tồn tại
                    }
                }
            }

            // Kiểm tra xem giá mới có cao hơn giá hiện tại không
            if (amount <= currentPrice) {
                conn.rollback();
                return false; // Giá đấu không hợp lệ
            }

            // 2. Cập nhật giá mới và người đặt giá cao nhất cho sản phẩm
            String updateSql = "UPDATE products SET current_price = ?, highest_bidder = ? WHERE id = ?";
            try (PreparedStatement updateStmt = conn.prepareStatement(updateSql)) {
                updateStmt.setDouble(1, amount);
                updateStmt.setString(2, bidder);
                updateStmt.setInt(3, productId);
                updateStmt.executeUpdate();
            }

            // 3. Ghi lại lịch sử đặt giá vào bảng bids
            String logSql = "INSERT INTO bids (product_id, bidder, amount) VALUES (?, ?, ?)";
            try (PreparedStatement logStmt = conn.prepareStatement(logSql)) {
                logStmt.setInt(1, productId);
                logStmt.setString(2, bidder);
                logStmt.setDouble(3, amount);
                logStmt.executeUpdate();
            }

            conn.commit(); // Thành công, hoàn tất giao dịch
            System.out.println("[Database] Đặt giá thành công! Sản phẩm ID: " + productId + " | Giá mới: " + amount + " | Người đặt: " + bidder);
            return true;
        } catch (SQLException e) {
            System.err.println("[Database] Lỗi khi xử lý đặt giá: " + e.getMessage());
            return false;
        }
    }
}
