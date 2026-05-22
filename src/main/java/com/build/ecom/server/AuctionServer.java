package com.build.ecom.server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class AuctionServer {
    private static final int PORT = 8888;
    
    // Danh sách các ClientHandler trực tuyến, được bọc trong synchronizedList để an toàn đa luồng
    private static final List<ClientHandler> clients = Collections.synchronizedList(new ArrayList<>());

    public static void main(String[] args) {
        System.out.println("=============================================");
        System.out.println("   MÁY CHỦ ĐẤU GIÁ REALTIME (SOCKET SERVER)  ");
        System.out.println("=============================================");

        // Kích hoạt DatabaseManager để khởi tạo CSDL SQLite trước
        try {
            Class.forName("com.build.ecom.server.DatabaseManager");
        } catch (ClassNotFoundException e) {
            System.err.println("[Server] Lỗi nạp DatabaseManager: " + e.getMessage());
        }

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("[Server] Đang lắng nghe kết nối tại cổng: " + PORT);

            while (true) {
                Socket socket = serverSocket.accept();
                System.out.println("[Server] Có kết nối mới từ: " + socket.getRemoteSocketAddress());
                
                ClientHandler handler = new ClientHandler(socket);
                clients.add(handler);
                
                // Khởi chạy ClientHandler trên một luồng Thread riêng biệt
                new Thread(handler).start();
            }
        } catch (IOException e) {
            System.err.println("[Server] Lỗi hoạt động máy chủ: " + e.getMessage());
        }
    }

    // Phát sóng (Broadcast) thông điệp realtime tới toàn bộ Client đang trực tuyến
    public static void broadcast(String message) {
        synchronized (clients) {
            System.out.println("[Server - Broadcast] Phát tín hiệu: " + message);
            for (ClientHandler client : clients) {
                client.sendMessage(message);
            }
        }
    }

    // Xóa Client ra khỏi danh sách khi ngắt kết nối
    public static void removeClient(ClientHandler client) {
        clients.remove(client);
        System.out.println("[Server] Một Client đã ngắt kết nối.");
    }
}
