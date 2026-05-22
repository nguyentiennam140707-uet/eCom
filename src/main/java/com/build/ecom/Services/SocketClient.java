package com.build.ecom.Services;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import javafx.application.Platform;
import java.io.*;
import java.net.Socket;
import java.util.function.Consumer;

public class SocketClient {
    private static final String SERVER_HOST = "localhost";
    private static final int SERVER_PORT = 8888;

    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;
    private Thread listenerThread;
    private boolean isRunning = false;

    // Callback dùng để truyền tải thông điệp nhận được về Controller JavaFX tương ứng
    private Consumer<JsonObject> onMessageReceivedCallback;

    public SocketClient(Consumer<JsonObject> callback) {
        this.onMessageReceivedCallback = callback;
    }

    // Kết nối tới Socket Server đấu giá
    public void connect() {
        try {
            this.socket = new Socket(SERVER_HOST, SERVER_PORT);
            this.in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            this.out = new PrintWriter(socket.getOutputStream(), true);
            this.isRunning = true;

            // Chạy luồng ngầm liên tục lắng nghe phản hồi/broadcast từ Server
            this.listenerThread = new Thread(this::listenForServerMessages);
            this.listenerThread.setDaemon(true); // Tự động đóng luồng khi tắt ứng dụng
            this.listenerThread.start();
            
            System.out.println("[SocketClient] Kết nối tới Socket Server thành công!");
        } catch (IOException e) {
            System.err.println("[SocketClient] Không thể kết nối tới Socket Server: " + e.getMessage());
        }
    }

    // Gửi yêu cầu đặt giá (PLACE_BID) lên Server dưới dạng chuỗi JSON
    public void placeBid(int productId, String bidder, double amount) {
        if (out != null) {
            JsonObject request = new JsonObject();
            request.addProperty("action", "PLACE_BID");
            request.addProperty("productId", productId);
            request.addProperty("bidder", bidder);
            request.addProperty("amount", amount);
            
            out.println(request.toString());
            System.out.println("[SocketClient] Gửi yêu cầu đặt giá: " + request.toString());
        }
    }

    // Luồng ngầm liên tục lắng nghe Server phản hồi
    private void listenForServerMessages() {
        try {
            String message;
            while (isRunning && (message = in.readLine()) != null) {
                System.out.println("[SocketClient] Nhận tín hiệu từ Server: " + message);
                try {
                    JsonObject jsonMsg = JsonParser.parseString(message).getAsJsonObject();
                    
                    // CỰC KỲ QUAN TRỌNG: Sử dụng Platform.runLater để cập nhật giao diện JavaFX an toàn, tránh lỗi luồng đồ họa!
                    Platform.runLater(() -> {
                        if (onMessageReceivedCallback != null) {
                            onMessageReceivedCallback.accept(jsonMsg);
                        }
                    });
                } catch (Exception e) {
                    System.err.println("[SocketClient] Lỗi phân tích cú pháp JSON nhận được: " + e.getMessage());
                }
            }
        } catch (IOException e) {
            System.out.println("[SocketClient] Mất kết nối tới Server hoặc đã chủ động ngắt kết nối.");
        } finally {
            disconnect();
        }
    }

    // Ngắt kết nối an toàn
    public void disconnect() {
        try {
            isRunning = false;
            if (in != null) in.close();
            if (out != null) out.close();
            if (socket != null) socket.close();
            System.out.println("[SocketClient] Đã đóng kết nối an toàn.");
        } catch (IOException e) {
            System.err.println("[SocketClient] Lỗi ngắt kết nối: " + e.getMessage());
        }
    }
}
