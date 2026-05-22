package com.build.ecom.Controllers.Client.Bidder;

import com.build.ecom.Models.Seller.Auction;
import com.build.ecom.Services.ServiceProvider;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import java.net.URL;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

public class BrowseProductsController implements Initializable {
    @FXML private FlowPane productGrid;
    private final NumberFormat fmt = NumberFormat.getInstance(new Locale("vi", "VN"));

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        loadProducts();
    }

    private void loadProducts() {
        new Thread(() -> {
            try {
                // ServiceProvider dynamically routes this to LocalProductService or SocketProductService!
                List<Auction> auctions = ServiceProvider.getProductService().getActiveAuctions();
                Platform.runLater(() -> {
                    if (productGrid != null) {
                        productGrid.getChildren().clear();
                        if (auctions != null) {
                            for (Auction a : auctions) {
                                productGrid.getChildren().add(createCard(a));
                            }
                        }
                    }
                });
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    private VBox createCard(Auction auction) {
        VBox card = new VBox(8);
        card.getStyleClass().add("product-card");
        card.setPrefWidth(220);

        Label icon = new Label(auction.getCategoryEmoji());
        icon.setStyle("-fx-font-size: 36px;");

        Label name = new Label(auction.getProductName());
        name.getStyleClass().add("product-name");

        Label price = new Label(fmt.format((long) auction.getCurrentPrice()) + "đ");
        price.getStyleClass().add("product-price");

        Label bids = new Label(auction.getBidCount() + " lượt đấu giá");
        bids.getStyleClass().add("muted-label");

        card.getChildren().addAll(icon, name, price, bids);
        return card;
    }
}
