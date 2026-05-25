package com.build.ecom.dao;

import com.build.ecom.Models.Admin;
import com.build.ecom.Models.Bidder.Bidder;
import com.build.ecom.Models.Role;
import com.build.ecom.Models.Seller.Seller;
import com.build.ecom.Models.Status;
import com.build.ecom.Models.User;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO cho bảng users.
 * Chứa toàn bộ câu lệnh SQL thao tác với bảng users.
 * Nhận Connection từ bên ngoài để hỗ trợ quản lý transaction linh hoạt.
 */
public class UserDao {

    /**
     * Xác thực đăng nhập dựa trên email, password, role và status='ACTIVE'.
     * @return đối tượng User (Admin/Seller/Bidder) hoặc null nếu không tìm thấy.
     */
    public User login(Connection conn, String email, String password, String role) throws SQLException {
        String sql = "SELECT * FROM users WHERE email=? AND password=? AND role=? AND status='ACTIVE'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setString(2, password);
            ps.setString(3, role.toUpperCase());
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return mapUser(rs);
            }
        }
        return null;
    }

    /**
     * Đăng ký tài khoản mới.
     * @return true nếu thêm thành công.
     * @throws SQLException với mã lỗi 19 nếu email đã tồn tại (UNIQUE constraint).
     */
    public boolean register(Connection conn, String name, String email, String password, String role) throws SQLException {
        String sql = "INSERT INTO users (name, email, password, role) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, email);
            ps.setString(3, password);
            ps.setString(4, role.toUpperCase());
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Lấy danh sách tất cả user sắp xếp theo thời gian tạo mới nhất.
     */
    public List<User> getAllUsers(Connection conn) throws SQLException {
        List<User> users = new ArrayList<>();
        String sql = "SELECT * FROM users ORDER BY created_at DESC";
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                users.add(mapUser(rs));
            }
        }
        return users;
    }

    /**
     * Cập nhật trạng thái (ACTIVE/BANNED) của user theo ID.
     */
    public boolean updateUserStatus(Connection conn, int userId, String status) throws SQLException {
        String sql = "UPDATE users SET status=? WHERE id=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Xóa user khỏi hệ thống theo ID.
     */
    public boolean deleteUser(Connection conn, int userId) throws SQLException {
        String sql = "DELETE FROM users WHERE id=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Lấy tổng số lượng user trong hệ thống.
     */
    public int getUserCount(Connection conn) throws SQLException {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM users")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    // ── Mapper: ResultSet → User object ──────────────────────────────────────

    /**
     * Ánh xạ một dòng ResultSet thành đối tượng User đa hình (Admin/Seller/Bidder).
     */
    public User mapUser(ResultSet rs) throws SQLException {
        Role role = Role.fromString(rs.getString("role"));
        Status status = Status.fromString(rs.getString("status"));

        User u = switch (role) {
            case ADMIN  -> new Admin();
            case SELLER -> new Seller();
            default     -> new Bidder();
        };

        u.setId(rs.getInt("id"));
        u.setName(rs.getString("name"));
        u.setEmail(rs.getString("email"));
        u.setPasswordHash(rs.getString("password"));
        u.setRole(role);
        u.setStatus(status);
        u.setCreatedAt(rs.getString("created_at"));
        return u;
    }
}
