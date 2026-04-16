package com.build.ecom;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Entry point - ứng dụng JavaFX eCom.
 */
public class App extends Application {

    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader loader = new FXMLLoader(
            getClass().getResource("/com/build/ecom/views/BidderView.fxml")
        );
        Parent root = loader.load();

        Scene scene = new Scene(root, 1100, 780);
        scene.getStylesheets().add(
            getClass().getResource("/com/build/ecom/styles/bidder.css").toExternalForm()
        );

        stage.setTitle("eCom – Tham gia đấu giá (3.1.3)");
        stage.setScene(scene);
        stage.setMinWidth(900);
        stage.setMinHeight(650);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
