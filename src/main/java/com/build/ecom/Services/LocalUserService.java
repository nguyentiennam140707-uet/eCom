package com.build.ecom.Services;

import com.build.ecom.Models.Admin;
import com.build.ecom.Models.Bidder.Bidder;
import com.build.ecom.Models.Role;
import com.build.ecom.Models.Seller.Seller;
import com.build.ecom.Models.Status;
import com.build.ecom.Models.User;
import com.build.ecom.Services.Interfaces.IUserService;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

public class LocalUserService implements IUserService {

    @Override
    public User login(String email, String password, String role) throws SQLException {
        if (!"ADMIN".equalsIgnoreCase(role) && isMaintenanceActive()) {
            throw new SQLException("MAINTENANCE:" + getMaintenanceEndTime());
        }
        String sql = "SELECT * FROM users WHERE email=? AND password=? AND role=? AND status='ACTIVE'";
        try (Connection conn = DatabaseService.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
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

    @Override
    public boolean register(String name, String email, String password, String role) throws SQLException {
        String sql = "INSERT INTO users (name, email, password, role) VALUES (?, ?, ?, ?)";
        try (Connection conn = DatabaseService.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, email);
            ps.setString(3, password);
            ps.setString(4, role.toUpperCase());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            // UNIQUE constraint violation (SQLite error code 19) → email already exists
            if (e.getErrorCode() == 19) return false;
            throw e;
        }
    }

    @Override
    public List<User> getAllUsers() throws SQLException {
        List<User> users = new ArrayList<>();
        String sql = "SELECT * FROM users WHERE status != 'DELETED' ORDER BY created_at DESC";
        try (Connection conn = DatabaseService.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                users.add(mapUser(rs));
            }
        }
        return users;
    }

    @Override
    public boolean updateUserStatus(int userId, Status status) throws SQLException {
        String sql = "UPDATE users SET status=? WHERE id=?";
        try (Connection conn = DatabaseService.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        }
    }

    @Override
    public boolean deleteUser(int userId) throws SQLException {
        String sql = "UPDATE users SET status='DELETED' WHERE id=?";
        try (Connection conn = DatabaseService.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            return ps.executeUpdate() > 0;
        }
    }

    @Override
    public int getUserCount() throws SQLException {
        try (Connection conn = DatabaseService.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM users")) {
            return rs.getInt(1);
        }
    }

    private User mapUser(ResultSet rs) throws SQLException {
        Role   role   = Role.fromString(rs.getString("role"));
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

    @Override
    public Map<String, String> getSystemConfigs() throws SQLException {
        Map<String, String> configs = new HashMap<>();
        String sql = "SELECT key_name, value FROM system_config";
        try (Connection conn = DatabaseService.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                configs.put(rs.getString("key_name"), rs.getString("value"));
            }
        }
        return configs;
    }

    @Override
    public boolean saveSystemConfigs(Map<String, String> configs) throws SQLException {
        String sql = "INSERT OR REPLACE INTO system_config (key_name, value) VALUES (?, ?)";
        try (Connection conn = DatabaseService.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Map.Entry<String, String> entry : configs.entrySet()) {
                ps.setString(1, entry.getKey());
                ps.setString(2, entry.getValue());
                ps.addBatch();
            }
            ps.executeBatch();
            return true;
        }
    }

    public static boolean isMaintenanceActive() {
        String sql = "SELECT value FROM system_config WHERE key_name = 'maintenance_enabled'";
        try (Connection conn = DatabaseService.getConnection();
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
        try (Connection conn = DatabaseService.getConnection();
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
}
