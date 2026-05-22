package com.build.ecom.Services;

import com.build.ecom.Services.Interfaces.IBidService;
import com.build.ecom.Services.Interfaces.IProductService;
import com.build.ecom.Services.Interfaces.IUserService;

public class ServiceProvider {

    private static IUserService userService;
    private static IProductService productService;
    private static IBidService bidService;
    private static boolean socketMode = false;

    public static void init(boolean isSocketMode) {
        socketMode = isSocketMode;
        if (isSocketMode) {
            userService = new SocketUserService();
            productService = new SocketProductService();
            bidService = new SocketBidService();
            System.out.println("[ServiceProvider] Initialized in Socket (Client-Server) Mode.");
        } else {
            userService = new LocalUserService();
            productService = new LocalProductService();
            bidService = new LocalBidService();
            System.out.println("[ServiceProvider] Initialized in Local (Direct DB) Mode.");
        }
    }

    public static IUserService getUserService() {
        if (userService == null) {
            init(false); // Fallback to local mode if not initialized
        }
        return userService;
    }

    public static IProductService getProductService() {
        if (productService == null) {
            init(false);
        }
        return productService;
    }

    public static IBidService getBidService() {
        if (bidService == null) {
            init(false);
        }
        return bidService;
    }

    public static boolean isSocketMode() {
        return socketMode;
    }
}
