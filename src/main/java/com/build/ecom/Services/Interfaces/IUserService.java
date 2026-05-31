package com.build.ecom.Services.Interfaces;

import com.build.ecom.Models.Status;
import com.build.ecom.Models.User;
import java.sql.SQLException;
import java.util.List;

public interface IUserService {
    User login(String email, String password, String role) throws SQLException;
    boolean register(String name, String email, String password, String role) throws SQLException;
    List<User> getAllUsers() throws SQLException;
    boolean updateUserStatus(int userId, Status status) throws SQLException;
    boolean deleteUser(int userId) throws SQLException;
    int getUserCount() throws SQLException;
    java.util.Map<String, String> getSystemConfigs() throws SQLException;
    boolean saveSystemConfigs(java.util.Map<String, String> configs) throws SQLException;
}
