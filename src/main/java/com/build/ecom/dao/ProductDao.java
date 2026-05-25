package com.build.ecom.dao;

import com.build.ecom.Models.Seller.Product;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO cho bảng products.
 * Chứa toàn bộ câu lệnh SQL thao tác với bảng products.
 * Nhận Connection từ bên ngoài để hỗ trợ quản lý transaction linh hoạt.
 */
public class ProductDao {

    /**
     * Lấy danh sách tất cả sản phẩm kèm tên người bán, sắp xếp mới nhất trước.
     */
    public List<Product> getAllProducts(Connection conn) throws SQLException {
        List<Product> list = new ArrayList<>();
        String sql = """
            SELECT p.*, u.name as seller_name
            FROM products p
            JOIN users u ON p.seller_id = u.id
            ORDER BY p.created_at DESC
        """;
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapProduct(rs));
        }
        return list;
    }

    /**
     * Chèn sản phẩm mới vào DB.
     * @return ID tự sinh của sản phẩm vừa tạo, hoặc -1 nếu thất bại.
     */
    public int createProduct(Connection conn, Product p) throws SQLException {
        String sql = "INSERT INTO products (name, description, category, condition, image_path, seller_id) VALUES (?,?,?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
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

    /**
     * Chèn sản phẩm mới từ các tham số rời (dùng cho Server Handler).
     * @return ID tự sinh của sản phẩm vừa tạo, hoặc -1 nếu thất bại.
     */
    public int createProduct(Connection conn, String name, String description,
                              String category, String condition, String imagePath,
                              int sellerId) throws SQLException {
        String sql = "INSERT INTO products (name, description, category, condition, image_path, seller_id) VALUES (?,?,?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setString(2, description);
            ps.setString(3, category);
            ps.setString(4, condition);
            ps.setString(5, imagePath);
            ps.setInt(6, sellerId);
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            return keys.next() ? keys.getInt(1) : -1;
        }
    }

    /**
     * Lấy tổng số sản phẩm trong hệ thống.
     */
    public int getProductCount(Connection conn) throws SQLException {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM products")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    // ── Mapper: ResultSet → Product object ───────────────────────────────────

    public Product mapProduct(ResultSet rs) throws SQLException {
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
}
