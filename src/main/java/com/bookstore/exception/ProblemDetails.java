package com.bookstore.exception;

import java.io.Serializable;

public final class ProblemDetails implements Serializable {
    private String type;
    private String title;
    private int status;
    private String detail;
    private String instance;
    private String traceId;

    public static ProblemDetails of(String type, String title, int status, String detail, String instance, String traceId) {
        ProblemDetails problem = new ProblemDetails();
        problem.type = type;
        problem.title = title;
        problem.status = status;
        problem.detail = detail;
        problem.instance = instance;
        problem.traceId = traceId;
        return problem;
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

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public String getDetail() {
        return detail;
    }

    public void setDetail(String detail) {
        this.detail = detail;
    }

    public String getInstance() {
        return instance;
    }

    public void setInstance(String instance) {
        this.instance = instance;
    }

    public String getTraceId() {
        return traceId;
    }

    public void setTraceId(String traceId) {
        this.traceId = traceId;
    }
}
