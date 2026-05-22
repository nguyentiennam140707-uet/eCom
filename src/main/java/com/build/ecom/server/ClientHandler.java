package com.build.ecom.server;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.*;
import java.net.Socket;

public class ClientHandler implements Runnable {
    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;

    public ClientHandler(Socket socket) {
        this.socket = socket;
        try {
            this.in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            this.out = new PrintWriter(socket.getOutputStream(), true);
        } catch (IOException e) {
            System.err.println("[ClientHandler] Lỗi khởi tạo luồng I/O: " + e.getMessage());
        }
    }

    @Override
    public void run() {
        String inputLine;
        try {
            while ((inputLine = in.readLine()) != null) {
                System.out.println("[ClientHandler] Nhận yêu cầu: " + inputLine);
                try {
                    // Phân tích cú pháp JSON bằng thư viện Gson
                    JsonObject request = JsonParser.parseString(inputLine).getAsJsonObject();
                    if (!request.has("action")) {
                        sendResponse("ERROR", "Thiếu thuộc tính 'action' trong yêu cầu!");
                        continue;
                    }

                    String action = request.get("action").getAsString();
                    switch (action) {
                        case "PLACE_BID":
                            handlePlaceBid(request);
                            break;
                        default:
                            sendResponse("ERROR", "Hành động '" + action + "' không được hỗ trợ!");
                            break;
                    }
                } catch (Exception e) {
                    sendResponse("ERROR", "Sai cấu trúc JSON hoặc lỗi xử lý: " + e.getMessage());
                }
            }
        } catch (IOException e) {
            System.out.println("[ClientHandler] Client ngắt kết nối đột ngột: " + socket.getRemoteSocketAddress());
        } finally {
            closeConnection();
        }
    }

    // Xử lý yêu cầu đặt giá (PLACE_BID) từ Client với Anti-sniping
    private void handlePlaceBid(JsonObject request) {
        try {
            int productId = request.get("productId").getAsInt();
            String bidder = request.get("bidder").getAsString();
            double amount = request.get("amount").getAsDouble();

            // Thực hiện đặt giá đấu tích hợp Anti-sniping
            DatabaseManager.BidResult result = DatabaseManager.placeBid(productId, bidder, amount);

            if (result.success) {
                // 1. Phản hồi thành công cho Client vừa đặt giá
                JsonObject response = new JsonObject();
                response.addProperty("status", "SUCCESS");
                response.addProperty("message", "Đặt giá thành công!");
                response.addProperty("productId", productId);
                response.addProperty("newPrice", amount);
                response.addProperty("newEndTime", result.newEndTime);
                sendMessage(response.toString());

                // 2. PHÁT SÓNG REALTIME cho toàn bộ Client khác kết nối đến Server
                JsonObject broadcastMsg = new JsonObject();
                broadcastMsg.addProperty("action", "BROADCAST_NEW_BID");
                broadcastMsg.addProperty("productId", productId);
                broadcastMsg.addProperty("bidder", bidder);
                broadcastMsg.addProperty("newPrice", amount);
                broadcastMsg.addProperty("newEndTime", result.newEndTime);
                broadcastMsg.addProperty("extended", result.extended);
                AuctionServer.broadcast(broadcastMsg.toString());
            } else {
                // Phản hồi thất bại
                sendResponse("FAILED", "Đặt giá thất bại! Giá đặt phải lớn hơn giá hiện tại hoặc phiên đấu giá đã kết thúc.");
            }
        } catch (Exception e) {
            sendResponse("ERROR", "Lỗi dữ liệu đặt giá: " + e.getMessage());
        }
    }

    // Hàm gửi tin nhắn
    public void sendMessage(String msg) {
        if (out != null) {
            out.println(msg);
        }
    }

    // Tiện ích gửi nhanh phản hồi trạng thái
    private void sendResponse(String status, String message) {
        JsonObject response = new JsonObject();
        response.addProperty("status", status);
        response.addProperty("message", message);
        sendMessage(response.toString());
    }

    // Đóng kết nối an toàn
    private void closeConnection() {
        try {
            AuctionServer.removeClient(this);
            if (in != null) in.close();
            if (out != null) out.close();
            if (socket != null) socket.close();
            System.out.println("[ClientHandler] Đã đóng kết nối an toàn: " + socket.getRemoteSocketAddress());
        } catch (IOException e) {
            System.err.println("[ClientHandler] Lỗi khi đóng kết nối: " + e.getMessage());
        }
    }
}
