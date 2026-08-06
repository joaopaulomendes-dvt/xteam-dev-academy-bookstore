package com.bookstore.exception;

public class ProblemDetails {
    private String type;
    private String title;
    private String detail;
    private int status;

    public ProblemDetails() {}

    public ProblemDetails(String title, String detail, int status) {
        this.title = title;
        this.detail = detail;
        this.status = status;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDetail() {
        return detail;
    }

    public void setDetail(String detail) {
        this.detail = detail;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }
}
