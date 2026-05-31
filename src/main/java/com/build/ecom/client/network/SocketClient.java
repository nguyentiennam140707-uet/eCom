package com.build.ecom.client.network;

import com.build.ecom.common.constant.ServerConstants;
import com.build.ecom.common.dto.Request;
import com.build.ecom.common.dto.Response;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.*;
import java.net.Socket;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Consumer;

/**
 * Client-side socket connection.
 * Quản lý kết nối tới server, gửi request và nhận response.
 * Thread riêng đọc broadcast messages từ server.
 */
public class SocketClient {

    private static final SocketClient INSTANCE = new SocketClient();
    private final ObjectMapper mapper = new ObjectMapper();

    private Socket socket;
    private PrintWriter writer;
    private BufferedReader reader;
    private Thread listenerThread;
    private volatile boolean connected = false;

    // List các callback khi nhận được broadcast từ server
    private final java.util.List<Consumer<Response>> broadcastListeners = new java.util.concurrent.CopyOnWriteArrayList<>();

    // Map lưu trữ các request đang chờ phản hồi
    private final Map<String, CompletableFuture<Response>> pendingRequests = new ConcurrentHashMap<>();

    private SocketClient() {}

    public static SocketClient getInstance() {
        return INSTANCE;
    }

    /**
     * Kết nối tới server.
     */
    public boolean connect() {
        try {
            socket = new Socket(ServerConstants.SERVER_HOST, ServerConstants.SERVER_PORT);
            writer = new PrintWriter(socket.getOutputStream(), true);
            reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            connected = true;

            // Bắt đầu thread lắng nghe messages từ server
            startListener();

            System.out.println("[CLIENT] Connected to server "
                    + ServerConstants.SERVER_HOST + ":" + ServerConstants.SERVER_PORT);
            return true;

        } catch (Exception e) {
            System.err.println("[CLIENT] Connection failed: " + e.getMessage());
            connected = false;
            return false;
        }
    }

    /**
     * Ngắt kết nối.
     */
    public void disconnect() {
        connected = false;
        try {
            if (writer != null) writer.close();
            if (reader != null) reader.close();
            if (socket != null && !socket.isClosed()) socket.close();
            if (listenerThread != null) listenerThread.interrupt();
        } catch (Exception e) {
            e.printStackTrace();
        }
        System.out.println("[CLIENT] Disconnected.");
    }

    /**
     * Gửi request và nhận response (synchronous).
     * Blocks cho đến khi nhận được response từ server.
     */
    public Response sendRequest(Request request) {
        if (!connected) {
            return Response.error("Not connected to server");
        }

        String reqId = java.util.UUID.randomUUID().toString();
        request.setRequestId(reqId);
        CompletableFuture<Response> future = new CompletableFuture<>();
        pendingRequests.put(reqId, future);

        try {
            String json = mapper.writeValueAsString(request);
            writer.println(json);
            writer.flush();

            // Chờ response với timeout 8 giây
            Response resp = future.get(8, TimeUnit.SECONDS);
            if (!resp.isSuccess() && resp.getMessage() != null && resp.getMessage().startsWith("MAINTENANCE:")) {
                String endTime = resp.getMessage().substring("MAINTENANCE:".length());
                javafx.application.Platform.runLater(() -> {
                    javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.INFORMATION);
                    alert.setTitle("Hệ thống bảo trì");
                    alert.setHeaderText("Hệ thống đang bảo trì");
                    alert.setContentText("Hệ thống hiện đang được bảo trì để nâng cấp và cải thiện dịch vụ.\n" +
                                       "Thời gian dự kiến hoàn tất: " + endTime + ".\n" +
                                       "Vui lòng quay lại sau. Xin cảm ơn!");
                    alert.getDialogPane().setStyle("-fx-font-family: 'Inter', 'Segoe UI', sans-serif;");
                    alert.showAndWait();
                    
                    com.build.ecom.Services.SessionService.logout();
                    try {
                        com.build.ecom.Views.ViewFactory.getInstance().showLogin();
                    } catch (Exception ex) {
                        ex.printStackTrace();
                    }
                });
            }
            return resp;

        } catch (TimeoutException e) {
            return Response.error("Kết nối mạng quá hạn (Timeout)");
        } catch (Exception e) {
            return Response.error("Lỗi giao tiếp: " + e.getMessage());
        } finally {
            pendingRequests.remove(reqId);
        }
    }

    /**
     * Gửi request mà không chờ response (asynchronous).
     */
    public void sendRequestAsync(Request request) {
        if (!connected) return;
        try {
            String json = mapper.writeValueAsString(request);
            writer.println(json);
            writer.flush();
        } catch (JsonProcessingException e) {
            System.err.println("[CLIENT] Send error: " + e.getMessage());
        }
    }

    /**
     * Đăng ký listener cho broadcast messages từ server.
     */
    public void addBroadcastListener(Consumer<Response> listener) {
        this.broadcastListeners.add(listener);
    }

    /**
     * Hủy đăng ký listener cho broadcast messages từ server.
     */
    public void removeBroadcastListener(Consumer<Response> listener) {
        this.broadcastListeners.remove(listener);
    }

    public boolean isConnected() {
        return connected;
    }

    /**
     * Listener thread: đọc messages từ server.
     * Phân biệt response (success/error) và broadcast (có action field).
     */
    private void startListener() {
        listenerThread = new Thread(() -> {
            try {
                String line;
                while (connected && (line = reader.readLine()) != null) {
                    try {
                        Response response = mapper.readValue(line, Response.class);

                        // Nếu response là phản hồi trực tiếp cho 1 request đang chờ
                        if (response.getRequestId() != null) {
                            CompletableFuture<Response> future = pendingRequests.get(response.getRequestId());
                            if (future != null) {
                                future.complete(response);
                            }
                        }

                        // Nếu có action → đây cũng là broadcast (có thể trùng, nhưng đảm bảo Listener nhận được)
                        if (response.getAction() != null) {
                            for (Consumer<Response> listener : broadcastListeners) {
                                try {
                                    listener.accept(response);
                                } catch (Exception e) {
                                    System.err.println("[CLIENT] Broadcast listener error: " + e.getMessage());
                                }
                            }
                        }

                    } catch (Exception e) {
                        System.err.println("[CLIENT] Parse error: " + e.getMessage());
                    }
                }
            } catch (Exception e) {
                if (connected) {
                    System.err.println("[CLIENT] Listener error: " + e.getMessage());
                }
            } finally {
                connected = false;
                System.out.println("[CLIENT] Listener stopped.");
            }
        }, "ServerListener");
        listenerThread.setDaemon(true);
        listenerThread.start();
    }
}