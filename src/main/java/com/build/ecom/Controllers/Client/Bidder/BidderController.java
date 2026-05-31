package com.build.ecom.Controllers.Client.Bidder;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.layout.StackPane;

import java.net.URL;
import java.util.ResourceBundle;

public class BidderController implements Initializable {

    @FXML private StackPane bidderContent;
    @FXML private Button btnShowBrowse, btnShowActiveBids, btnShowBidHistory,
            btnShowWatchlist, btnShowPurchases, btnShowWallet;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        showBrowse(); // default view
    }

    @FXML
    public void showBrowse() {
        loadContent("/Fxml/Client/BrowseProducts.fxml");
        setActive(btnShowBrowse);
    }

    @FXML
    public void showActiveBids() {
        loadContent("/Fxml/Client/Bidder/ActiveBidsController.fxml");
        setActive(btnShowActiveBids);
    }

    @FXML
    public void showBidHistory() {
        loadContent("/Fxml/Client/Bidder/BidHistoryController.fxml");
        setActive(btnShowBidHistory);
    }

    @FXML
    public void showWatchlist() {
        loadContent("/Fxml/Client/BrowseProducts.fxml");
        setActive(btnShowWatchlist);
    }

    @FXML
    public void showPurchases() {
        loadContent("/Fxml/Client/Bidder/PurchasesView.fxml");
        setActive(btnShowPurchases);
    }

    @FXML
    public void showWallet() {
        loadContent("/Fxml/Client/Bidder/WalletBidderView.fxml");
        setActive(btnShowWallet);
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
                btnShowBidHistory, btnShowWatchlist, btnShowPurchases, btnShowWallet}) {
            if (b == null) continue;
            b.getStyleClass().remove("sidebar-btn-active");
        }
        if (active != null) active.getStyleClass().add("sidebar-btn-active");
    }
}
