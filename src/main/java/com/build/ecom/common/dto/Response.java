package com.build.ecom.common.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * DTO gửi từ Server → Client qua Socket.
 * Mỗi response chứa: success (thành công hay không), message (thông báo),
 * và data (dữ liệu trả về dạng Object — sẽ được Jackson serialize/deserialize).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Response {
    private boolean success;
    private String message;
    private Object data;
    private String action;       // dùng cho broadcast (ví dụ: "BID_UPDATE", "AUCTION_END")
    private String requestId;    // Correlation ID — khớp với Request.requestId để multiplexing

    public Response() {}

    public Response(boolean success, String message) {
        this.success = success;
        this.message = message;
    }

    public Response(boolean success, String message, Object data) {
        this.success = success;
        this.message = message;
        this.data = data;
    }

    // ── Static factory methods ──
    public static Response ok(String message) {
        return new Response(true, message);
    }

    public static Response ok(String message, Object data) {
        return new Response(true, message, data);
    }

    public static Response error(String message) {
        return new Response(false, message);
    }

    // ── Getters & Setters ──
    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public Object getData() { return data; }
    public void setData(Object data) { this.data = data; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public String getRequestId() { return requestId; }
    public void setRequestId(String requestId) { this.requestId = requestId; }

    @Override
    public String toString() {
        return "Response{success=" + success + ", message='" + message + "', action='" + action + "'}";
    }
}
