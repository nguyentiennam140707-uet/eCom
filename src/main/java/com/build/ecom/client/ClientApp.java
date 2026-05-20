package com.build.ecom.client;

import com.build.ecom.client.network.SocketClient;
import com.build.ecom.client.service.ClientServiceProxy;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.net.URL;
import java.util.Objects;

/**
 * Client-side JavaFX Application.
 * Kết nối tới server trước khi hiển thị UI.
 */
public class ClientApp extends Application {

    private static Stage primaryStage;
    private static final SocketClient socketClient = SocketClient.getInstance();
    private static final ClientServiceProxy service = new ClientServiceProxy();

    public static Stage getPrimaryStage() { return primaryStage; }
    public static ClientServiceProxy getService() { return service; }

    @Override
    public void start(Stage stage) throws Exception {
        primaryStage = stage;
        primaryStage.setTitle("eCom - Auction Marketplace");
        primaryStage.setMinWidth(1100);
        primaryStage.setMinHeight(700);
        primaryStage.setWidth(1280);
        primaryStage.setHeight(800);

        // Kết nối tới server
        if (!socketClient.connect()) {
            System.err.println("[CLIENT] Cannot connect to server. Please start server first.");
            showErrorScreen();
            return;
        }

        showLogin();

        primaryStage.setOnCloseRequest(e -> {
            socketClient.disconnect();
            System.exit(0);
        });
    }

    public static void showLogin() {
        try {
            FXMLLoader loader = new FXMLLoader(ClientApp.class.getResource("/client/Fxml/Login.fxml"));
            Parent root = loader.load();
            Scene scene = new Scene(root);

            URL loginCss = ClientApp.class.getResource("/client/Styles/login.css");
            URL styleCss = ClientApp.class.getResource("/client/Styles/style.css");
            if (loginCss != null) scene.getStylesheets().add(loginCss.toExternalForm());
            if (styleCss != null) scene.getStylesheets().add(styleCss.toExternalForm());

            primaryStage.setScene(scene);
            primaryStage.show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void showAdmin() {
        try {
            FXMLLoader loader = new FXMLLoader(ClientApp.class.getResource("/client/Fxml/Admin/Admin.fxml"));
            Parent root = loader.load();
            Scene scene = new Scene(root);

            URL styleCss = ClientApp.class.getResource("/client/Styles/style.css");
            URL adminCss = ClientApp.class.getResource("/client/Styles/admin.css");
            if (styleCss != null) scene.getStylesheets().add(styleCss.toExternalForm());
            if (adminCss != null) scene.getStylesheets().add(adminCss.toExternalForm());

            primaryStage.setScene(scene);
            primaryStage.show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void showClient() {
        try {
            FXMLLoader loader = new FXMLLoader(ClientApp.class.getResource("/client/Fxml/Client/Client.fxml"));
            Parent root = loader.load();
            Scene scene = new Scene(root);

            URL styleCss = ClientApp.class.getResource("/client/Styles/style.css");
            URL clientCss = ClientApp.class.getResource("/client/Styles/client.css");
            if (styleCss != null) scene.getStylesheets().add(styleCss.toExternalForm());
            if (clientCss != null) scene.getStylesheets().add(clientCss.toExternalForm());

            primaryStage.setScene(scene);
            primaryStage.show();
        } catch (Exception e) {
            e.printStackTrace();
        }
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