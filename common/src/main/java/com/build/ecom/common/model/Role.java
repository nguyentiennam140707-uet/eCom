package com.build.ecom.common.model;

public enum Role {
    ADMIN,
    SELLER,
    BIDDER;

    /** Chuyển đổi an toàn từ String (DB) → Role, mặc định BIDDER nếu không khớp */
    public static Role fromString(String value) {
        if (value == null) return BIDDER;
        try {
            return Role.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException e) {
            return BIDDER;
        }
    }
}
