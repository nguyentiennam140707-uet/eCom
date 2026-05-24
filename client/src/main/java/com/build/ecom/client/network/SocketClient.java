package com.build.ecom.client.network;

import com.build.ecom.common.constant.ServerConstants;
import com.build.ecom.common.dto.Request;
import com.build.ecom.common.dto.Response;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.*;
import java.net.Socket;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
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

    // Callback khi nhận được broadcast từ server
    private Consumer<Response> broadcastCallback;

    // Map requestId → CompletableFuture để định tuyến response đúng thread
    private final ConcurrentHashMap<String, CompletableFuture<Response>> pendingRequests = new ConcurrentHashMap<>();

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

        String reqId = request.getRequestId();
        CompletableFuture<Response> future = new CompletableFuture<>();
        pendingRequests.put(reqId, future);

        try {
            String json = mapper.writeValueAsString(request);
            writer.println(json);
            writer.flush();

            // Chờ response tương ứng với requestId
            Response response = future.get(30, TimeUnit.SECONDS);
            return response;

        } catch (Exception e) {
            pendingRequests.remove(reqId);
            return Response.error("Communication error: " + e.getMessage());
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
     * Đăng ký callback cho broadcast messages từ server.
     */
    public void setBroadcastCallback(Consumer<Response> callback) {
        this.broadcastCallback = callback;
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

                        // Nếu có action → đây là broadcast
                        if (response.getAction() != null && broadcastCallback != null) {
                            broadcastCallback.accept(response);
                        } else if (response.getRequestId() != null) {
                            // Định tuyến response về đúng thread đang chờ
                            CompletableFuture<Response> future = pendingRequests.remove(response.getRequestId());
                            if (future != null) {
                                future.complete(response);
                            } else {
                                System.out.println("[CLIENT] No pending request for requestId: " + response.getRequestId());
                            }
                        } else {
                            // Fallback: broadcast nếu không có requestId
                            if (broadcastCallback != null) {
                                broadcastCallback.accept(response);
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