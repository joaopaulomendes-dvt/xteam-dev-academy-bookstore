package com.bookstore.controller;

/** Payload for {@code PUT /api/books}. Fields are optional; supply only what changes. */
public class UpdateBookDTO {

    private String id;
    private Integer quantity;
    private Boolean active;

    /** Creates an empty payload. */
    public UpdateBookDTO() {
    }

    /** Returns the book id. */
    public String getId() {
        return id;
    }

    /** Sets the book id. */
    public void setId(String id) {
        this.id = id;
    }

    /** Returns the quantity, or {@code null} when not supplied. */
    public Integer getQuantity() {
        return quantity;
    }

    /** Sets the quantity. */
    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    /** Returns the active flag, or {@code null} when not supplied. */
    public Boolean isActive() {
        return active;
    }

    /** Sets the active flag. */
    public void setActive(Boolean active) {
        this.active = active;
    }
}
