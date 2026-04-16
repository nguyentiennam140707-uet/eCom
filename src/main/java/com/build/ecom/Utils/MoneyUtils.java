package com.build.ecom.Utils;

import java.text.NumberFormat;
import java.util.Locale;

/**
 * Tiện ích định dạng tiền tệ VNĐ.
 */
public class MoneyUtils {

    private static final NumberFormat VND_FORMAT = NumberFormat.getInstance(new Locale("vi", "VN"));

    /** Trả về chuỗi dạng "11.000.000 ₫" */
    public static String format(long amount) {
        return VND_FORMAT.format(amount) + " ₫";
    }

    /** Parse chuỗi tiền về long, bỏ qua mọi ký tự không phải số */
    public static long parse(String text) {
        if (text == null || text.isBlank()) return 0L;
        try {
            return Long.parseLong(text.replaceAll("[^0-9]", ""));
        } catch (NumberFormatException e) {
            return 0L;
        }
    }
}
