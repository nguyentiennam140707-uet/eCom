package com.build.ecom.common.model;

import com.fasterxml.jackson.annotation.JsonTypeInfo;

/**
 * Abstract base class cho mọi entity trong domain.
 * Cung cấp trường id chung — mọi bảng DB đều có PK.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.CLASS, property = "@class")
public abstract class Entity {
    private int id;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
}
