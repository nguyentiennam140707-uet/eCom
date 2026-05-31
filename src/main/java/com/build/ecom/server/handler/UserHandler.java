package com.build.ecom.server.handler;

import com.build.ecom.common.dto.Request;
import com.build.ecom.common.dto.Response;
import com.build.ecom.server.database.DatabaseManager;
import com.build.ecom.server.network.ClientSession;

import java.sql.*;
import java.util.List;
import java.util.Map;

/**
 * Xử lý các request liên quan đến User: login, register, CRUD.
 */
public class UserHandler {

    /**
     * LOGIN: xác thực user theo email + password + role.
     * Nếu thành công, lưu thông tin user vào session.
     */
    public Response login(Request request, ClientSession session) {
        Map<String, Object> data = request.getData();
        String email = (String) data.get("email");
        String password = (String) data.get("password");
        String role = (String) data.get("role");

        if (email == null || password == null || role == null) {
            return Response.error("Missing email, password or role");
        }

        if (!"ADMIN".equalsIgnoreCase(role) && isMaintenanceActive()) {
            return Response.error("MAINTENANCE:" + getMaintenanceEndTime());
        }

        String sql = "SELECT * FROM users WHERE email=? AND password=? AND role=? AND status='ACTIVE'";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, email);
            ps.setString(2, password);
            ps.setString(3, role.toUpperCase());
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                Map<String, Object> user = mapUser(rs);

                // Lưu vào session
                session.setUserId((int) user.get("id"));
                session.setUserName((String) user.get("name"));
                session.setUserRole((String) user.get("role"));

                return Response.ok("Login successful", user);
            }
            return Response.error("Email, password or role incorrect");

        } catch (SQLException e) {
            return Response.error("Database error: " + e.getMessage());
        }
    }

    /**
     * REGISTER: tạo tài khoản mới.
     */
    public Response register(Request request, ClientSession session) {
        Map<String, Object> data = request.getData();
        String name = (String) data.get("name");
        String email = (String) data.get("email");
        String password = (String) data.get("password");
        String role = (String) data.get("role");

        if (name == null || email == null || password == null || role == null) {
            return Response.error("Missing required fields");
        }
        if (password.length() < 6) {
            return Response.error("Password must be at least 6 characters");
        }

        String sql = "INSERT INTO users (name, email, password, role) VALUES (?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, name);
            ps.setString(2, email);
            ps.setString(3, password);
            ps.setString(4, role.toUpperCase());
            ps.executeUpdate();
            return Response.ok("Registration successful");

        } catch (SQLException e) {
            if (e.getErrorCode() == 19) { // SQLite UNIQUE constraint
                return Response.error("Email already exists");
            }
            return Response.error("Database error: " + e.getMessage());
        }
    }

    /**
     * GET_USERS: lấy danh sách tất cả users (Admin).
     */
    public Response getAllUsers(Request request) {
        String sql = "SELECT * FROM users WHERE status != 'DELETED' ORDER BY created_at DESC";
        try (Connection conn = DatabaseManager.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            List<Map<String, Object>> users = new java.util.ArrayList<>();
            while (rs.next()) {
                users.add(mapUser(rs));
            }
            return Response.ok("Users retrieved", users);

        } catch (SQLException e) {
            return Response.error("Database error: " + e.getMessage());
        }
    }

    /**
     * UPDATE_USER_STATUS: ban/unban user (Admin).
     */
    public Response updateUserStatus(Request request) {
        Map<String, Object> data = request.getData();
        int userId = ((Number) data.get("userId")).intValue();
        String status = (String) data.get("status");

        String sql = "UPDATE users SET status=? WHERE id=?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, status);
            ps.setInt(2, userId);
            ps.executeUpdate();
            return Response.ok("User status updated");

        } catch (SQLException e) {
            return Response.error("Database error: " + e.getMessage());
        }
    }

    /**
     * DELETE_USER: xóa user (Admin).
     */
    public Response deleteUser(Request request) {
        Map<String, Object> data = request.getData();
        int userId = ((Number) data.get("userId")).intValue();

        String sql = "UPDATE users SET status='DELETED' WHERE id=?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            ps.executeUpdate();
            return Response.ok("User deleted");

        } catch (SQLException e) {
            return Response.error("Database error: " + e.getMessage());
        }
    }

    // ── Helper ──
    private Map<String, Object> mapUser(ResultSet rs) throws SQLException {
        return Map.of(
                "id", rs.getInt("id"),
                "name", rs.getString("name"),
                "email", rs.getString("email"),
                "role", rs.getString("role"),
                "status", rs.getString("status"),
                "createdAt", rs.getString("created_at") != null ? rs.getString("created_at") : ""
        );
    }

    public static boolean isMaintenanceActive() {
        String sql = "SELECT value FROM system_config WHERE key_name = 'maintenance_enabled'";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ResultSet rs = ps.executeQuery();
            if (rs.next() && "true".equalsIgnoreCase(rs.getString(1))) {
                String timeSql = "SELECT value FROM system_config WHERE key_name = 'maintenance_end_time'";
                try (PreparedStatement ps2 = conn.prepareStatement(timeSql)) {
                    ResultSet rs2 = ps2.executeQuery();
                    if (rs2.next()) {
                        String endTimeStr = rs2.getString(1);
                        if (endTimeStr != null && !endTimeStr.isBlank()) {
                            try {
                                java.time.LocalDateTime endTime = java.time.LocalDateTime.parse(
                                    endTimeStr.replace(" ", "T")
                                );
                                return java.time.LocalDateTime.now().isBefore(endTime);
                            } catch (Exception e) {
                                return true;
                            }
                        }
                    }
                }
                return true;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public static String getMaintenanceEndTime() {
        String sql = "SELECT value FROM system_config WHERE key_name = 'maintenance_end_time'";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getString(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return "";
    }

    public Response getSystemConfigs(Request request) {
        String sql = "SELECT key_name, value FROM system_config";
        try (Connection conn = DatabaseManager.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            java.util.Map<String, String> configs = new java.util.HashMap<>();
            while (rs.next()) {
                configs.put(rs.getString("key_name"), rs.getString("value"));
            }
            return Response.ok("System configs retrieved", configs);
        } catch (SQLException e) {
            return Response.error("Database error: " + e.getMessage());
        }
    }

    public Response saveSystemConfigs(Request request) {
        Map<String, Object> data = request.getData();
        if (data == null) {
            return Response.error("Missing config data");
        }
        String sql = "INSERT OR REPLACE INTO system_config (key_name, value) VALUES (?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Map.Entry<String, Object> entry : data.entrySet()) {
                ps.setString(1, entry.getKey());
                ps.setString(2, entry.getValue() != null ? entry.getValue().toString() : "");
                ps.addBatch();
            }
            ps.executeBatch();
            return Response.ok("System configs saved successfully");
        } catch (SQLException e) {
            return Response.error("Database error: " + e.getMessage());
        }
    }
}