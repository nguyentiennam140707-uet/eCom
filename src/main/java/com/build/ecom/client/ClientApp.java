package com.build.ecom.client;

import com.build.ecom.client.network.SocketClient;
import com.build.ecom.Services.ServiceProvider;
import com.build.ecom.Views.ViewFactory;
import com.build.ecom.server.ServerApp;
import com.build.ecom.common.constant.ServerConstants;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.net.Socket;

/**
 * Client-side JavaFX Application.
 * Tự động khởi động server nếu chưa chạy, sau đó kết nối.
 */
public class ClientApp extends Application {

    private static Stage primaryStage;
    private static final SocketClient socketClient = SocketClient.getInstance();
    private static boolean embeddedServerStarted = false;

    public static Stage getPrimaryStage() { return primaryStage; }

    @Override
    public void start(Stage stage) throws Exception {
        primaryStage = stage;

        // Khởi tạo ServiceProvider ở chế độ Socket Mode (Client-Server)
        ServiceProvider.init(true);

        ViewFactory viewFactory = ViewFactory.getInstance();
        viewFactory.setPrimaryStage(stage);

        // Kiểm tra server đã chạy chưa, nếu chưa thì tự khởi động
        if (!isServerRunning()) {
            System.out.println("[CLIENT] Server not running. Starting embedded server...");
            startEmbeddedServer();
        } else {
            System.out.println("[CLIENT] Server already running, connecting...");
        }

        // Kết nối tới server (thử lại nhiều lần nếu vừa khởi động server)
        int maxRetries = 10;
        boolean connected = false;
        for (int i = 0; i < maxRetries; i++) {
            if (socketClient.connect()) {
                connected = true;
                break;
            }
            System.out.println("[CLIENT] Connection attempt " + (i + 1) + "/" + maxRetries + " failed, retrying...");
            Thread.sleep(500);
        }

        if (!connected) {
            System.err.println("[CLIENT] Cannot connect to server after " + maxRetries + " attempts.");
            showErrorScreen();
            return;
        }

        viewFactory.showLogin();

        primaryStage.setOnCloseRequest(e -> {
            socketClient.disconnect();
            if (embeddedServerStarted) {
                System.out.println("[CLIENT] Shutting down embedded server...");
                ServerApp.stop();
            }
            System.exit(0);
        });
    }

    /**
     * Kiểm tra xem server đã chạy chưa bằng cách thử kết nối port
     */
    private boolean isServerRunning() {
        try (Socket socket = new Socket("127.0.0.1", ServerConstants.SERVER_PORT)) {
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Khởi động server trong thread riêng (background)
     */
    private void startEmbeddedServer() {
        Thread serverThread = new Thread(() -> {
            try {
                ServerApp.start();
            } catch (Exception e) {
                System.err.println("[CLIENT] Failed to start embedded server: " + e.getMessage());
                e.printStackTrace();
            }
        }, "EmbeddedServer");
        serverThread.setDaemon(true);
        serverThread.start();
        embeddedServerStarted = true;
    }

    private void showErrorScreen() {
        try {
            javafx.scene.control.Label label = new javafx.scene.control.Label(
                    "Không thể kết nối đến server.\nVui lòng kiểm tra lại kết nối.");
            label.setStyle("-fx-font-size: 18px; -fx-padding: 40px;");
            Scene scene = new Scene(label, 600, 200);
            primaryStage.setScene(scene);
            primaryStage.show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
