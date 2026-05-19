package com.build.ecom.server.network;

import java.io.PrintWriter;
import java.net.Socket;

/**
 * Wrapper quanh Socket của một client kết nối.
 * Giữ thông tin session (clientId, userId, socket, output stream).
 */
public class ClientSession {

    private final String clientId;
    private final Socket socket;
    private final PrintWriter writer;
    private int userId = -1;
    private String userName;
    private String userRole;

    public ClientSession(String clientId, Socket socket) throws Exception {
        this.clientId = clientId;
        this.socket = socket;
        this.writer = new PrintWriter(socket.getOutputStream(), true);
    }

    public String getClientId() { return clientId; }
    public Socket getSocket() { return socket; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public String getUserRole() { return userRole; }
    public void setUserRole(String userRole) { this.userRole = userRole; }

    /**
     * Gửi JSON string tới client qua socket.
     */
    public void send(String json) {
        writer.println(json);
        writer.flush();
    }

    /**
     * Kiểm tra socket có còn kết nối không.
     */
    public boolean isConnected() {
        return socket != null && !socket.isClosed() && socket.isConnected();
    }

    /**
     * Đóng kết nối.
     */
    public void close() {
        try {
            if (writer != null) writer.close();
            if (socket != null && !socket.isClosed()) socket.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}