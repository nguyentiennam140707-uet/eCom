package com.build.ecom.common.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.Map;
import java.util.UUID;

/**
 * DTO gửi từ Client → Server qua Socket.
 * Mỗi request chứa: action (tên hành động), và data (dữ liệu kèm theo dạng Map).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Request {
    private String requestId = UUID.randomUUID().toString();
    private String action;
    private Map<String, Object> data;

    public Request() {}

    public Request(String action, Map<String, Object> data) {
        this.action = action;
        this.data = data;
    }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public Map<String, Object> getData() { return data; }
    public void setData(Map<String, Object> data) { this.data = data; }

    public String getRequestId() { return requestId; }
    public void setRequestId(String requestId) { this.requestId = requestId; }

    @Override
    public String toString() {
        return "Request{action='" + action + "', data=" + data + "}";
    }
}
