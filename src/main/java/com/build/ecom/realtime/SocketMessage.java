package com.build.ecom.realtime;

import java.util.HashMap;
import java.util.Map;

/**
 * Lightweight DTO used for every JSON message exchanged over the socket.
 *
 * <p>Protocol examples:</p>
 * <pre>
 *   → Client sends:
 *   { "action": "PLACE_BID", "data": { "auctionId": "5", "bidderId": "2", "amount": "150000" } }
 *
 *   ← Server broadcasts:
 *   { "action": "UPDATE_PRICE", "data": { "auctionId": "5", "currentPrice": "150000", "bidCount": "8" } }
 * </pre>
 */
public class SocketMessage {

    private String action;
    private Map<String, String> data;

    public SocketMessage() {
        this.data = new HashMap<>();
    }

    public SocketMessage(String action) {
        this.action = action;
        this.data = new HashMap<>();
    }

    public SocketMessage(String action, Map<String, String> data) {
        this.action = action;
        this.data = data != null ? data : new HashMap<>();
    }

    // ── Getters & Setters ────────────────────────────────────────────────────

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public Map<String, String> getData() { return data; }
    public void setData(Map<String, String> data) { this.data = data; }

    // ── Convenience helpers ──────────────────────────────────────────────────

    public SocketMessage put(String key, String value) {
        data.put(key, value);
        return this;
    }

    public String get(String key) {
        return data.get(key);
    }

    public int getInt(String key) {
        try {
            return Integer.parseInt(data.getOrDefault(key, "0"));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public double getDouble(String key) {
        try {
            return Double.parseDouble(data.getOrDefault(key, "0"));
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    @Override
    public String toString() {
        return "SocketMessage{action='" + action + "', data=" + data + '}';
    }
}
