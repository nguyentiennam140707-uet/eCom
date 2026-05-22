package com.build.ecom.client;

import com.build.ecom.client.network.SocketClient;
import com.build.ecom.Services.ServiceProvider;
import com.build.ecom.Views.ViewFactory;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Client-side JavaFX Application.
 * Kết nối tới server trước khi hiển thị UI.
 */
public class ClientApp extends Application {

    private static Stage primaryStage;
    private static final SocketClient socketClient = SocketClient.getInstance();

    public static Stage getPrimaryStage() { return primaryStage; }

    @Override
    public void start(Stage stage) throws Exception {
        primaryStage = stage;

        // Khởi tạo ServiceProvider ở chế độ Socket Mode (Client-Server)
        ServiceProvider.init(true);

        ViewFactory viewFactory = ViewFactory.getInstance();
        viewFactory.setPrimaryStage(stage);

        // Kết nối tới server
        if (!socketClient.connect()) {
            System.err.println("[CLIENT] Cannot connect to server. Please start server first.");
            showErrorScreen();
            return;
        }

        viewFactory.showLogin();

        primaryStage.setOnCloseRequest(e -> {
            socketClient.disconnect();
            System.exit(0);
        });
    }

    private void showErrorScreen() {
        try {
            // Show a simple error message
            javafx.scene.control.Label label = new javafx.scene.control.Label(
                    "Cannot connect to server.\nPlease start the server first (port 9999).");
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