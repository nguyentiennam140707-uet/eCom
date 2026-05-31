package com.build.ecom.Services;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseService {

    private static final String DB_URL = "jdbc:sqlite:ecom.db";

    public static Connection getConnection() throws SQLException {
        Connection conn = DriverManager.getConnection(DB_URL);
        // Enable WAL mode for better concurrency
        try (Statement st = conn.createStatement()) {
            st.execute("PRAGMA journal_mode=WAL;");
            st.execute("PRAGMA foreign_keys=ON;");
        }
        return conn;
    }

    /**
     * Creates all tables if they don't exist.
     */
    public static void initializeDatabase() {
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

            // Auto-bids table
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

            // Wallets cho users mẫu
            st.execute("""
                INSERT OR IGNORE INTO wallets (user_id, balance)
                SELECT id, 10000000 FROM users WHERE email = 'seller@ecom.vn'
            """);
            st.execute("""
                INSERT OR IGNORE INTO wallets (user_id, balance)
                SELECT id, 10000000 FROM users WHERE email = 'bidder@ecom.vn'
            """);

            // Products mẫu (seller_id = seller)
            st.execute("""
                INSERT OR IGNORE INTO products (id, name, description, category, condition, seller_id)
                SELECT 1, 'iPhone 15 Pro Max 256GB', 'Điện thoại Apple iPhone 15 Pro Max, màu Titan Tự Nhiên, mới 100%', 'Điện thoại', 'Mới', id
                FROM users WHERE email = 'seller@ecom.vn'
            """);
            st.execute("""
                INSERT OR IGNORE INTO products (id, name, description, category, condition, seller_id)
                SELECT 2, 'MacBook Pro M3 14 inch', 'Laptop Apple MacBook Pro M3, 16GB RAM, 512GB SSD, mới 99%', 'Laptop', 'Như mới', id
                FROM users WHERE email = 'seller@ecom.vn'
            """);
            st.execute("""
                INSERT OR IGNORE INTO products (id, name, description, category, condition, seller_id)
                SELECT 3, 'Samsung Galaxy S24 Ultra', 'Điện thoại Samsung Galaxy S24 Ultra 256GB, màu Đen, mới 100%', 'Điện thoại', 'Mới', id
                FROM users WHERE email = 'seller@ecom.vn'
            """);
            st.execute("""
                INSERT OR IGNORE INTO products (id, name, description, category, condition, seller_id)
                SELECT 4, 'iPad Air M2 11 inch', 'Máy tính bảng Apple iPad Air M2, 128GB, WiFi, mới 100%', 'Máy tính bảng', 'Mới', id
                FROM users WHERE email = 'seller@ecom.vn'
            """);
            st.execute("""
                INSERT OR IGNORE INTO products (id, name, description, category, condition, seller_id)
                SELECT 5, 'AirPods Pro 2', 'Tai nghe Apple AirPods Pro 2 với USB-C, mới 100%', 'Phụ kiện', 'Mới', id
                FROM users WHERE email = 'seller@ecom.vn'
            """);

            // Auctions mẫu ACTIVE
            st.execute("""
                INSERT OR IGNORE INTO auctions (id, product_id, seller_id, starting_price, current_price, min_increment, buy_now_price, start_time, end_time, status)
                SELECT 1, 1, id, 25000000, 25000000, 500000, 35000000, datetime('now','localtime'), datetime('now','+3 days','localtime'), 'ACTIVE'
                FROM users WHERE email = 'seller@ecom.vn'
            """);
            st.execute("""
                INSERT OR IGNORE INTO auctions (id, product_id, seller_id, starting_price, current_price, min_increment, buy_now_price, start_time, end_time, status)
                SELECT 2, 2, id, 30000000, 30000000, 1000000, 42000000, datetime('now','localtime'), datetime('now','+5 days','localtime'), 'ACTIVE'
                FROM users WHERE email = 'seller@ecom.vn'
            """);
            st.execute("""
                INSERT OR IGNORE INTO auctions (id, product_id, seller_id, starting_price, current_price, min_increment, buy_now_price, start_time, end_time, status)
                SELECT 3, 3, id, 20000000, 20000000, 500000, 28000000, datetime('now','localtime'), datetime('now','+4 days','localtime'), 'ACTIVE'
                FROM users WHERE email = 'seller@ecom.vn'
            """);

            // Auctions mẫu đã SOLD (đấu giá thành công)
            st.execute("""
                INSERT OR IGNORE INTO auctions (id, product_id, seller_id, starting_price, current_price, min_increment, buy_now_price, start_time, end_time, status, winner_id, bid_count)
                SELECT 4, 4, s.id, 12000000, 15000000, 300000, 18000000, datetime('now','-7 days','localtime'), datetime('now','-1 days','localtime'), 'SOLD', w.id, 5
                FROM users s JOIN users w ON s.email = 'seller@ecom.vn' AND w.email = 'bidder@ecom.vn'
            """);
            st.execute("""
                INSERT OR IGNORE INTO auctions (id, product_id, seller_id, starting_price, current_price, min_increment, buy_now_price, start_time, end_time, status, winner_id, bid_count)
                SELECT 5, 5, s.id, 4000000, 5500000, 200000, 6500000, datetime('now','-5 days','localtime'), datetime('now','-1 days','localtime'), 'SOLD', w.id, 3
                FROM users s JOIN users w ON s.email = 'seller@ecom.vn' AND w.email = 'bidder@ecom.vn'
            """);

            // Orders cho các auction đã SOLD
            st.execute("""
                INSERT OR IGNORE INTO orders (id, auction_id, buyer_id, seller_id, final_price, status)
                SELECT 1, 4, b.id, s.id, 15000000, 'DELIVERED'
                FROM users s JOIN users b ON s.email = 'seller@ecom.vn' AND b.email = 'bidder@ecom.vn'
            """);
            st.execute("""
                INSERT OR IGNORE INTO orders (id, auction_id, buyer_id, seller_id, final_price, status)
                SELECT 2, 5, b.id, s.id, 5500000, 'PENDING'
                FROM users s JOIN users b ON s.email = 'seller@ecom.vn' AND b.email = 'bidder@ecom.vn'
            """);



            System.out.println("✅ Seed data inserted successfully.");
            System.out.println("✅ Database initialized successfully.");

        } catch (SQLException e) {
            System.err.println("❌ Database initialization failed: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public static void close() {
        // No longer needed, connections are closed locally
    }
}
