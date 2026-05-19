package com.build.ecom.server.handler;

import com.build.ecom.common.dto.Request;
import com.build.ecom.common.dto.Response;
import com.build.ecom.server.database.DatabaseManager;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Xử lý các request liên quan đến Product.
 */
public class ProductHandler {

    /**
     * GET_PRODUCTS: lấy danh sách tất cả sản phẩm.
     */
    public Response getAllProducts(Request request) {
        String sql = """
            SELECT p.*, u.name as seller_name
            FROM products p
            JOIN users u ON p.seller_id = u.id
            ORDER BY p.created_at DESC
        """;
        try (Connection conn = DatabaseManager.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            List<Map<String, Object>> products = new ArrayList<>();
            while (rs.next()) {
                products.add(mapProduct(rs));
            }
            return Response.ok("Products retrieved", products);

        } catch (SQLException e) {
            return Response.error("Database error: " + e.getMessage());
        }
    }

    /**
     * CREATE_PRODUCT: tạo sản phẩm mới.
     */
    public Response createProduct(Request request) {
        Map<String, Object> data = request.getData();
        String name = (String) data.get("name");
        String description = (String) data.get("description");
        String category = (String) data.get("category");
        String condition = (String) data.get("condition");
        String imagePath = (String) data.get("imagePath");
        int sellerId = ((Number) data.get("sellerId")).intValue();

        if (name == null || name.isBlank()) {
            return Response.error("Product name is required");
        }

        String sql = "INSERT INTO products (name, description, category, condition, image_path, seller_id) VALUES (?,?,?,?,?,?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, name);
            ps.setString(2, description);
            ps.setString(3, category);
            ps.setString(4, condition);
            ps.setString(5, imagePath);
            ps.setInt(6, sellerId);
            ps.executeUpdate();

            ResultSet keys = ps.getGeneratedKeys();
            int productId = keys.next() ? keys.getInt(1) : -1;

            return Response.ok("Product created", Map.of("productId", productId));

        } catch (SQLException e) {
            return Response.error("Database error: " + e.getMessage());
        }
    }

    // ── Helper ──
    private Map<String, Object> mapProduct(ResultSet rs) throws SQLException {
        String sellerName = "";
        try { sellerName = rs.getString("seller_name"); } catch (Exception ignored) {}

        String createdAt = "";
        try { createdAt = rs.getString("created_at"); } catch (Exception ignored) {}

        return Map.of(
                "id", rs.getInt("id"),
                "name", rs.getString("name"),
                "description", rs.getString("description") != null ? rs.getString("description") : "",
                "category", rs.getString("category") != null ? rs.getString("category") : "",
                "condition", rs.getString("condition") != null ? rs.getString("condition") : "",
                "imagePath", rs.getString("image_path") != null ? rs.getString("image_path") : "",
                "sellerId", rs.getInt("seller_id"),
                "sellerName", sellerName,
                "createdAt", createdAt
        );
    }
}