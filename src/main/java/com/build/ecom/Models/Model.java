package com.build.ecom.Models;

import javafx.beans.property.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import java.time.LocalDateTime;

/**
 * Model trung tâm – chứa dữ liệu phiên đấu giá và danh sách Bid.
 * Dùng JavaFX Properties để binding với UI.
 */
public class Model {

    // ── Singleton ──────────────────────────────────────────────────────────
    private static Model instance;
    public static Model getInstance() {
        if (instance == null) instance = new Model();
        return instance;
    }
    private Model() { initSampleAuction(); }

    // ── Hằng số nghiệp vụ ────────────────────────────────────────────────
    public static final double MIN_BID_STEP = 0.05; // 5%

    // ── Thông tin sản phẩm / phiên đấu giá ───────────────────────────────
    private final StringProperty  productName    = new SimpleStringProperty("Sony PlayStation 5 – Digital Edition");
    private final StringProperty  productDesc    = new SimpleStringProperty("Máy chơi game thế hệ mới, SSD tốc độ cao, tay cầm DualSense. Bảo hành 12 tháng.");
    private final LongProperty    startingPrice  = new SimpleLongProperty(8_000_000L);
    private final LongProperty    currentPrice   = new SimpleLongProperty(11_000_000L);
    private final StringProperty  leadBidder     = new SimpleStringProperty("Dan");
    private final IntegerProperty remainingSecs  = new SimpleIntegerProperty(600);
    private final BooleanProperty finished       = new SimpleBooleanProperty(false);

    // ── Người dùng đang đăng nhập (demo) ─────────────────────────────────
    private final StringProperty  currentUserId   = new SimpleStringProperty("user_you");
    private final StringProperty  currentUserName = new SimpleStringProperty("Bạn");

    // ── Lịch sử đấu giá ──────────────────────────────────────────────────
    private final ObservableList<BidEntry> bidHistory = FXCollections.observableArrayList();

    // ── Init dữ liệu mẫu ─────────────────────────────────────────────────
    private void initSampleAuction() {
        bidHistory.addAll(
            new BidEntry("user_alice",   "Alice",   8_500_000L, true,  LocalDateTime.now().minusMinutes(8)),
            new BidEntry("user_bob",     "Bob",     9_000_000L, true,  LocalDateTime.now().minusMinutes(7)),
            new BidEntry("user_charlie", "Charlie", 9_600_000L, true,  LocalDateTime.now().minusMinutes(5)),
            new BidEntry("user_alice",   "Alice",  10_200_000L, true,  LocalDateTime.now().minusMinutes(3)),
            new BidEntry("user_dan",     "Dan",    11_000_000L, true,  LocalDateTime.now().minusMinutes(2))
        );
    }

    // ── Validation giá đấu (yêu cầu 3.1.3) ──────────────────────────────
    /**
     * @return null nếu hợp lệ, ngược lại trả thông báo lỗi.
     */
    public String validateBid(long amount) {
        if (amount <= 0) return "Giá đặt phải là số dương.";
        long minRequired = getMinBidRequired();
        if (amount < minRequired) {
            return String.format(
                "Giá đặt phải ≥ %,d ₫ (cao hơn ít nhất 5%% so với %,d ₫)",
                minRequired, currentPrice.get()
            ).replace(",", ".");
        }
        return null;
    }

    /**
     * Đặt giá – cập nhật currentPrice và leadBidder nếu hợp lệ.
     * @return BidEntry vừa tạo.
     */
    public BidEntry placeBid(long amount) {
        String error = validateBid(amount);
        boolean isValid = (error == null);
        BidEntry entry = new BidEntry(
            currentUserId.get(), currentUserName.get(),
            amount, isValid, LocalDateTime.now()
        );
        bidHistory.add(entry);
        if (isValid) {
            currentPrice.set(amount);
            leadBidder.set(currentUserName.get());
        }
        return entry;
    }

    public long getMinBidRequired() {
        return (long) Math.ceil(currentPrice.get() * (1 + MIN_BID_STEP));
    }

    // ── Properties ────────────────────────────────────────────────────────
    public StringProperty  productNameProperty()   { return productName; }
    public StringProperty  productDescProperty()   { return productDesc; }
    public LongProperty    currentPriceProperty()  { return currentPrice; }
    public LongProperty    startingPriceProperty() { return startingPrice; }
    public StringProperty  leadBidderProperty()    { return leadBidder; }
    public IntegerProperty remainingSecsProperty() { return remainingSecs; }
    public BooleanProperty finishedProperty()      { return finished; }

    public long   getCurrentPrice()  { return currentPrice.get(); }
    public String getLeadBidder()    { return leadBidder.get(); }
    public int    getRemainingSeconds(){ return remainingSecs.get(); }
    public boolean isFinished()      { return finished.get(); }

    public ObservableList<BidEntry> getBidHistory() { return bidHistory; }

    public long getTotalBids() { return bidHistory.size(); }
    public long getTotalBidders() {
        return bidHistory.stream().map(BidEntry::getBidderId).distinct().count();
    }

    // ── Inner: BidEntry ───────────────────────────────────────────────────
    public static class BidEntry {
        private final String        bidderId;
        private final String        bidderName;
        private final long          amount;
        private final boolean       valid;
        private final LocalDateTime time;

        public BidEntry(String bidderId, String bidderName, long amount,
                        boolean valid, LocalDateTime time) {
            this.bidderId   = bidderId;
            this.bidderName = bidderName;
            this.amount     = amount;
            this.valid      = valid;
            this.time       = time;
        }

        public String  getBidderId()   { return bidderId; }
        public String  getBidderName() { return bidderName; }
        public long    getAmount()     { return amount; }
        public boolean isValid()       { return valid; }
        public LocalDateTime getTime() { return time; }
        public String  getTimeStr()    { return time.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss")); }
        public String  getAmountFormatted() {
            return String.format("%,d ₫", amount).replace(",", ".");
        }
    }
}
