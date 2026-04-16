package com.build.ecom.Services;

import com.build.ecom.Models.Model;
import com.build.ecom.Models.Model.BidEntry;

/**
 * BidService – xử lý nghiệp vụ đấu giá.
 * Yêu cầu 3.1.3 – Tham gia đấu giá.
 */
public class BidService {

    private final Model model = Model.getInstance();

    // ── Kiểm tra tính hợp lệ của giá đấu (yêu cầu 3.1.3) ────────────────
    /**
     * Validate giá đặt trước khi gửi lên server.
     * @return null nếu hợp lệ, chuỗi lỗi nếu không hợp lệ.
     */
    public String validateBid(long amount) {
        return model.validateBid(amount);
    }

    // ── Đặt giá (yêu cầu 3.1.3) ──────────────────────────────────────────
    /**
     * Thực hiện đặt giá. Cập nhật người dẫn đầu nếu hợp lệ.
     * @return BidEntry kết quả.
     */
    public BidEntry placeBid(long amount) {
        return model.placeBid(amount);
    }

    // ── Các giá trị hỗ trợ ───────────────────────────────────────────────
    public long getCurrentPrice()    { return model.getCurrentPrice(); }
    public long getMinBidRequired()  { return model.getMinBidRequired(); }
    public String getLeadBidder()    { return model.getLeadBidder(); }
}
