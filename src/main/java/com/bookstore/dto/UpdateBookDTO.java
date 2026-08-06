package com.bookstore.dto;

import jakarta.json.bind.annotation.JsonbProperty;

public class UpdateBookDTO {
    private String id;
    private int quantity;
    private boolean active;

    public UpdateBookDTO() {}

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    @JsonbProperty("Id")
    public void setLegacyId(String id) {
        this.id = id;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
