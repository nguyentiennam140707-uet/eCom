package com.build.ecom.client;

import com.build.ecom.client.network.SocketClient;
import com.build.ecom.client.service.ClientServiceProxy;
import com.build.ecom.common.dto.Response;

import java.util.Map;

/**
 * Test nhanh kết nối server - chạy trên command line.
 */
public class TestConnection {
    public static void main(String[] args) {
        System.out.println("=== Testing Server Connection ===");
        
        SocketClient client = SocketClient.getInstance();
        boolean connected = client.connect();
        System.out.println("Connected: " + connected);
        
        if (connected) {
            ClientServiceProxy service = new ClientServiceProxy();
            
            // Test login
            System.out.println("\n--- Testing Login ---");
            Response loginResp = service.login("admin@ecom.vn", "admin123", "ADMIN");
            System.out.println("Login success: " + loginResp.isSuccess());
            System.out.println("Login message: " + loginResp.getMessage());
            
            if (loginResp.isSuccess()) {
                @SuppressWarnings("unchecked")
                Map<String, Object> user = (Map<String, Object>) loginResp.getData();
                System.out.println("User: " + user.get("name") + " (" + user.get("role") + ")");
            }
            
            // Test get auctions
            System.out.println("\n--- Testing Get Auctions ---");
            Response auctionsResp = service.getActiveAuctions();
            System.out.println("Auctions success: " + auctionsResp.isSuccess());
            System.out.println("Auctions message: " + auctionsResp.getMessage());
            
            client.disconnect();
        }
        
        System.out.println("\n=== Test Complete ===");
    }
}