package com.build.ecom.server;

import com.build.ecom.common.constant.ServerConstants;
import com.build.ecom.server.database.DatabaseManager;
import com.build.ecom.server.observer.AuctionEventBroadcaster;
import com.build.ecom.server.observer.AuctionSubject;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Server entry point.
 * Khởi động Socket server, chấp nhận kết nối từ nhiều client.
 * Mỗi client được xử lý trong một thread riêng (thread-pool).
 */
public class ServerApp {

    private static ServerSocket serverSocket;
    private static ExecutorService threadPool;
    private static volatile boolean running = false;

    public static void main(String[] args) {
        start();
    }

    public static void start() {
        try {
            // 1. Khởi tạo database
            DatabaseManager.initialize();
            System.out.println("[SERVER] Database initialized.");

            // 2. Đăng ký Observer: AuctionEventBroadcaster vào AuctionSubject
            AuctionSubject.getInstance().registerObserver(AuctionEventBroadcaster.getInstance());
            System.out.println("[SERVER] Observer registered: AuctionEventBroadcaster.");

            // 3. Khởi động AuctionManager (singleton) - quản lý lifecycle auctions
            AuctionManager.getInstance().start();
            System.out.println("[SERVER] AuctionManager started.");

            // 4. Tạo ServerSocket
            serverSocket = new ServerSocket(ServerConstants.SERVER_PORT);
            threadPool = Executors.newCachedThreadPool();
            running = true;

            System.out.println("═══════════════════════════════════════════════");
            System.out.println("  eCom Auction Server started on port " + ServerConstants.SERVER_PORT);
            System.out.println("  Waiting for clients...");
            System.out.println("═══════════════════════════════════════════════");

            // 5. Accept loop
            while (running) {
                try {
                    Socket clientSocket = serverSocket.accept();
                    System.out.println("[SERVER] New client connected: "
                            + clientSocket.getInetAddress().getHostAddress());

                    ClientHandler handler = new ClientHandler(clientSocket);
                    threadPool.execute(handler);

                } catch (IOException e) {
                    if (running) {
                        System.err.println("[SERVER] Error accepting client: " + e.getMessage());
                    }
                }
            }

        } catch (IOException e) {
            System.err.println("[SERVER] Could not start server: " + e.getMessage());
            e.printStackTrace();
        } finally {
            stop();
        }
    }

    public static void stop() {
        running = false;
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
            if (threadPool != null) {
                threadPool.shutdownNow();
            }
            AuctionManager.getInstance().stop();
            DatabaseManager.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
        System.out.println("[SERVER] Server stopped.");
    }

    public static boolean isRunning() {
        return running;
    }
}