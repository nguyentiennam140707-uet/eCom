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

            // System config table
            st.execute("""
                CREATE TABLE IF NOT EXISTS system_config (
                    key_name     TEXT PRIMARY KEY,
                    value        TEXT
                )
            """);

            st.execute("INSERT OR IGNORE INTO system_config (key_name, value) VALUES ('maintenance_enabled', 'false')");
            st.execute("INSERT OR IGNORE INTO system_config (key_name, value) VALUES ('maintenance_end_time', '')");
            st.execute("INSERT OR IGNORE INTO system_config (key_name, value) VALUES ('app_name', 'eCom Auction')");
            st.execute("INSERT OR IGNORE INTO system_config (key_name, value) VALUES ('server_port', '9999')");
            st.execute("INSERT OR IGNORE INTO system_config (key_name, value) VALUES ('commission_rate', '5%')");

            // Insert default admin if not exists
            st.execute("""
                INSERT OR IGNORE INTO users (name, email, password, role, status)
                VALUES ('Administrator', 'admin@ecom.vn', 'admin123', 'ADMIN', 'ACTIVE')
            """);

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
