package com.build.ecom.client.session;

import java.util.Map;

/**
 * Client-side session store.
 * Giữ thông tin user đã đăng nhập thay vì truy cập DB.
 */
public class SessionStore {

    private static final SessionStore INSTANCE = new SessionStore();

    private int userId = -1;
    private String userName;
    private String userEmail;
    private String userRole;
    private int userStatus;

    private SessionStore() {}

    public static SessionStore getInstance() { return INSTANCE; }

    @SuppressWarnings("unchecked")
    public void setUser(Map<String, Object> user) {
        this.userId = ((Number) user.get("id")).intValue();
        this.userName = (String) user.get("name");
        this.userEmail = (String) user.get("email");
        this.userRole = (String) user.get("role");
    }

    public void clear() {
        userId = -1;
        userName = null;
        userEmail = null;
        userRole = null;
    }

    public int getUserId() { return userId; }
    public String getUserName() { return userName; }
    public String getUserEmail() { return userEmail; }
    public String getUserRole() { return userRole; }

    public boolean isLoggedIn() { return userId > 0; }
    public boolean isAdmin() { return "ADMIN".equals(userRole); }
    public boolean isSeller() { return "SELLER".equals(userRole); }
    public boolean isBidder() { return "BIDDER".equals(userRole); }
}