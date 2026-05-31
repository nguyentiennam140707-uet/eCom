package com.build.ecom.Services;

import com.build.ecom.Models.Seller.Auction;
import com.build.ecom.Models.Seller.Product;
import com.build.ecom.Services.Interfaces.IProductService;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class LocalProductService implements IProductService {

    // ---- PRODUCTS ----

    @Override
    public List<Product> getAllProducts() throws SQLException {
        List<Product> list = new ArrayList<>();
        String sql = """
            SELECT p.*, u.name as seller_name
            FROM products p
            JOIN users u ON p.seller_id = u.id
            ORDER BY p.created_at DESC
        """;
        try (Connection conn = DatabaseService.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapProduct(rs));
        }
        return list;
    }

    @Override
    public int createProduct(Product p) throws SQLException {
        String sql = "INSERT INTO products (name, description, category, condition, image_path, seller_id) VALUES (?,?,?,?,?,?)";
        try (Connection conn = DatabaseService.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, p.getName());
            ps.setString(2, p.getDescription());
            ps.setString(3, p.getCategory());
            ps.setString(4, p.getCondition());
            ps.setString(5, p.getImagePath());
            ps.setInt(6, p.getSellerId());
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            return keys.next() ? keys.getInt(1) : -1;
        }
    }

    @Override
    public int getProductCount() throws SQLException {
        try (Connection conn = DatabaseService.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM products")) {
            return rs.getInt(1);
        }
    }

    // ---- AUCTIONS ----

    /**
     * Get active auctions — includes real bid count from DB.
     */
    @Override
    public List<Auction> getActiveAuctions() throws SQLException {
        List<Auction> list = new ArrayList<>();
        String sql = """
            SELECT a.*,
                   p.name     AS product_name,
                   p.category AS category,
                   p.image_path AS image_path,
                   u.name     AS seller_name,
                   COUNT(b.id) AS bid_count
            FROM auctions a
            JOIN products p ON a.product_id = p.id
            JOIN users    u ON a.seller_id  = u.id
            LEFT JOIN bids b ON b.auction_id = a.id
            WHERE a.status='ACTIVE' AND a.end_time > datetime('now','localtime')
            GROUP BY a.id
            ORDER BY a.end_time ASC
        """;
        try (Connection conn = DatabaseService.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapAuction(rs));
        }
        return list;
    }

    @Override
    public List<Auction> getAuctionsBySellerAndStatus(int sellerId, String status) throws SQLException {
        List<Auction> list = new ArrayList<>();
        String sql = """
            SELECT a.*,
                   p.name     AS product_name,
                   p.category AS category,
                   p.image_path AS image_path,
                   u.name     AS seller_name,
                   COUNT(b.id) AS bid_count
            FROM auctions a
            JOIN products p ON a.product_id = p.id
            JOIN users    u ON a.seller_id  = u.id
            LEFT JOIN bids b ON b.auction_id = a.id
            WHERE a.seller_id=?
        """;
        if (status != null && !status.equalsIgnoreCase("ALL")) {
            sql += " AND a.status='" + status.toUpperCase() + "'";
        }
        sql += " GROUP BY a.id ORDER BY a.created_at DESC";

        try (Connection conn = DatabaseService.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, sellerId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(mapAuction(rs));
        }
        return list;
    }

    @Override
    public List<Auction> getAllAuctions() throws SQLException {
        List<Auction> list = new ArrayList<>();
        String sql = """
            SELECT a.*,
                   p.name     AS product_name,
                   p.category AS category,
                   p.image_path AS image_path,
                   u.name     AS seller_name,
                   COUNT(b.id) AS bid_count
            FROM auctions a
            JOIN products p ON a.product_id = p.id
            JOIN users    u ON a.seller_id  = u.id
            LEFT JOIN bids b ON b.auction_id = a.id
            GROUP BY a.id
            ORDER BY a.created_at DESC
        """;
        try (Connection conn = DatabaseService.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapAuction(rs));
        }
        return list;
    }

    @Override
    public int createAuction(Auction a) throws SQLException {
        String sql = """
            INSERT INTO auctions (product_id, seller_id, starting_price, current_price,
                min_increment, buy_now_price, start_time, end_time)
            VALUES (?,?,?,?,?,?,?,?)
        """;
        try (Connection conn = DatabaseService.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, a.getProductId());
            ps.setInt(2, a.getSellerId());
            ps.setDouble(3, a.getStartingPrice());
            ps.setDouble(4, a.getStartingPrice());
            ps.setDouble(5, a.getMinBidIncrement());
            ps.setDouble(6, a.getBuyNowPrice());
            ps.setString(7, a.getStartTime().toString());
            ps.setString(8, a.getEndTime().toString());
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            return keys.next() ? keys.getInt(1) : -1;
        }
    }

    @Override
    public int getAuctionCount() throws SQLException {
        try (Connection conn = DatabaseService.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM auctions")) {
            return rs.getInt(1);
        }
    }

    @Override
    public double getTotalRevenue() throws SQLException {
        try (Connection conn = DatabaseService.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COALESCE(SUM(current_price),0) FROM auctions WHERE status='SOLD'")) {
            return rs.getDouble(1);
        }
    }

    /**
     * Lookup single auction by ID (for detail view).
     */
    @Override
    public Auction getAuctionById(int auctionId) throws SQLException {
        String sql = """
            SELECT a.*,
                   p.name     AS product_name,
                   p.category AS category,
                   p.image_path AS image_path,
                   u.name     AS seller_name,
                   COUNT(b.id) AS bid_count
            FROM auctions a
            JOIN products p ON a.product_id = p.id
            JOIN users    u ON a.seller_id  = u.id
            LEFT JOIN bids b ON b.auction_id = a.id
            WHERE a.id = ?
            GROUP BY a.id
        """;
        try (Connection conn = DatabaseService.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, auctionId);
            ResultSet rs = ps.executeQuery();
            return rs.next() ? mapAuction(rs) : null;
        }
    }

    // ---- PRIVATE MAPPERS ----

    private Product mapProduct(ResultSet rs) throws SQLException {
        Product p = new Product();
        p.setId(rs.getInt("id"));
        p.setName(rs.getString("name"));
        p.setDescription(rs.getString("description"));
        p.setCategory(rs.getString("category"));
        p.setCondition(rs.getString("condition"));
        p.setImagePath(rs.getString("image_path"));
        p.setSellerId(rs.getInt("seller_id"));
        try { p.setSellerName(rs.getString("seller_name")); } catch (Exception ignored) {}
        return p;
    }

    private Auction mapAuction(ResultSet rs) throws SQLException {
        Auction a = new Auction();
        a.setId(rs.getInt("id"));
        a.setProductId(rs.getInt("product_id"));
        a.setProductName(rs.getString("product_name"));
        a.setCategory(rs.getString("category"));
        a.setSellerId(rs.getInt("seller_id"));
        a.setSellerName(rs.getString("seller_name"));
        a.setStartingPrice(rs.getDouble("starting_price"));
        a.setCurrentPrice(rs.getDouble("current_price"));
        a.setMinBidIncrement(rs.getDouble("min_increment"));
        a.setBuyNowPrice(rs.getDouble("buy_now_price"));
        a.setStatus(rs.getString("status"));
        try { a.setImagePath(rs.getString("image_path")); } catch (Exception ignored) {}
        // Winner ID
        try {
            int wid = rs.getInt("winner_id");
            a.setWinnerId(rs.wasNull() ? null : wid);
        } catch (Exception ignored) {}
        // Bid count — safe fallback if column missing
        try { a.setBidCount(rs.getInt("bid_count")); } catch (Exception ignored) {}
        String startStr = rs.getString("start_time");
        String endStr   = rs.getString("end_time");
        if (startStr != null) a.setStartTime(LocalDateTime.parse(startStr.replace(" ", "T")));
        if (endStr   != null) a.setEndTime(LocalDateTime.parse(endStr.replace(" ", "T")));
        return a;
    }
}
