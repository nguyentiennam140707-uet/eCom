package com.build.ecom;

/**
 * Class Launcher - cổng vào (entry point) để né cái lỗi vớ vẩn
 * "JavaFX runtime components are missing"
 * lúc ae chạy trực tiếp từ IDE hay file jar.
 */
public class Launcher {
    public static void main(String[] args) {
        com.build.ecom.client.ClientApp.main(args);
    }
}
