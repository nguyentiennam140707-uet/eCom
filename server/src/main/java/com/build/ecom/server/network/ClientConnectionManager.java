package com.build.ecom.server.network;

import com.build.ecom.common.dto.Response;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.PrintWriter;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Singleton quản lý tất cả kết nối client đang active.
 * Hỗ trợ broadcast message tới tất cả client hoặc client cụ thể.
 * Thread-safe sử dụng ConcurrentHashMap.
 */
public class ClientConnectionManager {

    private static final ClientConnectionManager INSTANCE = new ClientConnectionManager();
    private final ObjectMapper mapper = new ObjectMapper();

    // Map: clientId → PrintWriter (socket output stream)
    private final Map<String, ClientSession> sessions = new ConcurrentHashMap<>();

    // Map: auctionId → Set<clientId> (những client đang xem auction này)
    private final Map<Integer, Set<String>> auctionViewers = new ConcurrentHashMap<>();

    private ClientConnectionManager() {}

    public static ClientConnectionManager getInstance() {
        return INSTANCE;
    }

    // ═══════════════════════════════════════════════════
    // Session management
    // ═══════════════════════════════════════════════════

    public void registerSession(String clientId, ClientSession session) {
        sessions.put(clientId, session);
        System.out.println("[BROADCAST] Client registered: " + clientId
                + " (total: " + sessions.size() + ")");
    }

    public void removeSession(String clientId) {
        sessions.remove(clientId);
        // Remove from all auction viewers
        auctionViewers.values().forEach(set -> set.remove(clientId));
        System.out.println("[BROADCAST] Client removed: " + clientId
                + " (total: " + sessions.size() + ")");
    }

    /**
     * Đăng ký client đang xem một auction cụ thể.
     * Khi có bid mới sẽ broadcast cho tất cả client trong danh sách này.
     */
    public void addAuctionViewer(int auctionId, String clientId) {
        auctionViewers.computeIfAbsent(auctionId, k -> ConcurrentHashMap.newKeySet())
                .add(clientId);
    }

    public void removeAuctionViewer(int auctionId, String clientId) {
        Set<String> viewers = auctionViewers.get(auctionId);
        if (viewers != null) {
            viewers.remove(clientId);
        }
    }

    // ═══════════════════════════════════════════════════
    // Broadcast methods
    // ═══════════════════════════════════════════════════

    /**
     * Broadcast message tới tất cả client đang kết nối.
     */
    public void broadcastToAll(Response response) {
        String json = serialize(response);
        for (Map.Entry<String, ClientSession> entry : sessions.entrySet()) {
            try {
                entry.getValue().send(json);
            } catch (Exception e) {
                System.err.println("[BROADCAST] Failed to send to "
                        + entry.getKey() + ": " + e.getMessage());
                removeSession(entry.getKey());
            }
        }
    }

    /**
     * Broadcast message tới tất cả client đang xem một auction cụ thể.
     * Dùng khi có bid mới, auction kết thúc, v.v.
     */
    public void broadcastToAuctionViewers(int auctionId, Response response) {
        Set<String> viewers = auctionViewers.get(auctionId);
        if (viewers == null || viewers.isEmpty()) return;

        String json = serialize(response);
        for (String clientId : viewers) {
            ClientSession session = sessions.get(clientId);
            if (session != null) {
                try {
                    session.send(json);
                } catch (Exception e) {
                    System.err.println("[BROADCAST] Failed to send to viewer "
                            + clientId + ": " + e.getMessage());
                }
            }
        }
    }

    /**
     * Gửi message tới một client cụ thể.
     */
    public void sendToClient(String clientId, Response response) {
        ClientSession session = sessions.get(clientId);
        if (session != null) {
            try {
                session.send(serialize(response));
            } catch (Exception e) {
                System.err.println("[BROADCAST] Failed to send to "
                        + clientId + ": " + e.getMessage());
            }
        }
    }

    public int getActiveClientCount() {
        return sessions.size();
    }

    private String serialize(Response response) {
        try {
            return mapper.writeValueAsString(response);
        } catch (Exception e) {
            System.err.println("[BROADCAST] Serialization error: " + e.getMessage());
            return "{\"success\":false,\"message\":\"Serialization error\"}";
        }
    }
}