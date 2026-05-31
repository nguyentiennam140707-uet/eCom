package com.build.ecom;

import com.build.ecom.Services.DatabaseService;
import com.build.ecom.Services.ServiceProvider;
import com.build.ecom.Views.ViewFactory;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.net.URL;

public class App extends Application {

    private static Stage primaryStage;

    @Override
    public void start(Stage primaryStage) throws Exception {
        ViewFactory viewFactory = ViewFactory.getInstance();
        viewFactory.setPrimaryStage(primaryStage);

        // Ưu tiên đấm qua Socket Mode (Client-Server) trước xem có server nào chạy ko
        System.out.println("[App] Thử kết nối đến Server ở chế độ Socket Mode...");
        ServiceProvider.init(true);
        com.build.ecom.client.network.SocketClient socketClient = com.build.ecom.client.network.SocketClient.getInstance();
        
        if (socketClient.connect()) {
            System.out.println("[App] Kết nối Server thành công! Chạy ở chế độ mạng LAN.");
            primaryStage.setOnCloseRequest(e -> {
                // Tắt app thì nhớ ngắt socket client luôn cho sạch nợ
                socketClient.disconnect();
                System.exit(0);
            });
        } else {
            // Hẹo rồi, ko nối đc server thì quay xe dùng tạm DB cục bộ (Local Mode) vậy
            System.out.println("[App] Không kết nối được Server. Tự động chuyển về chế độ cơ sở dữ liệu cục bộ (Local Mode).");
            ServiceProvider.init(false);
            DatabaseService.initializeDatabase();
        }

        viewFactory.showLogin();
    }

    @Override
    public void stop() {
        DatabaseService.close();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
