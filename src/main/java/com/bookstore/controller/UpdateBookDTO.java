package com.bookstore.controller;

public class UpdateBookDTO {
    private String Id;
    private int quantity;
    private boolean active;
    private java.util.Date inactiveDate;

    public UpdateBookDTO() {}

    public String getId() {
        return Id;
    }

    public void setId(String id) {
        Id = id;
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

    public java.util.Date getInactiveDate() {
        return inactiveDate;
    }

    public void setInactiveDate(java.util.Date inactiveDate) {
        this.inactiveDate = inactiveDate;
    }
}
