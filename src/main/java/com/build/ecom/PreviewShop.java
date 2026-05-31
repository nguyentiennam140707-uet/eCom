package com.build.ecom;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class PreviewShop extends Application {

    @Override
    public void start(Stage primaryStage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/Fxml/Client/ShopProductListing.fxml"));
        Parent root = loader.load();
        Scene scene = new Scene(root);
        
        // Add existing global stylesheet
        try {
            scene.getStylesheets().add(getClass().getResource("/Styles/style.css").toExternalForm());
        } catch (Exception e) {
            System.err.println("Could not load style.css");
        }

        primaryStage.setScene(scene);
        primaryStage.setTitle("E-commerce Product Listing (Preview)");
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
