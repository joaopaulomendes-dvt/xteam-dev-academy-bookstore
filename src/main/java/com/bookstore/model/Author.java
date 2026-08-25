package com.bookstore.model;

import java.util.Date;

/** Author entity stored in the {@code authors} collection. */
public class Author {

    private String id;
    private String name;
    private Date birthDate;
    private String nationality;
    private String email;
    private boolean active;
    private Date createdAt;
    private Date updatedAt;
    private Date deletedAt;

    /** Creates an empty author. */
    public Author() {
    }

    /** Returns the author id (MongoDB ObjectId hex string). */
    public String getId() {
        return id;
    }

    /** Sets the author id. */
    public void setId(String id) {
        this.id = id;
    }

    /** Returns the author full name. */
    public String getName() {
        return name;
    }

    /** Sets the author full name. */
    public void setName(String name) {
        this.name = name;
    }

    /** Returns the author birth date. */
    public Date getBirthDate() {
        return birthDate;
    }

    /** Sets the author birth date. */
    public void setBirthDate(Date birthDate) {
        this.birthDate = birthDate;
    }

    /** Returns the author nationality. */
    public String getNationality() {
        return nationality;
    }

    /** Sets the author nationality. */
    public void setNationality(String nationality) {
        this.nationality = nationality;
    }

    /** Returns the author contact email. */
    public String getEmail() {
        return email;
    }

    /** Sets the author contact email. */
    public void setEmail(String email) {
        this.email = email;
    }

    /** Returns whether the author is active (false = soft-deleted). */
    public boolean isActive() {
        return active;
    }

    /** Sets the active flag. */
    public void setActive(boolean active) {
        this.active = active;
    }

    /** Returns the creation timestamp. */
    public Date getCreatedAt() {
        return createdAt;
    }

    /** Sets the creation timestamp. */
    public void setCreatedAt(Date createdAt) {
        this.createdAt = createdAt;
    }

    /** Returns the last-update timestamp. */
    public Date getUpdatedAt() {
        return updatedAt;
    }

    /** Sets the last-update timestamp. */
    public void setUpdatedAt(Date updatedAt) {
        this.updatedAt = updatedAt;
    }

    /** Returns the soft-delete timestamp, or {@code null} while the author is active. */
    public Date getDeletedAt() {
        return deletedAt;
    }

    /** Sets the soft-delete timestamp. */
    public void setDeletedAt(Date deletedAt) {
        this.deletedAt = deletedAt;
    }
}
