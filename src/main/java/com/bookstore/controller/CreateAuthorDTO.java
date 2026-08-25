package com.bookstore.controller;

import java.util.Date;

/** Payload for {@code POST /api/authors}. */
public class CreateAuthorDTO {

    private String name;
    private Date birthDate;
    private String nationality;
    private String email;

    /** Creates an empty payload. */
    public CreateAuthorDTO() {
    }

    /** Returns the author full name. */
    public String getName() {
        return name;
    }

    /** Sets the author full name. */
    public void setName(String name) {
        this.name = name;
    }

    /** Returns the birth date. */
    public Date getBirthDate() {
        return birthDate;
    }

    /** Sets the birth date. */
    public void setBirthDate(Date birthDate) {
        this.birthDate = birthDate;
    }

    /** Returns the nationality. */
    public String getNationality() {
        return nationality;
    }

    /** Sets the nationality. */
    public void setNationality(String nationality) {
        this.nationality = nationality;
    }

    /** Returns the contact email. */
    public String getEmail() {
        return email;
    }

    /** Sets the contact email. */
    public void setEmail(String email) {
        this.email = email;
    }
}
