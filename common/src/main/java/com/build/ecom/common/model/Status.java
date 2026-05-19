package com.build.ecom.common.model;

public enum Status {
    ACTIVE,
    BANNED;

    /** Chuyển đổi an toàn từ String (DB) → Status, mặc định ACTIVE nếu không khớp */
    public static Status fromString(String value) {
        if (value == null) return ACTIVE;
        try {
            return Status.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException e) {
            return ACTIVE;
        }
    }
}
