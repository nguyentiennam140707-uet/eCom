package com.build.ecom;

/**
 * Launcher class - entry point để tránh lỗi
 * "JavaFX runtime components are missing"
 * khi chạy từ IDE hoặc java -jar
 */
public class Launcher {
    public static void main(String[] args) {
        com.build.ecom.client.ClientApp.main(args);
    }
}
