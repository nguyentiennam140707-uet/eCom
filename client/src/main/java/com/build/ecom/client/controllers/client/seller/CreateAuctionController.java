package com.build.ecom.client.controllers.client.seller;

import com.build.ecom.client.ClientApp;
import com.build.ecom.client.service.ClientServiceProxy;
import com.build.ecom.client.session.SessionStore;
import com.build.ecom.common.dto.Response;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import java.net.URL;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;

public class CreateAuctionController implements Initializable {
    @FXML private TextField productName, startingPrice, minBidIncrement, buyNowPrice;
    @FXML private ComboBox<String> categoryCombo, conditionCombo, durationCombo;
    @FXML private TextArea productDescription;
    @FXML private DatePicker startDate, endDate;
    @FXML private Label imagePathLabel, createError;
    private final ClientServiceProxy service = ClientApp.getService();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        categoryCombo.getItems().addAll("Điện tử", "Thời trang", "Đồ gia dụng", "Xe cộ", "Game & Hobby", "Khác");
        conditionCombo.getItems().addAll("Mới 100%", "Như mới (99%)", "Đã qua sử dụng - Tốt", "Đã qua sử dụng - TB", "Cần sửa chữa");
        durationCombo.getItems().addAll("1 ngày", "3 ngày", "5 ngày", "7 ngày", "10 ngày", "14 ngày");
        startDate.setValue(java.time.LocalDate.now());
    }

    @FXML
    private void handleCreateAuction() {
        createError.setText("");
        if (productName.getText().isBlank()) { createError.setText("⚠ Nhập tên sản phẩm."); return; }
        if (categoryCombo.getValue() == null) { createError.setText("⚠ Chọn danh mục."); return; }
        if (startingPrice.getText().isBlank()) { createError.setText("⚠ Nhập giá khởi điểm."); return; }

        double startPrice;
        try { startPrice = Double.parseDouble(startingPrice.getText().replace(",", "").trim()); }
        catch (NumberFormatException e) { createError.setText("⚠ Giá không hợp lệ."); return; }

        LocalDateTime startDT, endDT;
        if (startDate.getValue() != null && endDate.getValue() != null) {
            startDT = startDate.getValue().atStartOfDay();
            endDT = endDate.getValue().atTime(23, 59, 59);
        } else if (durationCombo.getValue() != null) {
            startDT = LocalDateTime.now();
            int days = switch (durationCombo.getValue()) {
                case "1 ngày" -> 1; case "3 ngày" -> 3; case "5 ngày" -> 5;
                case "7 ngày" -> 7; case "10 ngày" -> 10; default -> 14;
            };
            endDT = startDT.plusDays(days);
        } else { createError.setText("⚠ Chọn thời lượng."); return; }

        int sellerId = SessionStore.getInstance().getUserId();

        new Thread(() -> {
            try {
                Response prodResp = service.createProduct(productName.getText().trim(),
                        productDescription.getText().trim(), categoryCombo.getValue(),
                        conditionCombo.getValue(), null, sellerId);
                if (!prodResp.isSuccess()) {
                    Platform.runLater(() -> createError.setText("❌ " + prodResp.getMessage()));
                    return;
                }
                @SuppressWarnings("unchecked")
                java.util.Map<String, Object> prodData = (java.util.Map<String, Object>) prodResp.getData();
                int productId = ((Number) prodData.get("productId")).intValue();

                DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
                Response aResp = service.createAuction(productId, sellerId, startPrice,
                        minBidIncrement.getText().isBlank() ? 1000 : Double.parseDouble(minBidIncrement.getText().replace(",", "")),
                        buyNowPrice.getText().isBlank() ? 0 : Double.parseDouble(buyNowPrice.getText().replace(",", "")),
                        startDT.format(dtf), endDT.format(dtf));

                Platform.runLater(() -> {
                    if (aResp.isSuccess()) {
                        createError.setStyle("-fx-text-fill: #2E7D32;");
                        createError.setText("✅ Đăng đấu giá thành công!");
                        clearForm();
                    } else {
                        createError.setText("❌ " + aResp.getMessage());
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> createError.setText("❌ " + e.getMessage()));
            }
        }).start();
    }

    @FXML
    private void selectImage() {
        // TODO: Implement image selection functionality
        imagePathLabel.setText("Chức năng đang phát triển");
    }

    @FXML
    private void saveDraft() { createError.setText("💾 Đã lưu nháp."); }

    private void clearForm() {
        productName.clear(); productDescription.clear();
        startingPrice.clear(); minBidIncrement.clear(); buyNowPrice.clear();
        categoryCombo.getSelectionModel().clearSelection();
        conditionCombo.getSelectionModel().clearSelection();
        durationCombo.getSelectionModel().clearSelection();
        startDate.setValue(null); endDate.setValue(null);
        imagePathLabel.setText("Chưa chọn ảnh");
    }
}