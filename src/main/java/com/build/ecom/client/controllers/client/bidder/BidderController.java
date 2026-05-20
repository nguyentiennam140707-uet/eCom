package com.build.ecom.client.controllers.client.bidder;

import com.build.ecom.client.ClientApp;
import com.build.ecom.client.service.ClientServiceProxy;
import com.build.ecom.client.session.SessionStore;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.layout.StackPane;

import java.net.URL;
import java.util.ResourceBundle;

/**
 * Bidder dashboard controller phía client socket.
 */
public class BidderController implements Initializable {

    @FXML private StackPane bidderContent;
    @FXML private Button btnShowBrowse, btnShowActiveBids, btnShowBidHistory,
            btnShowWatchlist, btnShowPurchases;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        showBrowse(); // default view
    }

    @FXML
    public void showBrowse() {
        loadContent("/client/Fxml/Client/Bidder/BrowseProductsController.fxml");
        setActive(btnShowBrowse);
    }

    @FXML
    public void showActiveBids() {
        loadContent("/client/Fxml/Client/Bidder/BidHistoryController.fxml");
        setActive(btnShowActiveBids);
    }

    @FXML
    public void showBidHistory() {
        loadContent("/client/Fxml/Client/Bidder/BidHistoryController.fxml");
        setActive(btnShowBidHistory);
    }

    @FXML
    public void showWatchlist() {
        loadContent("/client/Fxml/Client/Bidder/BrowseProductsController.fxml");
        setActive(btnShowWatchlist);
    }

    @FXML
    public void showPurchases() {
        loadContent("/client/Fxml/Client/Bidder/BidHistoryController.fxml");
        setActive(btnShowPurchases);
    }

    private void loadContent(String fxmlPath) {
        try {
            Node view = FXMLLoader.load(getClass().getResource(fxmlPath));
            bidderContent.getChildren().setAll(view);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void setActive(Button active) {
        for (Button b : new Button[]{btnShowBrowse, btnShowActiveBids,
                btnShowBidHistory, btnShowWatchlist, btnShowPurchases}) {
            if (b == null) continue;
            b.getStyleClass().remove("sidebar-btn-active");
        }
        if (active != null) active.getStyleClass().add("sidebar-btn-active");
    }
}