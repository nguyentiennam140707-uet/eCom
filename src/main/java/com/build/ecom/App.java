package com.build.ecom;

import com.build.ecom.Services.DatabaseService;
import com.build.ecom.Services.SocketService;
import com.build.ecom.Views.ViewFactory;
import com.build.ecom.realtime.AuctionServer;
import javafx.application.Application;
import javafx.stage.Stage;

public class App extends Application {

    @Override
    public void start(Stage primaryStage) throws Exception {
        // 1. Initialise database schema (idempotent)
        DatabaseService.initializeDatabase();

        // 2. Start the AuctionServer on a background daemon thread so it
        //    doesn't block the JavaFX UI thread.
        Thread serverThread = new Thread(() -> new AuctionServer().start(), "AuctionServer-Thread");
        serverThread.setDaemon(true);
        serverThread.start();

        // 3. Give the server a brief moment to open the socket before connecting
        try { Thread.sleep(300); } catch (InterruptedException ignored) {}

        // 4. Connect the client-side SocketService (also non-blocking — starts
        //    its own daemon listener thread internally)
        SocketService.getInstance().connect();

        // 5. Show the login screen
        ViewFactory viewFactory = ViewFactory.getInstance();
        viewFactory.setPrimaryStage(primaryStage);
        viewFactory.showLogin();
    }

    @Override
    public void stop() {
        // Graceful shutdown: disconnect socket first, then close DB
        SocketService.getInstance().disconnect();
        DatabaseService.close();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
