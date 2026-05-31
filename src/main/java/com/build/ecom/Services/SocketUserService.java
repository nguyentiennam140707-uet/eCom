package com.build.ecom.Services;

import com.build.ecom.Models.Admin;
import com.build.ecom.Models.Bidder.Bidder;
import com.build.ecom.Models.Role;
import com.build.ecom.Models.Seller.Seller;
import com.build.ecom.Models.Status;
import com.build.ecom.Models.User;
import com.build.ecom.Services.Interfaces.IUserService;
import com.build.ecom.client.network.SocketClient;
import com.build.ecom.common.constant.ServerConstants;
import com.build.ecom.common.dto.Request;
import com.build.ecom.common.dto.Response;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SocketUserService implements IUserService {

    private final SocketClient socketClient = SocketClient.getInstance();
    private final ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @Override
    public User login(String email, String password, String role) throws SQLException {
        Map<String, Object> data = new HashMap<>();
        data.put("email", email);
        data.put("password", password);
        data.put("role", role);
        
        Response response = socketClient.sendRequest(new Request(ServerConstants.ACTION_LOGIN, data));
        if (response.isSuccess()) {
            // Tạo User object thủ công từ Map để tránh lỗi Jackson polymorphic deserialization
            Map<String, Object> userMap = mapper.convertValue(response.getData(), new TypeReference<Map<String, Object>>() {});
            Role r = Role.fromString((String) userMap.get("role"));
            int id = ((Number) userMap.get("id")).intValue();
            String name = (String) userMap.get("name");
            String emailVal = (String) userMap.get("email");
            Status status = Status.fromString((String) userMap.get("status"));
            
            User u = switch (r) {
                case ADMIN  -> new Admin(id, name, emailVal, status);
                case SELLER -> new Seller(id, name, emailVal, status);
                default     -> new Bidder(id, name, emailVal, status);
            };
            return u;
        }
        return null;
    }

    @Override
    public boolean register(String name, String email, String password, String role) throws SQLException {
        Map<String, Object> data = new HashMap<>();
        data.put("name", name);
        data.put("email", email);
        data.put("password", password);
        data.put("role", role);
        
        Response response = socketClient.sendRequest(new Request(ServerConstants.ACTION_REGISTER, data));
        return response.isSuccess();
    }

    @Override
    public List<User> getAllUsers() throws SQLException {
        Response response = socketClient.sendRequest(new Request(ServerConstants.ACTION_GET_USERS, null));
        if (response.isSuccess()) {
            List<Map<String, Object>> list = mapper.convertValue(response.getData(), new TypeReference<List<Map<String, Object>>>() {});
            List<User> users = new java.util.ArrayList<>();
            for (Map<String, Object> userMap : list) {
                Role r = Role.fromString((String) userMap.get("role"));
                int id = ((Number) userMap.get("id")).intValue();
                String name = (String) userMap.get("name");
                String emailVal = (String) userMap.get("email");
                Status status = Status.fromString((String) userMap.get("status"));
                String createdAt = (String) userMap.get("createdAt");
                
                User u = switch (r) {
                    case ADMIN  -> new Admin(id, name, emailVal, status);
                    case SELLER -> new Seller(id, name, emailVal, status);
                    default     -> new Bidder(id, name, emailVal, status);
                };
                if (createdAt != null) u.setCreatedAt(createdAt);
                users.add(u);
            }
            return users;
        }
        throw new SQLException(response.getMessage());
    }

    @Override
    public boolean updateUserStatus(int userId, Status status) throws SQLException {
        Map<String, Object> data = new HashMap<>();
        data.put("userId", userId);
        data.put("status", status.name());
        
        Response response = socketClient.sendRequest(new Request(ServerConstants.ACTION_UPDATE_USER, data));
        return response.isSuccess();
    }

    @Override
    public boolean deleteUser(int userId) throws SQLException {
        Map<String, Object> data = new HashMap<>();
        data.put("userId", userId);
        
        Response response = socketClient.sendRequest(new Request(ServerConstants.ACTION_DELETE_USER, data));
        return response.isSuccess();
    }

    @Override
    public int getUserCount() throws SQLException {
        Response response = socketClient.sendRequest(new Request(ServerConstants.ACTION_GET_STATS, null));
        if (response.isSuccess()) {
            Map<String, Object> stats = mapper.convertValue(response.getData(), new TypeReference<Map<String, Object>>() {});
            return ((Number) stats.get("userCount")).intValue();
        }
        throw new SQLException(response.getMessage());
    }

    @Override
    public Map<String, String> getSystemConfigs() throws SQLException {
        Response response = socketClient.sendRequest(new Request("GET_SYSTEM_CONFIGS", null));
        if (response.isSuccess()) {
            return mapper.convertValue(response.getData(), new TypeReference<Map<String, String>>() {});
        }
        throw new SQLException(response.getMessage());
    }

    @Override
    public boolean saveSystemConfigs(Map<String, String> configs) throws SQLException {
        Response response = socketClient.sendRequest(new Request("SAVE_SYSTEM_CONFIGS", (Map) configs));
        return response.isSuccess();
    }
}
