package com.build.ecom.Controllers.Client.Bidder;

import com.build.ecom.Models.Model;
import com.build.ecom.Models.Model.BidEntry;
import com.build.ecom.Services.BidService;
import com.build.ecom.Utils.MoneyUtils;
import javafx.animation.*;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.Duration;

import java.net.URL;
import java.util.ResourceBundle;

/**
 * Controller cho chuc nang Tham gia dau gia cua Bidder.
 *
 * Yeu cau 3.1.3:
 *  - Nguoi dung dat gia cao hon gia hien tai
 *  - Kiem tra tinh hop le cua gia dau
 *  - Cap nhat nguoi dan dau phien dau gia
 */
public class BidderController implements Initializable {

    // FXML components ---------------------------------------------------
    @FXML private Label     lblProductName;
    @FXML private Label     lblProductDesc;
    @FXML private Label     lblCurrentPrice;
    @FXML private Label     lblLeadBidder;
    @FXML private Label     lblCountdown;
    @FXML private Label     lblMinRequired;
    @FXML private Label     lblTotalBids;
    @FXML private Label     lblTotalBidders;
    @FXML private Label     lblFeedback;
    @FXML private TextField tfBidAmount;
    @FXML private Button    btnPlaceBid;
    @FXML private VBox      vboxHistory;
    @FXML private TextArea  taActivityLog;

    // Services & Model --------------------------------------------------
    private final BidService bidService = new BidService();
    private final Model      model      = Model.getInstance();
    private Timeline         countdownTimer;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        bindUI();
        renderInitialHistory();
        startCountdown();
    }

    // -------------------------------------------------------------------
    // BIND UI
    // -------------------------------------------------------------------
    private void bindUI() {
        lblProductName.textProperty().bind(model.productNameProperty());
        lblProductDesc.textProperty().bind(model.productDescProperty());
        lblLeadBidder.textProperty().bind(
            model.leadBidderProperty().map(s -> "Nguoi dan dau: " + s)
        );

        // Cap nhat gia hien tai reactive
        model.currentPriceProperty().addListener((obs, oldVal, newVal) -> {
            lblCurrentPrice.setText(MoneyUtils.format(newVal.longValue()));
            lblMinRequired.setText("Toi thieu: " + MoneyUtils.format(model.getMinBidRequired()));
            updateStats();
            pulseLabel(lblCurrentPrice);
        });

        lblCurrentPrice.setText(MoneyUtils.format(model.getCurrentPrice()));
        lblMinRequired.setText("Toi thieu: " + MoneyUtils.format(model.getMinBidRequired()));
        updateStats();

        // Disable form khi phien ket thuc
        btnPlaceBid.disableProperty().bind(model.finishedProperty());
        tfBidAmount.disableProperty().bind(model.finishedProperty());

        // Enter de dat gia
        tfBidAmount.setOnAction(e -> onPlaceBid());
    }

    // -------------------------------------------------------------------
    // COUNTDOWN TIMER
    // -------------------------------------------------------------------
    private void startCountdown() {
        countdownTimer = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            int secs = model.getRemainingSeconds() - 1;
            model.remainingSecsProperty().set(secs);

            int m = secs / 60, s = secs % 60;
            lblCountdown.setText(String.format("%02d:%02d", m, s));

            if (secs <= 60) {
                lblCountdown.setStyle("-fx-text-fill:#f55a5a;-fx-font-weight:BOLD;");
            }
            if (secs <= 0) {
                countdownTimer.stop();
                model.finishedProperty().set(true);
                lblCountdown.setText("KET THUC");
                showFeedback("Phien da ket thuc! Nguoi thang: " + model.getLeadBidder()
                        + " - " + MoneyUtils.format(model.getCurrentPrice()), false);
                appendLog("[SYS] Phien ket thuc. Nguoi thang: " + model.getLeadBidder());
            }
        }));
        countdownTimer.setCycleCount(Timeline.INDEFINITE);
        countdownTimer.play();
        lblCountdown.setText("10:00");
    }

    // -------------------------------------------------------------------
    // YEU CAU 3.1.3: XU LY DAT GIA
    // -------------------------------------------------------------------

    @FXML
    private void onPlaceBid() {
        String raw = tfBidAmount.getText();

        // Validation 1: Khong duoc bo trong
        if (raw == null || raw.isBlank()) {
            showFeedback("Vui long nhap so tien muon dat.", true);
            appendLog("[BID] Ban nhap trong -> Tu choi");
            shakeField();
            return;
        }

        long amount = MoneyUtils.parse(raw);
        if (amount <= 0) {
            showFeedback("So tien khong hop le.", true);
            shakeField();
            return;
        }

        // Validation 2: Kiem tra tinh hop le cua gia dau
        String validationError = bidService.validateBid(amount);
        if (validationError != null) {
            showFeedback(validationError, true);
            appendLog("[BID] Ban dat " + MoneyUtils.format(amount)
                    + " -> Tu choi: " + validationError);
            shakeField();
            return;
        }

        // Dat gia thanh cong -> Cap nhat nguoi dan dau (yeu cau 3.1.3)
        BidEntry bid = bidService.placeBid(amount);
        appendBidRow(bid, true);
        showFeedback("Dat gia thanh cong! Ban dang dan dau voi "
                + bid.getAmountFormatted(), false);
        appendLog("[BID] Ban dat " + bid.getAmountFormatted()
                + " -> Hop le | Nguoi dan dau -> Ban");
        tfBidAmount.clear();
    }

    // Quick bid buttons
    @FXML private void onQuick5()  { fillQuick(0.05); }
    @FXML private void onQuick10() { fillQuick(0.10); }
    @FXML private void onQuick20() { fillQuick(0.20); }

    private void fillQuick(double pct) {
        long val = (long) Math.ceil(model.getCurrentPrice() * (1 + pct));
        tfBidAmount.setText(String.valueOf(val));
        lblFeedback.setVisible(false);
    }

    // -------------------------------------------------------------------
    // HELPER: render history
    // -------------------------------------------------------------------
    private void renderInitialHistory() {
        for (BidEntry b : model.getBidHistory()) {
            appendBidRow(b, false);
        }
        updateStats();
    }

    // -------------------------------------------------------------------
    // UI HELPERS
    // -------------------------------------------------------------------

    private void appendBidRow(BidEntry bid, boolean isMe) {
        String[] colors = {"#7c6ef5", "#5af5c8", "#f5a05a", "#f55a5a", "#3ef597"};
        String color = colors[Math.abs(bid.getBidderId().hashCode()) % colors.length];

        Label avatar = new Label(bid.getBidderName().substring(0, 1).toUpperCase());
        avatar.setMinSize(36, 36);
        avatar.setMaxSize(36, 36);
        avatar.setAlignment(Pos.CENTER);
        avatar.setStyle("-fx-background-color:" + color + "33;-fx-text-fill:" + color
                + ";-fx-font-weight:BOLD;-fx-font-size:14;-fx-background-radius:18;");

        Label nameLabel   = label(bid.getBidderName() + (isMe ? " (Ban)" : ""), 13, "white", true);
        Label timeLabel   = label(bid.getTimeStr(), 11, "#8890b5", false);
        VBox  info        = new VBox(2, nameLabel, timeLabel);
        Label amountLabel = label(bid.getAmountFormatted(), 14, "#f5a05a", true);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox row = new HBox(12, avatar, info, spacer, amountLabel);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(10, 14, 10, 14));
        row.setStyle("-fx-background-color:" + (isMe ? "#1a2e1a" : "#1e2236")
                + ";-fx-background-radius:10;-fx-border-color:" + (isMe ? "#3ef597" : "#2a2f4a")
                + ";-fx-border-radius:10;-fx-border-width:1;");

        vboxHistory.getChildren().add(0, row);

        FadeTransition ft = new FadeTransition(Duration.millis(350), row);
        ft.setFromValue(0);
        ft.setToValue(1);
        ft.play();

        TranslateTransition tt = new TranslateTransition(Duration.millis(350), row);
        tt.setFromY(-10);
        tt.setToY(0);
        tt.play();
    }

    private void showFeedback(String msg, boolean isError) {
        lblFeedback.setText(msg);
        lblFeedback.setStyle(isError
            ? "-fx-text-fill:#f55a5a;-fx-background-color:#2e1a1a;-fx-background-radius:8;-fx-padding:8 14;-fx-font-size:12;"
            : "-fx-text-fill:#3ef597;-fx-background-color:#1a2e1a;-fx-background-radius:8;-fx-padding:8 14;-fx-font-size:12;");
        lblFeedback.setVisible(true);
    }

    private void shakeField() {
        TranslateTransition tt = new TranslateTransition(Duration.millis(55), tfBidAmount);
        tt.setFromX(0);
        tt.setByX(8);
        tt.setCycleCount(6);
        tt.setAutoReverse(true);
        tt.play();
    }

    private void pulseLabel(Label lbl) {
        ScaleTransition st = new ScaleTransition(Duration.millis(180), lbl);
        st.setFromX(1);
        st.setFromY(1);
        st.setToX(1.12);
        st.setToY(1.12);
        st.setAutoReverse(true);
        st.setCycleCount(2);
        st.play();
    }

    private void updateStats() {
        lblTotalBids.setText(String.valueOf(model.getTotalBids()));
        lblTotalBidders.setText(String.valueOf(model.getTotalBidders()));
    }

    private void appendLog(String msg) {
        if (taActivityLog != null) {
            taActivityLog.appendText(msg + "\n");
        }
    }

    private Label label(String text, int size, String color, boolean bold) {
        Label l = new Label(text);
        l.setStyle("-fx-text-fill:" + color + ";-fx-font-size:" + size + ";"
                + (bold ? "-fx-font-weight:BOLD;" : ""));
        return l;
    }
}
