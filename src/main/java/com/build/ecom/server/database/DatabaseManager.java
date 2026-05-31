package com.build.ecom.server.database;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Server-side database manager.
 * Chỉ SERVER mới truy cập database – client không truy cập trực tiếp.
 */
public class DatabaseManager {

    private static final String DB_URL = "jdbc:sqlite:ecom.db";

    public static Connection getConnection() throws SQLException {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            throw new SQLException("SQLite JDBC driver not found", e);
        }
        Connection conn = DriverManager.getConnection(DB_URL);
        try (Statement st = conn.createStatement()) {
            st.execute("PRAGMA journal_mode=WAL;");
            st.execute("PRAGMA foreign_keys=ON;");
            st.execute("PRAGMA busy_timeout=5000;"); // Chờ tối đa 5s khi DB bị lock (concurrent writes)
        }
        return conn;
    }

    /**
     * Khởi tạo tất cả bảng nếu chưa tồn tại.
     */
    public static void initialize() {
        try (Connection conn = getConnection();
             Statement st = conn.createStatement()) {

            // Users table
            st.execute("""
                CREATE TABLE IF NOT EXISTS users (
                    id          INTEGER PRIMARY KEY AUTOINCREMENT,
                    name        TEXT NOT NULL,
                    email       TEXT UNIQUE NOT NULL,
                    password    TEXT NOT NULL,
                    role        TEXT NOT NULL DEFAULT 'BIDDER',
                    status      TEXT NOT NULL DEFAULT 'ACTIVE',
                    created_at  TEXT DEFAULT (datetime('now','localtime'))
                )
            """);

            // Products table
            st.execute("""
                CREATE TABLE IF NOT EXISTS products (
                    id          INTEGER PRIMARY KEY AUTOINCREMENT,
                    name        TEXT NOT NULL,
                    description TEXT,
                    category    TEXT,
                    condition   TEXT,
                    image_path  TEXT,
                    seller_id   INTEGER REFERENCES users(id),
                    created_at  TEXT DEFAULT (datetime('now','localtime'))
                )
            """);

            // Auctions table
            st.execute("""
                CREATE TABLE IF NOT EXISTS auctions (
                    id              INTEGER PRIMARY KEY AUTOINCREMENT,
                    product_id      INTEGER REFERENCES products(id),
                    seller_id       INTEGER REFERENCES users(id),
                    starting_price  REAL NOT NULL,
                    current_price   REAL NOT NULL,
                    min_increment   REAL DEFAULT 0,
                    buy_now_price   REAL DEFAULT 0,
                    start_time      TEXT NOT NULL,
                    end_time        TEXT NOT NULL,
                    status          TEXT DEFAULT 'ACTIVE',
                    winner_id       INTEGER REFERENCES users(id),
                    bid_count       INTEGER DEFAULT 0,
                    created_at      TEXT DEFAULT (datetime('now','localtime'))
                )
            """);

            // Bids table
            st.execute("""
                CREATE TABLE IF NOT EXISTS bids (
                    id          INTEGER PRIMARY KEY AUTOINCREMENT,
                    auction_id  INTEGER REFERENCES auctions(id),
                    bidder_id   INTEGER REFERENCES users(id),
                    bidder_name TEXT,
                    amount      REAL NOT NULL,
                    is_winning  INTEGER DEFAULT 0,
                    bid_time    TEXT DEFAULT (datetime('now','localtime'))
                )
            """);

            // Orders table
            st.execute("""
                CREATE TABLE IF NOT EXISTS orders (
                    id              INTEGER PRIMARY KEY AUTOINCREMENT,
                    auction_id      INTEGER REFERENCES auctions(id),
                    buyer_id        INTEGER REFERENCES users(id),
                    seller_id       INTEGER REFERENCES users(id),
                    final_price     REAL NOT NULL,
                    payment_method  TEXT,
                    address         TEXT,
                    note            TEXT,
                    status          TEXT DEFAULT 'PENDING',
                    created_at      TEXT DEFAULT (datetime('now','localtime'))
                )
            """);

            // Auto-bids table (nâng cao)
            st.execute("""
                CREATE TABLE IF NOT EXISTS auto_bids (
                    id              INTEGER PRIMARY KEY AUTOINCREMENT,
                    auction_id      INTEGER REFERENCES auctions(id),
                    bidder_id       INTEGER REFERENCES users(id),
                    max_bid         REAL NOT NULL,
                    increment       REAL NOT NULL DEFAULT 1,
                    registered_at   TEXT DEFAULT (datetime('now','localtime'))
                )
            """);

            // Wallets table
            st.execute("""
                CREATE TABLE IF NOT EXISTS wallets (
                    id          INTEGER PRIMARY KEY AUTOINCREMENT,
                    user_id     INTEGER UNIQUE REFERENCES users(id),
                    balance     REAL NOT NULL DEFAULT 0,
                    created_at  TEXT DEFAULT (datetime('now','localtime'))
                )
            """);

            // Wallet transactions table
            st.execute("""
                CREATE TABLE IF NOT EXISTS wallet_transactions (
                    id          INTEGER PRIMARY KEY AUTOINCREMENT,
                    user_id     INTEGER REFERENCES users(id),
                    type        TEXT NOT NULL,
                    amount      REAL NOT NULL,
                    description TEXT,
                    created_at  TEXT DEFAULT (datetime('now','localtime'))
                )
            """);

            // Insert default admin if not exists
            st.execute("""
                INSERT OR IGNORE INTO users (name, email, password, role, status)
                VALUES ('Administrator', 'admin@ecom.vn', 'admin123', 'ADMIN', 'ACTIVE')
            """);

            // Migration: thêm cột thiếu cho database cũ
            try {
                st.execute("ALTER TABLE bids ADD COLUMN bidder_name TEXT");
            } catch (SQLException ignored) { /* column already exists */ }
            try {
                st.execute("ALTER TABLE bids ADD COLUMN is_winning INTEGER DEFAULT 0");
            } catch (SQLException ignored) { /* column already exists */ }
            try {
                st.execute("ALTER TABLE auctions ADD COLUMN bid_count INTEGER DEFAULT 0");
            } catch (SQLException ignored) { /* column already exists */ }

            // ══════════════════════════════════════════════════════════════
            // SEED DATA - Dữ liệu mẫu (chỉ insert nếu chưa có)
            // ══════════════════════════════════════════════════════════════

            // Users mẫu
            st.execute("""
                INSERT OR IGNORE INTO users (name, email, password, role, status)
                VALUES ('Người Bán', 'seller@ecom.vn', '123456', 'SELLER', 'ACTIVE')
            """);
            st.execute("""
                INSERT OR IGNORE INTO users (name, email, password, role, status)
                VALUES ('Người Mua', 'bidder@ecom.vn', '123456', 'BIDDER', 'ACTIVE')
            """);

            // Wallets cho users mẫu (seller=ID 2, bidder=ID 3)
            st.execute("""
                INSERT OR IGNORE INTO wallets (user_id, balance)
                VALUES (2, 10000000)
            """);
            st.execute("""
                INSERT OR IGNORE INTO wallets (user_id, balance)
                VALUES (3, 10000000)
            """);

            // Products mẫu (seller_id=2)
            st.execute("""
                INSERT OR IGNORE INTO products (id, name, description, category, condition, seller_id)
                VALUES (1, 'iPhone 15 Pro Max 256GB', 'Điện thoại Apple iPhone 15 Pro Max, màu Titan Tự Nhiên, mới 100%', 'Điện thoại', 'Mới', 2)
            """);
            st.execute("""
                INSERT OR IGNORE INTO products (id, name, description, category, condition, seller_id)
                VALUES (2, 'MacBook Pro M3 14 inch', 'Laptop Apple MacBook Pro M3, 16GB RAM, 512GB SSD, mới 99%', 'Laptop', 'Như mới', 2)
            """);
            st.execute("""
                INSERT OR IGNORE INTO products (id, name, description, category, condition, seller_id)
                VALUES (3, 'Samsung Galaxy S24 Ultra', 'Điện thoại Samsung Galaxy S24 Ultra 256GB, màu Đen, mới 100%', 'Điện thoại', 'Mới', 2)
            """);
            st.execute("""
                INSERT OR IGNORE INTO products (id, name, description, category, condition, seller_id)
                VALUES (4, 'iPad Air M2 11 inch', 'Máy tính bảng Apple iPad Air M2, 128GB, WiFi, mới 100%', 'Máy tính bảng', 'Mới', 2)
            """);
            st.execute("""
                INSERT OR IGNORE INTO products (id, name, description, category, condition, seller_id)
                VALUES (5, 'AirPods Pro 2', 'Tai nghe Apple AirPods Pro 2 với USB-C, mới 100%', 'Phụ kiện', 'Mới', 2)
            """);

            // Auctions mẫu ACTIVE (kết thúc 3-7 ngày tới)
            st.execute("""
                INSERT OR IGNORE INTO auctions (id, product_id, seller_id, starting_price, current_price, min_increment, buy_now_price, start_time, end_time, status)
                VALUES (1, 1, 2, 25000000, 25000000, 500000, 35000000, datetime('now','localtime'), datetime('now','+3 days','localtime'), 'ACTIVE')
            """);
            st.execute("""
                INSERT OR IGNORE INTO auctions (id, product_id, seller_id, starting_price, current_price, min_increment, buy_now_price, start_time, end_time, status)
                VALUES (2, 2, 2, 30000000, 30000000, 1000000, 42000000, datetime('now','localtime'), datetime('now','+5 days','localtime'), 'ACTIVE')
            """);
            st.execute("""
                INSERT OR IGNORE INTO auctions (id, product_id, seller_id, starting_price, current_price, min_increment, buy_now_price, start_time, end_time, status)
                VALUES (3, 3, 2, 20000000, 20000000, 500000, 28000000, datetime('now','localtime'), datetime('now','+4 days','localtime'), 'ACTIVE')
            """);

            // Auctions mẫu đã SOLD (đấu giá thành công, có winner)
            st.execute("""
                INSERT OR IGNORE INTO auctions (id, product_id, seller_id, starting_price, current_price, min_increment, buy_now_price, start_time, end_time, status, winner_id, bid_count)
                VALUES (4, 4, 2, 12000000, 15000000, 300000, 18000000, datetime('now','-7 days','localtime'), datetime('now','-1 days','localtime'), 'SOLD', 3, 5)
            """);
            st.execute("""
                INSERT OR IGNORE INTO auctions (id, product_id, seller_id, starting_price, current_price, min_increment, buy_now_price, start_time, end_time, status, winner_id, bid_count)
                VALUES (5, 5, 2, 4000000, 5500000, 200000, 6500000, datetime('now','-5 days','localtime'), datetime('now','-1 days','localtime'), 'SOLD', 3, 3)
            """);

            // Orders cho các auction đã SOLD
            st.execute("""
                INSERT OR IGNORE INTO orders (id, auction_id, buyer_id, seller_id, final_price, status)
                VALUES (1, 4, 3, 2, 15000000, 'DELIVERED')
            """);
            st.execute("""
                INSERT OR IGNORE INTO orders (id, auction_id, buyer_id, seller_id, final_price, status)
                VALUES (2, 5, 3, 2, 5500000, 'PENDING')
            """);

            System.out.println("[DB] Seed data inserted successfully.");
            System.out.println("[DB] All tables initialized successfully.");

        } catch (SQLException e) {
            System.err.println("[DB] Initialization failed: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public static void close() {
        // Connections are closed locally per query
    }

    /**
     * Helper: convert ResultSet to List of Map (generic).
     */
    public static List<Map<String, Object>> resultSetToList(ResultSet rs) throws SQLException {
        List<Map<String, Object>> list = new ArrayList<>();
        ResultSetMetaData meta = rs.getMetaData();
        int colCount = meta.getColumnCount();

        while (rs.next()) {
            Map<String, Object> row = new HashMap<>();
            for (int i = 1; i <= colCount; i++) {
                row.put(meta.getColumnLabel(i), rs.getObject(i));
            }
            list.add(row);
        }
        return list;
    }
}