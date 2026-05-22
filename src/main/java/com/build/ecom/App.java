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
        ServiceProvider.init(false);
        DatabaseService.initializeDatabase();
        ViewFactory viewFactory = ViewFactory.getInstance();
        viewFactory.setPrimaryStage(primaryStage);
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
