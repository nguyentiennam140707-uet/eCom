package com.build.ecom.client;

import com.build.ecom.client.network.SocketClient;
import com.build.ecom.Services.ServiceProvider;
import com.build.ecom.Models.User;
import com.build.ecom.Models.Seller.Auction;

import java.util.List;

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
            // Khởi chạy ServiceProvider ở chế độ Socket Mode
            ServiceProvider.init(true);
            
            // Test login
            System.out.println("\n--- Testing Login ---");
            try {
                User user = ServiceProvider.getUserService().login("admin@ecom.vn", "admin123", "ADMIN");
                if (user != null) {
                    System.out.println("Login success!");
                    System.out.println("User: " + user.getName() + " (" + user.getRole() + ")");
                } else {
                    System.out.println("Login failed: Invalid credentials.");
                }
            } catch (Exception e) {
                System.out.println("Login error: " + e.getMessage());
            }
            
            // Test get auctions
            System.out.println("\n--- Testing Get Auctions ---");
            try {
                List<Auction> auctions = ServiceProvider.getProductService().getActiveAuctions();
                System.out.println("Auctions success! Count: " + (auctions != null ? auctions.size() : 0));
            } catch (Exception e) {
                System.out.println("Auctions error: " + e.getMessage());
            }
            
            client.disconnect();
        }
        
        System.out.println("\n=== Test Complete ===");
    }
}