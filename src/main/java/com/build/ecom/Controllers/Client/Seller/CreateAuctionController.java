package com.build.ecom.Controllers.Client.Seller;

import com.build.ecom.Models.Seller.Auction;
import com.build.ecom.Models.Seller.Product;
import com.build.ecom.Services.ServiceProvider;
import com.build.ecom.Services.SessionService;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.stage.FileChooser;

import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import java.io.File;
import java.net.URL;
import java.time.LocalDateTime;
import java.util.ResourceBundle;

public class CreateAuctionController implements Initializable {

    @FXML private TextField productName, startingPrice, minBidIncrement, buyNowPrice;
    @FXML private ComboBox<String> categoryCombo, conditionCombo, durationCombo;
    @FXML private TextArea productDescription;
    @FXML private DatePicker startDate, endDate;
    @FXML private Label imagePathLabel, createError;
    @FXML private ImageView imagePreview;

    private String selectedImagePath = null;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        categoryCombo.getItems().addAll(
                "Điện tử", "Thời trang", "Đồ gia dụng",
                "Xe cộ", "Game & Hobby", "Khác"
        );
        conditionCombo.getItems().addAll(
                "Mới 100%", "Như mới (99%)", "Đã qua sử dụng - Tốt",
                "Đã qua sử dụng - Trung bình", "Cần sửa chữa"
        );
        durationCombo.getItems().addAll(
                "1 giờ", "2 giờ", "6 giờ", "12 giờ",
                "1 ngày", "3 ngày", "5 ngày", "7 ngày", "10 ngày", "14 ngày"
        );
        // Default start = today
        startDate.setValue(java.time.LocalDate.now());
    }

    @FXML
    private void selectImage() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Chọn ảnh sản phẩm");
        fc.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg", "*.jpeg", "*.gif")
        );
        File file = fc.showOpenDialog(productName.getScene().getWindow());
        if (file != null) {
            selectedImagePath = file.getAbsolutePath();
            imagePathLabel.setText(file.getName());
            
            try {
                Image image = new Image(file.toURI().toString());
                imagePreview.setImage(image);
                imagePreview.setVisible(true);
                imagePreview.setManaged(true);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    @FXML
    private void handleCreateAuction() {
        createError.setText("");

        // Validation
        if (productName.getText().isBlank()) {
            createError.setText("⚠ Vui lòng nhập tên sản phẩm."); return;
        }
        if (categoryCombo.getValue() == null) {
            createError.setText("⚠ Vui lòng chọn danh mục."); return;
        }
        if (startingPrice.getText().isBlank()) {
            createError.setText("⚠ Vui lòng nhập giá khởi điểm."); return;
        }

        double startPrice;
        try {
            startPrice = Double.parseDouble(startingPrice.getText().replace(",", "").trim());
        } catch (NumberFormatException e) {
            createError.setText("⚠ Giá khởi điểm không hợp lệ."); return;
        }

        LocalDateTime startDT, endDT;
        if (startDate.getValue() != null && endDate.getValue() != null) {
            startDT = startDate.getValue().atStartOfDay();
            endDT   = endDate.getValue().atTime(23, 59, 59);
            if (!endDT.isAfter(startDT)) {
                createError.setText("⚠ Ngày kết thúc phải sau ngày bắt đầu."); return;
            }
        } else if (durationCombo.getValue() != null) {
            startDT = LocalDateTime.now();
            String duration = durationCombo.getValue();
            if (duration.contains("giờ")) {
                int hours = switch (duration) {
                    case "1 giờ"  -> 1;
                    case "2 giờ"  -> 2;
                    case "6 giờ"  -> 6;
                    case "12 giờ" -> 12;
                    default       -> 1;
                };
                endDT = startDT.plusHours(hours);
            } else {
                int days = switch (duration) {
                    case "1 ngày"  -> 1;
                    case "3 ngày"  -> 3;
                    case "5 ngày"  -> 5;
                    case "7 ngày"  -> 7;
                    case "10 ngày" -> 10;
                    default        -> 14;
                };
                endDT = startDT.plusDays(days);
            }
        } else {
            createError.setText("⚠ Vui lòng chọn ngày kết thúc hoặc thời lượng."); return;
        }

        createError.setText("Đang đăng phiên đấu giá...");

        new Thread(() -> {
            try {
                int sellerId = SessionService.getCurrentUser().getId();

                // Create product first
                Product p = new Product();
                p.setName(productName.getText().trim());
                p.setDescription(productDescription.getText().trim());
                p.setCategory(categoryCombo.getValue());
                p.setCondition(conditionCombo.getValue());
                p.setImagePath(selectedImagePath);
                p.setSellerId(sellerId);
                int productId = ServiceProvider.getProductService().createProduct(p);

                // Create auction
                Auction a = new Auction();
                a.setProductId(productId);
                a.setSellerId(sellerId);
                a.setStartingPrice(startPrice);
                a.setMinBidIncrement(minBidIncrement.getText().isBlank() ? 0
                        : Double.parseDouble(minBidIncrement.getText().replace(",", "").trim()));
                a.setBuyNowPrice(buyNowPrice.getText().isBlank() ? 0
                        : Double.parseDouble(buyNowPrice.getText().replace(",", "").trim()));
                a.setStartTime(startDT);
                a.setEndTime(endDT);
                ServiceProvider.getProductService().createAuction(a);

                javafx.application.Platform.runLater(() -> {
                    createError.setStyle("-fx-text-fill: #2E7D32;");
                    createError.setText("✅ Đăng phiên đấu giá thành công!");
                    clearForm();
                });

            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> {
                    createError.setStyle("-fx-text-fill: #D32F2F;");
                    createError.setText("❌ Lỗi: " + e.getMessage());
                });
                e.printStackTrace();
            }
        }).start();
    }

    @FXML
    private void saveDraft() {
        createError.setStyle("-fx-text-fill: #1565C0;");
        createError.setText("💾 Đã lưu nháp.");
    }

    private void clearForm() {
        productName.clear(); productDescription.clear();
        startingPrice.clear(); minBidIncrement.clear(); buyNowPrice.clear();
        categoryCombo.getSelectionModel().clearSelection();
        conditionCombo.getSelectionModel().clearSelection();
        durationCombo.getSelectionModel().clearSelection();
        startDate.setValue(null); endDate.setValue(null);
        imagePathLabel.setText("Chưa chọn ảnh");
        selectedImagePath = null;
        if (imagePreview != null) {
            imagePreview.setImage(null);
            imagePreview.setVisible(false);
            imagePreview.setManaged(false);
        }
    }
}
