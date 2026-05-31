package com.build.ecom.Models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Abstract base class cho mọi entity trong domain.
 * Cung cấp trường id chung — mọi bảng DB đều có PK.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public abstract class Entity {
    private int id;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
}